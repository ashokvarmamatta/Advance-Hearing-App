// Unit tests for the native DSP: the exact code that runs in the Oboe callback.
// Built with the NDK and run on the phone by `gradlew runNativeUnitTests` (no host C++
// compiler is needed). Plain asserts, no framework: prints one line per test and
// "UNIT_TESTS n passed, m failed", exits non-zero on any failure.
#include "dsp/speech_chain.h"
#include "enhance/audio_enhancer.h"

#include <chrono>
#include <cmath>
#include <cstdio>
#include <functional>
#include <thread>
#include <vector>

namespace {

int gPass = 0, gFail = 0;
#define CHECK(cond, ...)                                                              \
    do {                                                                              \
        if (!(cond)) {                                                                \
            std::printf("    FAIL %s:%d: %s -- ", __FILE__, __LINE__, #cond);         \
            std::printf(__VA_ARGS__);                                                 \
            std::printf("\n");                                                        \
            ok = false;                                                               \
        }                                                                             \
    } while (0)

void run(const char *name, const std::function<bool()> &test) {
    const bool ok = test();
    std::printf("%s %s\n", ok ? "PASS" : "FAIL", name);
    (ok ? gPass : gFail)++;
}

constexpr float kFs = 48000.0f;
constexpr float kPi = 3.14159265358979f;

std::vector<float> sine(float freq, float amp, int n) {
    std::vector<float> v(static_cast<size_t>(n));
    for (int i = 0; i < n; ++i) v[i] = amp * std::sin(2.0f * kPi * freq * static_cast<float>(i) / kFs);
    return v;
}

float rms(const float *x, int n) {
    double s = 0;
    for (int i = 0; i < n; ++i) s += static_cast<double>(x[i]) * x[i];
    return n > 0 ? static_cast<float>(std::sqrt(s / n)) : 0.0f;
}

float db(float lin) { return 20.0f * std::log10(lin + 1e-12f); }

// Runs the chain over `in` in 192-frame blocks (the app's typical burst), dry == wet.
void runChain(hark::SpeechChain &c, const std::vector<float> &in, const hark::ChainParams &p,
              std::vector<float> &l, std::vector<float> &r) {
    l.assign(in.size(), 0.0f);
    r.assign(in.size(), 0.0f);
    for (size_t off = 0; off < in.size(); off += 192) {
        const int n = static_cast<int>(std::min<size_t>(192, in.size() - off));
        c.process(in.data() + off, in.data() + off, n, p, l.data() + off, r.data() + off);
    }
}

} // namespace

int main() {
    run("biquad high-pass 150 Hz removes DC and passes 1 kHz", [] {
        bool ok = true;
        hark::Biquad hp;
        hp.setHighPass(kFs, 150.0f, 0.7071f);
        float last = 1.0f;
        for (int i = 0; i < 48000; ++i) last = hp.process(0.5f);
        CHECK(std::fabs(last) < 1e-4f, "DC residue %g", last);
        hp.reset();
        auto s = sine(1000.0f, 0.5f, 48000);
        std::vector<float> o(s.size());
        for (size_t i = 0; i < s.size(); ++i) o[i] = hp.process(s[i]);
        const float g = db(rms(o.data() + 24000, 24000) / rms(s.data() + 24000, 24000));
        CHECK(std::fabs(g) < 0.5f, "1 kHz gain %.2f dB", g);
        return ok;
    });

    run("4th-order low-pass 7 kHz (transcription anti-alias) cuts 12 kHz by > 15 dB", [] {
        bool ok = true;
        hark::Biquad a, b;
        a.setLowPass(kFs, 7000.0f, 0.5412f);
        b.setLowPass(kFs, 7000.0f, 1.3066f);
        auto s = sine(12000.0f, 0.5f, 48000);
        std::vector<float> o(s.size());
        for (size_t i = 0; i < s.size(); ++i) o[i] = b.process(a.process(s[i]));
        const float g = db(rms(o.data() + 24000, 24000) / rms(s.data() + 24000, 24000));
        CHECK(g < -15.0f, "12 kHz gain %.2f dB", g);
        return ok;
    });

    run("limiter: output never exceeds the ceiling, even at 24x boost", [] {
        bool ok = true;
        hark::SpeechChain c;
        c.configure(kFs);
        hark::ChainParams p;
        p.makeupGain = 24.0f;
        p.dynAmount = 1.0f;
        auto in = sine(1000.0f, 0.9f, 48000);
        std::vector<float> l, r;
        runChain(c, in, p, l, r);
        float peak = 0.0f;
        for (size_t i = 0; i < l.size(); ++i) peak = std::max(peak, std::max(std::fabs(l[i]), std::fabs(r[i])));
        CHECK(peak <= hark::SpeechChain::kLimiterCeiling + 1e-5f, "peak %.5f", peak);
        return ok;
    });

    run("ear balance: +1 is right only, -1 is left only, 0 is equal", [] {
        bool ok = true;
        auto in = sine(1000.0f, 0.05f, 24000);
        for (float bal : {1.0f, -1.0f, 0.0f}) {
            hark::SpeechChain c;
            c.configure(kFs);
            hark::ChainParams p;
            p.earBalance = bal;
            std::vector<float> l, r;
            runChain(c, in, p, l, r);
            const float L = rms(l.data() + 12000, 12000), R = rms(r.data() + 12000, 12000);
            if (bal > 0) CHECK(L < 1e-6f && R > 0.01f, "bal +1: L=%g R=%g", L, R);
            if (bal < 0) CHECK(R < 1e-6f && L > 0.01f, "bal -1: L=%g R=%g", L, R);
            if (bal == 0) CHECK(std::fabs(db(L / R)) < 0.01f, "bal 0: L=%g R=%g", L, R);
        }
        return ok;
    });

    run("speech gate only attenuates: never mutes when nobody is speaking", [] {
        bool ok = true;
        hark::SpeechChain c;
        c.configure(kFs);
        hark::ChainParams p;
        p.denoiserActive = true;
        p.nsAmount = 1.0f;
        p.speechProb = 0.0f;   // detector says: no speech
        auto in = sine(1000.0f, 0.003f, 96000);   // quiet, about -53 dBFS
        std::vector<float> l, r;
        runChain(c, in, p, l, r);
        const float g = db(rms(l.data() + 48000, 48000) / rms(in.data() + 48000, 48000));
        // dry/wet identical here, so only the gate floor (-12 dB at full slider) applies,
        // plus a little presence boost at 1 kHz.
        CHECK(g > -14.0f && g < -8.0f, "gated gain %.2f dB (expected about -12 dB, never mute)", g);
        return ok;
    });

    run("WDRC: soft speech gets ~20 dB more gain than loud sound", [] {
        bool ok = true;
        auto gainAt = [](float amp) {
            hark::SpeechChain c;
            c.configure(kFs);
            hark::ChainParams p;
            p.dynAmount = 1.0f;
            auto in = sine(1000.0f, amp, 96000);
            std::vector<float> l, r;
            runChain(c, in, p, l, r);
            return db(rms(l.data() + 48000, 48000) / rms(in.data() + 48000, 48000));
        };
        const float soft = gainAt(0.0018f);   // about -58 dBFS RMS: soft speech at a distance
        const float loud = gainAt(0.14f);     // about -20 dBFS RMS: own voice at the phone
        CHECK(soft - loud > 18.0f, "soft %.2f dB, loud %.2f dB, difference %.2f dB", soft, loud, soft - loud);
        CHECK(loud < 1.5f, "loud sound gain %.2f dB (should be turned down or left alone)", loud);
        return ok;
    });

    run("control-rate gains: steady input gives a steady output (no zipper noise)", [] {
        bool ok = true;
        hark::SpeechChain c;
        c.configure(kFs);
        hark::ChainParams p;
        p.dynAmount = 1.0f;
        p.ownVoiceAmount = 1.0f;
        p.proximityFocus = 0.7f;
        auto in = sine(1000.0f, 0.02f, 144000);
        std::vector<float> l, r;
        runChain(c, in, p, l, r);
        // RMS of consecutive 10 ms windows in the last second must agree within 0.5 dB.
        float lo = 1e9f, hi = -1e9f;
        for (int w = 96000; w + 480 <= 144000; w += 480) {
            const float d = db(rms(l.data() + w, 480));
            lo = std::min(lo, d);
            hi = std::max(hi, d);
        }
        CHECK(hi - lo < 0.5f, "level ripple %.3f dB", hi - lo);
        return ok;
    });

    run("control-rate gains: a level step changes the gain without a jump", [] {
        bool ok = true;
        hark::SpeechChain c;
        c.configure(kFs);
        hark::ChainParams p;
        p.dynAmount = 1.0f;
        std::vector<float> in(96000, 0.0f);
        for (int i = 0; i < 96000; ++i) {
            // 0.002 -> 0.02 (+20 dB): the output stays under the limiter ceiling, so any
            // one-sample jump would come from the control-rate gains, not from the
            // limiter's deliberate instant attack (a step to 0.2 overshoots to ~2.0 and the
            // limiter rightly clamps it within a sample).
            const float amp = i < 48000 ? 0.002f : 0.02f;
            in[i] = amp * std::sin(2.0f * kPi * 1000.0f * static_cast<float>(i) / kFs);
        }
        // Process one sample at a time and read the control-rate gain the chain actually
        // applied. (Comparing output/input sample by sample does not work: the chain's
        // filters shift the phase, so the ratio swings near every zero crossing.)
        float worst = 0.0f, prev = -1.0f, peak = 0.0f;
        for (int i = 0; i < 96000; ++i) {
            float outL = 0.0f, outR = 0.0f;
            c.process(&in[i], &in[i], 1, p, &outL, &outR);
            const float g = c.controlGain();
            if (i > 47000 && prev > 0.0f && g > 0.0f) worst = std::max(worst, std::fabs(db(g / prev)));
            if (i >= 48000) peak = std::max(peak, std::fabs(outL));
            prev = g;
        }
        CHECK(peak < 0.89f, "output %.3f reached the limiter", peak);
        // The WDRC turns the gain down by ~20 dB here; it must glide, never step.
        CHECK(worst < 0.5f, "largest one-sample gain change %.3f dB", worst);
        return ok;
    });

#ifdef HARK_USE_RNNOISE
    run("enhancer sync mode: dry is delayed by exactly latencyFrames()", [] {
        bool ok = true;
        hark::AudioEnhancer e;
        e.configure(48000, 1, false);
        e.setMode(hark::NrMode::Rnnoise);
        const int lat = e.latencyFrames();
        std::vector<float> in(8000, 0.0f), dry(8000), wet(8000);
        in[100] = 1.0f;
        for (int off = 0; off < 8000; off += 192) {
            const int n = std::min(192, 8000 - off);
            e.process(in.data() + off, dry.data() + off, wet.data() + off, n);
        }
        int at = -1;
        for (int i = 0; i < 8000; ++i) if (dry[i] == 1.0f) { at = i; break; }
        CHECK(lat > 0 && at == 100 + lat, "impulse at %d, expected %d", at, 100 + lat);
        return ok;
    });

    run("enhancer async mode (the app): dry delayed by latencyFrames(), worker keeps up", [] {
        bool ok = true;
        hark::AudioEnhancer e;
        e.configure(48000, 1, true);
        e.setMode(hark::NrMode::Rnnoise);
        const int lat = e.latencyFrames();
        const int total = 48000;
        std::vector<float> in(total, 0.0f), dry(total), wet(total);
        for (int i = 0; i < total; ++i) in[i] = 0.01f * std::sin(2.0f * kPi * 300.0f * i / kFs);
        in[1000] = 1.0f;
        for (int off = 0; off < total; off += 192) {
            const int n = std::min(192, total - off);
            e.process(in.data() + off, dry.data() + off, wet.data() + off, n);
            std::this_thread::sleep_for(std::chrono::microseconds(4000));   // real time: 192 frames = 4 ms
        }
        int at = -1;
        for (int i = 0; i < total; ++i) if (dry[i] == 1.0f) { at = i; break; }
        CHECK(at == 1000 + lat, "impulse at %d, expected %d", at, 1000 + lat);
        const long long missed = static_cast<long long>(e.missedFrames());
        CHECK(missed < total / 10, "worker missed %lld of %d frames (semaphore wake-up too slow?)", missed, total);
        e.shutdown();
        return ok;
    });
#endif

    std::printf("UNIT_TESTS %d passed, %d failed\n", gPass, gFail);
    return gFail == 0 ? 0 : 1;
}
