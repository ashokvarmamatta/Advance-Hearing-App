#ifndef HARK_SPEECH_CHAIN_H
#define HARK_SPEECH_CHAIN_H

#include <algorithm>
#include <cmath>
#include <cstdint>

// =============================================================================
//  SpeechChain — the per-sample hearing DSP, with no Android / Oboe dependency
// =============================================================================
//  Kept header-only and platform-free so the exact code that runs in the Oboe
//  callback can also be run offline on WAV files (see cpp/tests/dsp_offline_test.cpp).
//
//  Chain:  denoise mix -> high-pass -> speech gate -> mic focus -> WDRC ->
//          own-voice ducker -> presence -> makeup gain + per-ear balance -> peak limiter
//
//  All level thresholds are in dBFS of the mic signal AFTER the input-gain slider.
//  They are referenced to the Android CDD capture sensitivity (90 dB SPL ~ -22 dBFS
//  RMS), which puts conversational speech at 1 m around -50 dBFS RMS. The previous
//  chain gated and stopped amplifying below -34 dBFS, i.e. it turned down every
//  normal-distance talker and passed only the wearer's own (close, loud) voice.
//
//  Real-time contract: configure()/reset() off the audio thread; process() does no
//  allocation, locking or I/O.
// =============================================================================

namespace hark {

struct ChainParams {
    float nsAmount = 0.0f;        // 0..1 noise-suppression slider
    float dynAmount = 0.0f;       // 0..1 WDRC depth slider
    float makeupGain = 1.0f;      // linear boost applied after compression
    float earBalance = 0.0f;      // -1 = left only .. +1 = right only
    float proximityFocus = 0.0f;  // -1 = favour far .. +1 = favour near, 0 = off
    float ambientGain = 0.0f;     // linear, unprocessed signal mixed back in
    float speechProb = 1.0f;      // denoiser's speech probability for this block
    float ownVoiceAmount = 0.0f;  // 0..1 depth of the own-voice ducker (0 = off)
    float ownVoiceThresholdDb = -40.0f; // envelope level above which sound counts as "close"
    bool denoiserActive = false;  // false => `wet` is ignored
};

// Transposed direct-form II biquad.
class Biquad {
public:
    void setHighPass(float fs, float fc, float q) { design(fs, fc, q, true); }
    void setLowPass(float fs, float fc, float q) { design(fs, fc, q, false); }
    void reset() { z1 = z2 = 0.0f; }
    inline float process(float x) {
        float y = b0 * x + z1;
        z1 = b1 * x - a1 * y + z2;
        z2 = b2 * x - a2 * y;
        return y;
    }
private:
    void design(float fs, float fc, float q, bool highPass) {
        const float w0 = 2.0f * 3.14159265358979f * fc / fs;
        const float cs = std::cos(w0);
        const float alpha = std::sin(w0) / (2.0f * q);
        const float a0 = 1.0f + alpha;
        if (highPass) {
            b0 = (1.0f + cs) * 0.5f / a0;
            b1 = -(1.0f + cs) / a0;
        } else {
            b0 = (1.0f - cs) * 0.5f / a0;
            b1 = (1.0f - cs) / a0;
        }
        b2 = b0;
        a1 = -2.0f * cs / a0;
        a2 = (1.0f - alpha) / a0;
    }
    float b0 = 1.0f, b1 = 0.0f, b2 = 0.0f, a1 = 0.0f, a2 = 0.0f;
    float z1 = 0.0f, z2 = 0.0f;
};

class SpeechChain {
public:
    // --- tuning constants (dBFS after input gain) ---------------------------------
    static constexpr float kNsMaxAttenDb = 24.0f;     // denoiser depth at full slider
    static constexpr float kGateMaxAttenDb = 12.0f;   // extra cut when nobody is speaking
    static constexpr float kGateLevelOpenDb = -30.0f; // loud sound always opens the gate
    static constexpr float kWdrcMaxGainDb = 20.0f;    // soft-speech gain at full slider
    static constexpr float kWdrcExpandDb = -70.0f;    // below: gain fades (mic self-noise)
    static constexpr float kWdrcKneeLoDb = -55.0f;    // up to here: full gain (soft speech)
    static constexpr float kWdrcKneeHiDb = -25.0f;    // here gain reaches 0 dB (loud / own voice)
    static constexpr float kWdrcMinGainDb = -12.0f;   // most a loud sound is turned down
    static constexpr float kOwnVoiceMaxDuckDb = 24.0f; // own-voice cut at full slider
    static constexpr float kOwnVoiceSlope = 2.0f;      // dB of cut per dB over the threshold
    static constexpr float kLimiterCeiling = 0.89f;   // ~ -1 dBFS

    void configure(float sampleRate) {
        mFs = sampleRate > 8000.0f ? sampleRate : 48000.0f;
        // 2nd-order Butterworth high-pass. 150 Hz removes rumble, wind and handling noise
        // and the low-frequency boom of the wearer's own voice, which otherwise masks
        // the consonants of other talkers (upward spread of masking).
        mHighPass.setHighPass(mFs, 150.0f, 0.7071f);
        mGateOpen = coef(0.005f);
        mGateClose = coef(0.150f);
        mGateEnvAtk = coef(0.002f);
        mGateEnvRel = coef(0.050f);
        mGateHoldSamples = static_cast<int32_t>(0.35f * mFs);
        mWdrcAtk = coef(0.005f);
        mWdrcRel = coef(0.080f);
        mOwnAtk = coef(0.003f);
        mOwnRel = coef(0.200f);
        mPresCoef = coef(1.0f / (2.0f * 3.14159265358979f * 1400.0f)); // ~1.4 kHz split
        mLimRel = coef(0.080f);
        reset();
    }

    void reset() {
        mHighPass.reset();
        mGateEnv = 0.0f;
        mGateGain = 1.0f;
        mGateHold = 0;
        mWdrcEnv = 0.0f;
        mOwnEnv = 0.0f;
        mPresLp = 0.0f;
        mProxFast = 0.0f;
        mProxSlow = 0.0f;
        mProxNear = 0.5f;
        mLimGain = 1.0f;
    }

    // dry / wet: mono, time-aligned (the denoiser delays `dry` to match `wet`).
    // outL / outR: n samples each.
    void process(const float *dry, const float *wet, int32_t n, const ChainParams &p,
                 float *outL, float *outR) {
        const float ns = clamp01(p.nsAmount);
        const float dyn = clamp01(p.dynAmount);
        const bool nsOn = p.denoiserActive && ns > 0.001f;

        // Slider is linear in dB of noise reduction: 0.75 -> 18 dB, 1.0 -> 24 dB.
        const float dryMix = nsOn ? dbToLin(-kNsMaxAttenDb * ns) : 1.0f;
        const float wetMix = 1.0f - dryMix;
        const float gateFloor = nsOn ? dbToLin(-kGateMaxAttenDb * ns) : 1.0f;
        const float gateLevelOpen = dbToLin(kGateLevelOpenDb);
        if (nsOn && p.speechProb > 0.5f) mGateHold = mGateHoldSamples;

        const float wdrcMaxDb = kWdrcMaxGainDb * dyn;
        const float wdrcSlope = wdrcMaxDb / (kWdrcKneeHiDb - kWdrcKneeLoDb);
        const float wdrcMinDb = kWdrcMinGainDb * dyn;

        const float ownAmount = clamp01(p.ownVoiceAmount);
        const float ownMaxDb = kOwnVoiceMaxDuckDb * ownAmount;

        const float balance = std::clamp(p.earBalance, -1.0f, 1.0f);
        const float gainL = p.makeupGain * (balance > 0.0f ? (1.0f - balance) : 1.0f);
        const float gainR = p.makeupGain * (balance < 0.0f ? (1.0f + balance) : 1.0f);
        const float focus = std::clamp(p.proximityFocus, -1.0f, 1.0f);
        const bool focusOn = focus < -0.02f || focus > 0.02f;

        for (int32_t i = 0; i < n; ++i) {
            const float d = dry[i];
            float x = nsOn ? (d * dryMix + wet[i] * wetMix) : d;

            x = mHighPass.process(x);

            // Speech gate. Driven by the denoiser's speech detector, not by level, so a
            // quiet far talker keeps it open exactly like a loud near one. Only ever
            // attenuates (never mutes), opens in ~5 ms and holds 350 ms over word gaps.
            if (nsOn) {
                const float a = std::fabs(x);
                mGateEnv += (a > mGateEnv ? mGateEnvAtk : mGateEnvRel) * (a - mGateEnv);
                const bool open = mGateHold > 0 || mGateEnv > gateLevelOpen;
                if (mGateHold > 0) --mGateHold;
                const float target = open ? 1.0f : gateFloor;
                mGateGain += (target > mGateGain ? mGateOpen : mGateClose) * (target - mGateGain);
                x *= mGateGain;
            } else {
                mGateGain = 1.0f;
            }

            if (focusOn) x = applyProximity(x, focus);

            // Own-voice ducker. With one microphone the only cue that a sound is the
            // wearer's own voice is that it is much louder than anyone else's, so sound
            // above the threshold is turned DOWN, 2 dB per dB over it, up to the slider's
            // depth. Detected here (before compression changes the levels) and applied
            // after the WDRC. It also ducks any other loud, close sound.
            float ownGain = 1.0f;
            if (ownAmount > 0.001f) {
                const float a = std::fabs(x);
                mOwnEnv += (a > mOwnEnv ? mOwnAtk : mOwnRel) * (a - mOwnEnv);
                const float over = linToDb(mOwnEnv) - p.ownVoiceThresholdDb;
                if (over > 0.0f) ownGain = dbToLin(-std::min(ownMaxDb, kOwnVoiceSlope * over));
            }

            // WDRC. Soft sounds get the full gain, gain falls smoothly as level rises, and
            // loud sounds (the wearer's own voice) are turned down. The gain curve is
            // continuous in level; the old one stepped by +8 dB at a threshold.
            if (dyn > 0.001f) {
                const float a = std::fabs(x);
                mWdrcEnv += (a > mWdrcEnv ? mWdrcAtk : mWdrcRel) * (a - mWdrcEnv);
                const float levelDb = linToDb(mWdrcEnv);
                float gDb;
                if (levelDb < kWdrcExpandDb) {
                    gDb = std::max(0.0f, wdrcMaxDb - (kWdrcExpandDb - levelDb));
                } else if (levelDb <= kWdrcKneeLoDb) {
                    gDb = wdrcMaxDb;
                } else {
                    gDb = std::max(wdrcMinDb, wdrcMaxDb - wdrcSlope * (levelDb - kWdrcKneeLoDb));
                }
                x *= dbToLin(gDb);
            }
            x *= ownGain;

            // Presence: about +4 dB above ~1.4 kHz, where consonants carry intelligibility.
            mPresLp += mPresCoef * (x - mPresLp);
            x += 0.6f * (x - mPresLp);

            const float ambient = d * p.ambientGain;
            float l = x * gainL + ambient;
            float r = x * gainR + ambient;

            // Stereo-linked peak limiter: instant attack, 80 ms release. The output can
            // never exceed the ceiling, so there is no hard clipping at any boost.
            const float peak = std::max(std::fabs(l), std::fabs(r));
            const float want = peak > kLimiterCeiling ? kLimiterCeiling / peak : 1.0f;
            if (want < mLimGain) mLimGain = want;
            else mLimGain += mLimRel * (want - mLimGain);
            outL[i] = l * mLimGain;
            outR[i] = r * mLimGain;
        }
    }

    float gateGain() const { return mGateGain; }
    float limiterGain() const { return mLimGain; }

private:
    static float clamp01(float v) { return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v); }
    static float dbToLin(float db) { return std::pow(10.0f, db * 0.05f); }
    static float linToDb(float lin) { return 20.0f * std::log10(lin + 1e-7f); }
    // One-pole smoothing coefficient for a time constant in seconds.
    float coef(float seconds) const { return 1.0f - std::exp(-1.0f / (seconds * mFs)); }

    // Near/far "mic focus" from one mic: near = louder + drier. Estimate nearness from
    // level and the fast/slow envelope ratio, then tilt gain +/-9 dB toward the slider.
    float applyProximity(float input, float focus) {
        const float a = std::fabs(input);
        mProxFast += (a > mProxFast ? 0.30f : 0.02f) * (a - mProxFast);
        mProxSlow += (a > mProxSlow ? 0.01f : 0.0015f) * (a - mProxSlow);
        const float drr = mProxFast / (mProxSlow + 1e-6f);
        const float lvlDb = 20.0f * std::log10(mProxFast + 1e-6f);
        const float lvlNear = std::clamp((lvlDb + 50.0f) / 40.0f, 0.0f, 1.0f);
        const float drrNear = std::clamp((drr - 1.2f) / 1.8f, 0.0f, 1.0f);
        const float nearness = 0.6f * lvlNear + 0.4f * drrNear;
        mProxNear += 0.0007f * (nearness - mProxNear);
        return input * dbToLin(9.0f * focus * (2.0f * mProxNear - 1.0f));
    }

    float mFs = 48000.0f;
    Biquad mHighPass;
    float mGateOpen = 0.0f, mGateClose = 0.0f, mGateEnvAtk = 0.0f, mGateEnvRel = 0.0f;
    float mGateEnv = 0.0f, mGateGain = 1.0f;
    int32_t mGateHold = 0, mGateHoldSamples = 0;
    float mWdrcAtk = 0.0f, mWdrcRel = 0.0f, mWdrcEnv = 0.0f;
    float mOwnAtk = 0.0f, mOwnRel = 0.0f, mOwnEnv = 0.0f;
    float mPresCoef = 0.18f, mPresLp = 0.0f;
    float mProxFast = 0.0f, mProxSlow = 0.0f, mProxNear = 0.5f;
    float mLimRel = 0.0f, mLimGain = 1.0f;
};

} // namespace hark

#endif // HARK_SPEECH_CHAIN_H
