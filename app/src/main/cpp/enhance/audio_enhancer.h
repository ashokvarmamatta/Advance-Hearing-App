#ifndef HARK_AUDIO_ENHANCER_H
#define HARK_AUDIO_ENHANCER_H

#include <atomic>
#include <cstdint>
#include <memory>

// =============================================================================
//  AudioEnhancer — real-time, single-channel noise-reduction stage
// =============================================================================
//  Phase 2 of the Advance Hearing App roadmap (see docs/research/03-NOISE-REDUCTION.md).
//
//  This is a SCAFFOLD: the default build is a pass-through (no-op), so the native
//  engine compiles and runs with no extra dependencies. Two industry-standard,
//  permissively-licensed denoisers can be dropped in by defining the macros below
//  and adding their sources in CMakeLists.txt (see enhance/VENDORING.md):
//
//    HARK_USE_WEBRTC_APM  -> WebRTC Audio Processing Module (BSD-3):
//                            high-pass + AEC3 + AGC2 + noise suppressor. For a
//                            hearing app the AEC/AGC matter as much as the NS,
//                            because the device's own output leaks into the mic.
//    HARK_USE_RNNOISE     -> RNNoise (BSD-3): tiny hybrid DSP+GRU denoiser, ~0
//                            look-ahead, trivial to integrate, runs many-x real
//                            time on ARM. Good default neural denoiser.
//
//  Recommended chain (NrMode::Both): mic/monitor signal -> WebRTC (HPF+AEC+AGC+NS)
//  -> RNNoise -> rest of the DSP. All processing here is single-channel (mono),
//  matching the engine's mono Oboe streams.
//
//  Real-time contract: configure()/reset() may allocate and MUST be called off the
//  hot path (we call configure() from start()). process() and setMode() are
//  real-time safe once configured (no allocation, no locks).
// =============================================================================

namespace hark {

enum class NrMode : int32_t {
    Off     = 0,  // pass-through
    Rnnoise = 1,  // RNNoise only
    WebRtc  = 2,  // WebRTC APM only (NS + AEC + AGC + HPF)
    Both    = 3   // WebRTC front-end, then RNNoise
};

class AudioEnhancer {
public:
    AudioEnhancer();
    ~AudioEnhancer();

    // Allocate per-rate state. Call on (re)start, not inside the audio callback.
    // async = true runs the denoiser on its own thread and process() only moves samples:
    // required in the app, because the model is too slow for an audio callback thread
    // (measured on a phone: 87 % of real time, half of all audio frames lost). async = false
    // denoises inside process(), for offline runs that are not paced in real time.
    void configure(int32_t sampleRate, int32_t channelCount, bool async = false);

    // Stop the worker thread (no-op in synchronous mode). Call when the streams close.
    void shutdown();

    // Cheap, real-time safe. Takes effect on the next process() block.
    void setMode(NrMode mode);
    NrMode mode() const;

    // Returns true only when a real denoiser is compiled in (a macro is defined).
    // Lets the engine/UI report whether NR is actually doing anything.
    static bool isNeuralAvailable();

    // Denoise one block of mono float PCM. `wet` receives the denoised signal and `dry`
    // receives the INPUT DELAYED BY THE SAME LATENCY, so the two are sample-aligned and
    // can be mixed. (Mixing the undelayed input with the denoised output — what the engine
    // used to do — sums a signal with a ~30 ms late copy of itself: a comb filter that
    // doubles every voice.) Pass-through with zero latency when mode == Off or no library
    // is compiled in: dry == wet == in. Real-time safe. `in` may alias neither output.
    void process(const float* in, float* dry, float* wet, int32_t numFrames);

    // Latency of process() in frames while a denoiser is active (0 when pass-through):
    // 1439 synchronous, 1920 (40 ms) asynchronous.
    int32_t latencyFrames() const;

    // Asynchronous mode: samples played un-denoised because the worker was late.
    int64_t missedFrames() const;

    // Speech probability (0..1) of the most recently denoised frame; 1 when pass-through.
    // Audio thread only.
    float speechProbability() const { return mSpeechProb; }

    // Clear internal filter/model state (e.g. on stream restart).
    void reset();

private:
    int32_t mSampleRate = 48000;
    int32_t mChannelCount = 1;
    std::atomic<int32_t> mMode{static_cast<int32_t>(NrMode::Off)};
    float mSpeechProb = 1.0f;   // audio thread only
    bool mWasActive = false;    // audio thread only: detects Off <-> on transitions

    // Library-specific state lives in the .cpp behind #ifdef guards to keep this
    // header dependency-free.
    struct Impl;
    std::unique_ptr<Impl> mImpl;
};

} // namespace hark

#endif // HARK_AUDIO_ENHANCER_H
