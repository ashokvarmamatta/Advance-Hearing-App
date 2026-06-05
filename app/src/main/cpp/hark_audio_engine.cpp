#include "hark_audio_engine.h"
#include <android/log.h>
#include <algorithm>
#include <cmath>
#include <oboe/FifoBuffer.h>

#define TAG "HarkAudioEngine"

// Oboe's official FullDuplexStream handles input/output synchronisation (drain, cushion,
// equilibrium) — the robust replacement for the old two-stream + FIFO design.
class HarkDuplex : public oboe::FullDuplexStream {
public:
    explicit HarkDuplex(HarkAudioEngine *engine) : mEngine(engine) {}
    oboe::DataCallbackResult onBothStreamsReady(
            const void *inputData, int numInputFrames,
            void *outputData, int numOutputFrames) override {
        return mEngine->processDuplex(static_cast<const float *>(inputData), numInputFrames,
                                      static_cast<float *>(outputData), numOutputFrames);
    }
private:
    HarkAudioEngine *mEngine;
};

HarkAudioEngine::HarkAudioEngine() = default;

HarkAudioEngine::~HarkAudioEngine() {
    stop();
}

bool HarkAudioEngine::start(int32_t sampleRate, int32_t framesPerBurst) {
    std::lock_guard<std::mutex> lock(mStreamLock);
    closeStreams();

    mSampleRate = sampleRate;
    mResampleAccumulator = 0;

    // Reset processing states
    mEnvelope = 0.0f;
    mPrevInput = 0.0f;
    mPrevOutput = 0.0f;
    mGateEnv = 0.0f;
    mGateGain = 1.0f;
    mPresLp = 0.0f;
    mWdrcEnv = 0.0f;
    mProxFast = 0.0f;
    mProxSlow = 0.0f;
    mProxNear = 0.5f;
    mPreviousXRuns = 0;

    // Noise-reduction stage (RNNoise). Configure off the audio hot path.
    mEnhancer.configure(sampleRate, 1);
    mEnhancer.setMode(mIsNoiseSuppressionEnabled.load(std::memory_order_acquire)
                          ? hark::NrMode::Rnnoise
                          : hark::NrMode::Off);

    // Whisper.cpp expects 16 kHz; 10 s capacity.
    mTranscriptionFifo = std::make_unique<oboe::FifoBuffer>(sizeof(float), 160000);

    mDuplex = std::make_unique<HarkDuplex>(this);

    // ---- FULL-DUPLEX: open OUTPUT first; its callback is the FullDuplexStream ----
    oboe::AudioStreamBuilder outBuilder;
    outBuilder.setDirection(oboe::Direction::Output)
            ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
            ->setSharingMode(oboe::SharingMode::Exclusive)
            ->setFormat(oboe::AudioFormat::Float)
            ->setChannelCount(oboe::ChannelCount::Stereo) // mono mic duplicated to L/R
            ->setSampleRate(sampleRate)
            // Route as MEDIA/MOVIE so the OS sends us to the LOUDSPEAKER (or wired/BT), never
            // the quiet call EARPIECE or a telephony path. (No usage => some OEMs pick earpiece.)
            ->setUsage(oboe::Usage::Media)
            ->setContentType(oboe::ContentType::Movie)
            ->setDataCallback(mDuplex.get())
            ->setErrorCallback(this);

    if (mUseSessionEffects.load(std::memory_order_acquire)) {
        outBuilder.setSessionId(oboe::SessionId::Allocate);
    }

    // Optionally pin a specific OUTPUT device (e.g. force the phone speaker or a wired headset
    // while the mic is on a Bluetooth earbud) — separating mic and speaker kills feedback howl.
    int32_t outDev = mOutputDeviceId.load(std::memory_order_acquire);
    if (outDev > 0) outBuilder.setDeviceId(outDev);

    oboe::Result result = outBuilder.openStream(mOutStream);
    if (result != oboe::Result::OK) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "Error opening output stream: %s", oboe::convertToText(result));
        return false;
    }

    int32_t actualRate = mOutStream->getSampleRate();
    int32_t outBurst = mOutStream->getFramesPerBurst();
    mSampleRate = actualRate;
    mOutStream->setBufferSizeInFrames(outBurst * 2);

    mOutputSessionId = mUseSessionEffects.load(std::memory_order_acquire)
                       ? static_cast<int32_t>(mOutStream->getSessionId())
                       : -1;

    // ---- open INPUT second, with NO data callback (FullDuplexStream reads it) ----
    oboe::AudioStreamBuilder inBuilder;
    inBuilder.setDirection(oboe::Direction::Input)
            ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
            ->setSharingMode(oboe::SharingMode::Exclusive)
            ->setFormat(oboe::AudioFormat::Float)
            ->setChannelCount(oboe::ChannelCount::Mono)
            ->setSampleRate(actualRate)
            // NOT VoiceCommunication: that routes through the telephony/comms path, which
            // (with our playback active) makes the OS mute the uplink mic — the cause of
            // the silent/flat-waveform bug. VoiceRecognition captures ambient with minimal
            // processing and is widely supported.
            ->setInputPreset(oboe::InputPreset::VoiceRecognition)
            ->setBufferCapacityInFrames(mOutStream->getBufferCapacityInFrames() * 2)
            ->setErrorCallback(this);

    // Optionally pin a specific mic (e.g. the phone's built-in mic) instead of letting the
    // system route to a connected headset/BT mic. <=0 means auto/system default.
    int32_t inDev = mInputDeviceId.load(std::memory_order_acquire);
    if (inDev > 0) inBuilder.setDeviceId(inDev);

    result = inBuilder.openStream(mInStream);
    if (result != oboe::Result::OK) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "Error opening input stream: %s", oboe::convertToText(result));
        closeStreams();
        return false;
    }

    mDuplex->setSharedInputStream(mInStream);
    mDuplex->setSharedOutputStream(mOutStream);
    mDuplex->setNumInputBurstsCushion(1); // stability over absolute-lowest latency

    result = mDuplex->start(); // starts input then output, with drain/cushion warm-up
    if (result != oboe::Result::OK) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "FullDuplex start failed: %s", oboe::convertToText(result));
        closeStreams();
        return false;
    }
    return true;
}

void HarkAudioEngine::stop() {
    std::lock_guard<std::mutex> lock(mStreamLock);
    closeStreams();
}

void HarkAudioEngine::closeStreams() {
    if (mDuplex) mDuplex->stop();
    if (mOutStream) { mOutStream->stop(); mOutStream->close(); mOutStream.reset(); }
    if (mInStream) { mInStream->stop(); mInStream->close(); mInStream.reset(); }
    mDuplex.reset();   // releases its shared_ptr copies of the streams
    mInputRec.stop();
    mOutputRec.stop();
    mTranscriptionFifo.reset();
    mFifoBuffer.reset();
    mOutputSessionId = -1;
}

int32_t HarkAudioEngine::readTranscriptionData(float *target, int32_t numFrames) {
    if (!mTranscriptionFifo) return 0;
    return mTranscriptionFifo->read(target, numFrames);
}

float HarkAudioEngine::getTranscriptionLevel() {
    return mTranscriptionLevel.load(std::memory_order_acquire);
}
float HarkAudioEngine::getSoundHue() {
    return mSoundHue.load(std::memory_order_acquire);
}

void HarkAudioEngine::setMicrophoneGain(float gain) { mGain.store(gain, std::memory_order_release); }
void HarkAudioEngine::setInputGain(float gain) { mInputGain.store(gain, std::memory_order_release); }
void HarkAudioEngine::setInputDeviceId(int32_t deviceId) { mInputDeviceId.store(deviceId, std::memory_order_release); }
void HarkAudioEngine::setOutputDeviceId(int32_t deviceId) { mOutputDeviceId.store(deviceId, std::memory_order_release); }
void HarkAudioEngine::setAmbientGain(float gain) { mAmbientGain.store(gain, std::memory_order_release); }
void HarkAudioEngine::setNoiseSuppressionEnabled(bool enabled) {
    setNoiseSuppressionLevel(enabled ? 1.0f : 0.0f);
}
void HarkAudioEngine::setNoiseSuppressionLevel(float amount) {
    if (amount < 0.0f) amount = 0.0f;
    if (amount > 1.0f) amount = 1.0f;
    mNoiseSuppressionAmount.store(amount, std::memory_order_release);
    bool on = amount > 0.001f;
    mIsNoiseSuppressionEnabled.store(on, std::memory_order_release);
    // RNNoise only (never stack two suppressors). The slider controls the dry/wet
    // MIX in the callback, NOT a gate — so it can never mute speech.
    mEnhancer.setMode(on ? hark::NrMode::Rnnoise : hark::NrMode::Off);
}
void HarkAudioEngine::setEarBalance(float balance) {
    if (balance < -1.0f) balance = -1.0f;
    if (balance > 1.0f) balance = 1.0f;
    mEarBalance.store(balance, std::memory_order_release);
}
void HarkAudioEngine::setNoiseGateThreshold(float threshold) {
    mNoiseGateThreshold.store(threshold, std::memory_order_release);
}
void HarkAudioEngine::setDynamicsProcessingEnabled(bool enabled) {
    setDynamicsLevel(enabled ? 1.0f : 0.0f);
}
void HarkAudioEngine::setDynamicsLevel(float amount) {
    if (amount < 0.0f) amount = 0.0f;
    if (amount > 1.0f) amount = 1.0f;
    mDynamicsAmount.store(amount, std::memory_order_release);
    mIsDynamicsProcessingEnabled.store(amount > 0.001f, std::memory_order_release);
}
void HarkAudioEngine::setProximityFocus(float focus) {
    if (focus < -1.0f) focus = -1.0f;
    if (focus > 1.0f) focus = 1.0f;
    mProximityFocus.store(focus, std::memory_order_release);
}
void HarkAudioEngine::setUseSessionEffects(bool enabled) {
    mUseSessionEffects.store(enabled, std::memory_order_release);
}
int32_t HarkAudioEngine::getOutputSessionId() const {
    return mOutputSessionId;
}
bool HarkAudioEngine::startRecording(const char *micPath, const char *outPath, int32_t rate) {
    bool a = mInputRec.start(micPath, static_cast<uint32_t>(rate));
    bool b = mOutputRec.start(outPath, static_cast<uint32_t>(rate));
    return a && b;
}
void HarkAudioEngine::stopRecording() {
    mInputRec.stop();
    mOutputRec.stop();
}
bool HarkAudioEngine::isRecording() const {
    return mInputRec.active() || mOutputRec.active();
}
void HarkAudioEngine::setTranscriptModeEnabled(bool enabled) {
    mIsTranscriptModeEnabled.store(enabled, std::memory_order_release);
}

// Feed the 16 kHz transcription tap + update the RMS level meter from mic input.
void HarkAudioEngine::tapTranscription(const float *input, int32_t numFrames) {
    float currentGain = mGain.load(std::memory_order_acquire);
    float inGain = mInputGain.load(std::memory_order_acquire);
    float transcriptionGain = currentGain * inGain * 10.0f;
    int32_t n = std::min(numFrames, kMaxFrames);
    float rawSum = 0.0f;
    int crossings = 0;
    for (int i = 0; i < n; ++i) {
        float s = input[i];
        mGainedBuffer[i] = s * transcriptionGain;  // amplified copy for Whisper
        float gi = s * inGain;                      // level meter reflects MIC input gain
        rawSum += gi * gi;                          // (so the mic waveform grows with mic gain)
        int sign = (s > 0.0f) ? 1 : (s < 0.0f ? -1 : mPrevSign);
        if (sign != 0 && mPrevSign != 0 && sign != mPrevSign) crossings++;
        if (sign != 0) mPrevSign = sign;
    }
    // Zero-crossing rate → sound-character hue. High ZCR (broadband noise/hiss) -> high hue;
    // low ZCR (tonal music / voiced speech) -> low hue. Smoothed so a given sound is stable.
    if (n > 0) {
        float zcr = static_cast<float>(crossings) / static_cast<float>(n); // ~0..0.5
        float hue = zcr * 2.5f;
        if (hue > 1.0f) hue = 1.0f;
        float curHue = mSoundHue.load(std::memory_order_acquire);
        mSoundHue.store(curHue * 0.85f + hue * 0.15f, std::memory_order_release);
    }
    // Level meter reflects the actual mic input (independent of Boost/Mic sliders), so the
    // waveform stays responsive and never saturates when the gain is cranked.
    float rms = (n > 0) ? std::sqrt(rawSum / static_cast<float>(n)) : 0.0f;
    float alpha = 0.1f;
    float cur = mTranscriptionLevel.load(std::memory_order_acquire);
    mTranscriptionLevel.store(cur * (1.0f - alpha) + rms * alpha, std::memory_order_release);
    pushToTranscriptionFifo(mGainedBuffer, n);
}

oboe::DataCallbackResult HarkAudioEngine::processDuplex(
        const float *input, int numInputFrames,
        float *output, int numOutputFrames) {

    int32_t channels = mOutStream ? mOutStream->getChannelCount() : 2;
    if (channels < 1) channels = 1;

    // FullDuplexStream already silenced `output`. n = frames we can actually process.
    int n = std::min(std::min(numInputFrames, numOutputFrames), kMaxFrames);
    if (n <= 0 || input == nullptr) {
        return oboe::DataCallbackResult::Continue;
    }

    // Transcription tap + level meter from the raw mic.
    tapTranscription(input, n);
    mInputRec.push(input, n);   // record raw mic (no-op unless recording)

    if (mIsTranscriptModeEnabled.load(std::memory_order_acquire)) {
        return oboe::DataCallbackResult::Continue; // monitor stays silent in transcript mode
    }

    float currentGain = mGain.load(std::memory_order_acquire);
    float currentAmbientGain = mAmbientGain.load(std::memory_order_acquire);
    float nsAmount = mNoiseSuppressionAmount.load(std::memory_order_acquire);  // 0..1
    float dynAmount = mDynamicsAmount.load(std::memory_order_acquire);          // 0..1
    bool nsEnabled = nsAmount > 0.001f;
    float balance = mEarBalance.load(std::memory_order_acquire); // -1 L .. +1 R

    float gainL = currentGain * (balance > 0.0f ? (1.0f - balance) : 1.0f);
    float gainR = currentGain * (balance < 0.0f ? (1.0f + balance) : 1.0f);

    // RNNoise: keep a dry copy, denoise into mInputScratch, then mix dry/wet. RNNoise is a
    // proper speech denoiser, so we lean on it heavily (wet up to 0.9) — it suppresses the
    // noise without removing voice. A little dry is kept so it never sounds artificial.
    float wet = 0.0f;
    if (nsEnabled) {
        for (int i = 0; i < n; ++i) mInputScratch[i] = input[i];
        mEnhancer.process(mInputScratch, n);   // mInputScratch now = wet (denoised)
        wet = 0.9f * nsAmount;
    }

    float inGain = mInputGain.load(std::memory_order_acquire);
    for (int i = 0; i < n; i++) {
        float dry = input[i] * inGain;
        float wetS = mInputScratch[i] * inGain;
        float den = nsEnabled ? (dry * (1.0f - wet) + wetS * wet) : dry;

        float hp = applySpeechEnhancement(den);    // gentle fixed ~110 Hz high-pass
        float gated = applyNoiseGate(hp);          // soft expander: silence the noise floor between words
        float px = applyProximity(gated);          // near/far focus (neutral = passthrough)
        float comp = applyWdrc(px, dynAmount);      // gentle WDRC
        float clear = applyPresence(comp);          // lift the consonant band for intelligibility

        float ambientSignal = dry * currentAmbientGain;
        float mixL = clear * gainL + ambientSignal;
        float mixR = clear * gainR + ambientSignal;

        float peak = std::max(std::fabs(mixL), std::fabs(mixR));
        if (peak > 1e-6f) {
            float lim = applySoftKneeLimiter(peak);
            float g = lim / peak;
            mixL *= g;
            mixR *= g;
        }
        mixL = std::clamp(mixL, -1.0f, 1.0f);
        mixR = std::clamp(mixR, -1.0f, 1.0f);

        if (channels >= 2) {
            output[i * channels] = mixL;
            output[i * channels + 1] = mixR;
            for (int c = 2; c < channels; ++c) output[i * channels + c] = mixL;
        } else {
            output[i] = 0.5f * (mixL + mixR);
        }
        mMonoOut[i] = 0.5f * (mixL + mixR); // mono copy for the output recorder
    }
    mOutputRec.push(mMonoOut, n);  // record processed output (no-op unless recording)
    // Frames beyond n are already silent (FullDuplexStream memset the output buffer).

    if (mOutStream) {
        auto xr = mOutStream->getXRunCount();
        if (xr && xr.value() > mPreviousXRuns) {
            mPreviousXRuns = xr.value();
            int32_t newSize = mOutStream->getBufferSizeInFrames() + mOutStream->getFramesPerBurst();
            mOutStream->setBufferSizeInFrames(newSize);
        }
    }

    return oboe::DataCallbackResult::Continue;
}

void HarkAudioEngine::pushToTranscriptionFifo(const float* data, int32_t numFrames) {
    if (!mTranscriptionFifo || !data || numFrames <= 0) return;

    double skip = (double)mSampleRate / 16000.0;
    int32_t resampledCount = 0;

    while (mResampleAccumulator < (double)numFrames) {
        int index = (int)mResampleAccumulator;
        if (index >= 0 && index < numFrames) {
            mResampleBuffer[resampledCount++] = data[index];
            if (resampledCount >= kMaxFrames) break;
        }
        mResampleAccumulator += skip;
    }
    mResampleAccumulator -= (double)numFrames;

    if (resampledCount > 0) {
        int32_t written = mTranscriptionFifo->write(mResampleBuffer, resampledCount);
        if (written < resampledCount) {
            float dump[256];
            while (mTranscriptionFifo->read(dump, 256) > 0);
        }
    }
}

// Gentle 1st-order high-pass (~110 Hz @ 48 kHz) — removes rumble/handling noise
// without thinning the voice. (a = exp(-2*pi*fc/fs) ≈ 0.9857.)
float HarkAudioEngine::applySpeechEnhancement(float input) {
    const float a = 0.9857f;
    float output = a * (mPrevOutput + input - mPrevInput);
    mPrevInput = input;
    mPrevOutput = output;
    return output;
}

float HarkAudioEngine::applySoftKneeLimiter(float input) {
    const float threshold = 0.89f;   // ~ -1 dBFS
    const float kneeWidth = 0.2f;
    const float attack = 0.2f;       // fast attack on the magnitude envelope
    const float release = 0.02f;     // ~ smooth release
    float absInput = std::abs(input);

    if (absInput > mEnvelope) {
        mEnvelope = absInput * attack + mEnvelope * (1.0f - attack);
    } else {
        mEnvelope = absInput * release + mEnvelope * (1.0f - release);
    }

    if (mEnvelope <= threshold - kneeWidth / 2.0f) return input;
    if (mEnvelope >= threshold + kneeWidth / 2.0f) return (input > 0) ? threshold : -threshold;

    float diff = mEnvelope - (threshold - kneeWidth / 2.0f);
    float reduction = (diff * diff) / (2.0f * kneeWidth);
    return input * (1.0f - reduction / mEnvelope);
}

// Soft downward expander ("noise gate done right"). When the denoised signal sits below a
// speech threshold it is the noise floor between words, so we attenuate it; when speech is
// present it passes at unity. Opens fast (never clips a word onset) and closes slowly (no
// chatter). Strength scales with the noise-suppression slider; at 0 it is fully bypassed.
// THIS is what stops boosting from amplifying the noise floor — the old version was a no-op.
float HarkAudioEngine::applyNoiseGate(float input) {
    float amount = mNoiseSuppressionAmount.load(std::memory_order_acquire);
    if (amount <= 0.001f) { mGateGain = 1.0f; return input; }

    float a = std::fabs(input);
    if (a > mGateEnv) mGateEnv = a * 0.40f + mGateEnv * 0.60f;     // fast attack
    else              mGateEnv = a * 0.004f + mGateEnv * 0.996f;    // slow release

    float thr = 0.004f + amount * 0.020f;            // speech / noise-floor boundary
    float target;
    if (mGateEnv >= thr) {
        target = 1.0f;
    } else {
        float floorG = 1.0f - amount * 0.95f;        // down to ~ -26 dB under the floor
        float r = mGateEnv / thr;                    // 0..1
        target = floorG + (1.0f - floorG) * r * r;   // soft knee toward the floor
    }
    if (target > mGateGain) mGateGain += 0.30f * (target - mGateGain);   // open fast
    else                    mGateGain += 0.015f * (target - mGateGain);  // close slow
    return input * mGateGain;
}

// Presence / clarity: lift the consonant band (~1.4 kHz and up) a few dB. Speech
// intelligibility lives in the consonants, so this is what makes the voice sound *clear*
// rather than merely loud. Cheap one-pole split: out = in + k*(in - lowpass(in)).
float HarkAudioEngine::applyPresence(float input) {
    mPresLp += 0.18f * (input - mPresLp);   // ~1.4 kHz low-pass @ 48 kHz
    float high = input - mPresLp;            // everything above ~1.4 kHz
    return input + 0.6f * high;              // ~ +4 dB consonant emphasis
}

// Gentle WDRC: lift soft sounds toward a target, but only modestly (≤ ~3.5x) so it
// doesn't pump or amplify the noise floor. `amount` (0..1) = depth.
float HarkAudioEngine::applyWdrc(float input, float amount) {
    if (amount <= 0.001f) return input;
    float a = std::fabs(input);
    if (a > mWdrcEnv) mWdrcEnv = a * 0.2f + mWdrcEnv * 0.8f;        // attack
    else              mWdrcEnv = a * 0.02f + mWdrcEnv * 0.98f;       // slow release

    const float target = 0.15f;
    const float floorEnv = 0.02f; // below this it's the noise floor — don't lift it (~ -34 dBFS)
    float env = mWdrcEnv;
    if (env < floorEnv) return input;

    float g = target / env;
    if (g < 1.0f) g = 1.0f;
    float maxG = 1.0f + amount * 4.0f;  // up to ~5x (+14 dB) — lifts small/quiet voices
    if (g > maxG) g = maxG;
    g = 1.0f + amount * (g - 1.0f);
    return input * g;
}

// Near/far "mic focus" from a single mono mic. Near = louder + drier (high DRR);
// far = quieter + reverberant. Estimate nearness (level + fast/slow-envelope ratio),
// then tilt gain ±9 dB toward the slider's end. Neutral centre = passthrough.
float HarkAudioEngine::applyProximity(float input) {
    float focus = mProximityFocus.load(std::memory_order_acquire); // -1 far .. +1 near
    if (focus > -0.02f && focus < 0.02f) return input;

    float a = std::fabs(input);
    mProxFast += (a > mProxFast ? 0.30f : 0.02f) * (a - mProxFast);
    mProxSlow += (a > mProxSlow ? 0.01f : 0.0015f) * (a - mProxSlow);

    float drr = mProxFast / (mProxSlow + 1e-6f);
    float lvlDb = 20.0f * std::log10(mProxFast + 1e-6f);
    float lvlNear = std::clamp((lvlDb + 50.0f) / 40.0f, 0.0f, 1.0f);
    float drrNear = std::clamp((drr - 1.2f) / 1.8f, 0.0f, 1.0f);
    float nearness = 0.6f * lvlNear + 0.4f * drrNear;
    mProxNear += 0.0007f * (nearness - mProxNear);

    float emphasis = focus * (2.0f * mProxNear - 1.0f);
    float gainDb = 9.0f * emphasis;
    return input * std::pow(10.0f, gainDb / 20.0f);
}

void HarkAudioEngine::onErrorAfterClose(oboe::AudioStream *audioStream, oboe::Result error) {
    __android_log_print(ANDROID_LOG_ERROR, TAG, "Stream error: %s", oboe::convertToText(error));
}
