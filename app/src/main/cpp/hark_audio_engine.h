#ifndef HARK_AUDIO_ENGINE_H
#define HARK_AUDIO_ENGINE_H

#include <oboe/Oboe.h>
#include <oboe/FullDuplexStream.h>
#include <mutex>
#include <atomic>
#include <memory>
#include <cstdint>
#include <vector>
#include <thread>
#include "enhance/audio_enhancer.h"
#include "dsp/speech_chain.h"
#include "wav_recorder.h"

namespace oboe {
    class FifoBuffer;
}

class HarkDuplex; // FullDuplexStream subclass defined in the .cpp

// The device the OUTPUT stream is really playing to, as AAudio reports it (not the one we asked
// for). Updated by Oboe's routing callback when Android moves the stream in place (Android
// versions whose AAudio has a routing-changed callback); set from getDeviceIds() at every open.
//   kRouteUnknown (-1): not known (OpenSL ES fallback) -> the Kotlin mute decision alone applies.
//   0: several devices at once (mirrored) or none -> never approved, stays silent.
class RouteWatch : public oboe::AudioStreamRoutingCallback {
public:
    static constexpr int32_t kRouteUnknown = -1;
    std::atomic<int32_t> device{kRouteUnknown};
    void onRoutingChanged(oboe::AudioStream *, const int32_t *ids, int32_t count) override {
        device.store(count == 1 && ids != nullptr ? ids[0] : 0, std::memory_order_release);
    }
};

class HarkAudioEngine : public oboe::AudioStreamErrorCallback {
public:
    // Engine state, as reported to Kotlin in the diagnostics snapshot.
    enum class State : int32_t { Stopped = 0, Running = 1, Restarting = 2, Failed = 3 };

    // Diagnostics snapshot layout (getDiagnostics). Kotlin reads the same indices
    // (audio/EngineDiagnostics.kt); append new fields at the end only.
    enum Diag : int32_t {
        kDiagState = 0, kDiagRestarts, kDiagOutLatencyMs, kDiagInLatencyMs, kDiagDspLatencyMs,
        kDiagTotalLatencyMs, kDiagOutExclusive, kDiagInExclusive, kDiagOutLowLatency,
        kDiagInLowLatency, kDiagOutMMap, kDiagInMMap, kDiagOutXRuns, kDiagInXRuns,
        kDiagOutBufferFrames, kDiagOutBurst, kDiagSampleRate, kDiagTranscriptionDrops,
        kDiagCpuPercent, kDiagLateCallbacks, kDiagCount
    };
    HarkAudioEngine();
    ~HarkAudioEngine();

    bool start(int32_t sampleRate, int32_t framesPerBurst);
    void stop();

    // Fills out[0..kDiagCount) (see Diag). Latencies are measured from stream timestamps
    // (calculateLatencyMillis), -1 when the stream cannot report one. Not for the audio thread.
    int32_t getDiagnostics(float *out, int32_t capacity);

    int32_t readTranscriptionData(float *target, int32_t numFrames);
    float getTranscriptionLevel();
    float getSoundHue();   // 0..1 spectral-character hue for the waveform colouring

    void setMicrophoneGain(float gain);
    void setInputGain(float gain);   // mic input sensitivity (applied before processing)
    void setInputDeviceId(int32_t deviceId); // <=0 = auto/system default; >0 = force this mic
    void setOutputDeviceId(int32_t deviceId); // <=0 = auto/system default; >0 = force this output
    void setAmbientGain(float gain);
    void setNoiseSuppressionEnabled(bool enabled);
    void setDynamicsProcessingEnabled(bool enabled);
    void setTranscriptModeEnabled(bool enabled);
    // -1.0 = full LEFT ear, 0 = centred, +1.0 = full RIGHT ear.
    void setEarBalance(float balance);
    // Unused: the gate is now driven by the denoiser speech detector, not a level
    // threshold. Kept so the JNI surface stays stable.
    void setNoiseGateThreshold(float threshold);
    // 0..1 amount controls: noise suppression (denoiser depth + speech-gate depth)
    // and dynamics (WDRC: lifts quiet speech, turns loud sounds down).
    void setNoiseSuppressionLevel(float amount);
    void setDynamicsLevel(float amount);
    // -1 = emphasise FAR sounds (e.g. a TV), 0 = neutral, +1 = emphasise NEAR (own voice).
    void setProximityFocus(float focus);
    // 0..1 depth of the own-voice ducker: sound much louder than a normal-distance talker
    // (the wearer's own voice at the phone) is turned down. 0 = off.
    void setOwnVoiceReduction(float amount);
    // Silence the monitor output while still capturing, processing, metering and
    // recording. Used whenever the output is the phone's own loudspeaker (mic + speaker
    // in one body = feedback howl), and for measurement runs.
    void setOutputMuted(bool muted);

    // Feedback safety at the callback (X1). Kotlin approves the one output device it has
    // checked is safe (not the phone's own speaker/earpiece). When AAudio reports the stream
    // is routed anywhere else, the callback plays silence until Kotlin approves the new device.
    // routedOutput(): the device id the output really plays to (RouteWatch values above).
    int32_t routedOutput() const { return mRoute->device.load(std::memory_order_acquire); }
    void approveOutput(int32_t deviceId) { mApprovedOutput.store(deviceId, std::memory_order_release); }

    // When enabled (BEFORE start), the output stream allocates an audio session id so
    // Java audio effects (LoudnessEnhancer, DynamicsProcessing) can attach. This may
    // disable the lowest-latency MMAP path, so it's opt-in (driven by "extra loudness").
    void setUseSessionEffects(bool enabled);
    // The allocated output session id, or -1 if none / not started.
    int32_t getOutputSessionId() const;

    // Record raw mic input + processed output to two WAV files (for analysis).
    bool startRecording(const char *micPath, const char *outPath, int32_t rate);
    void stopRecording();
    bool isRecording() const;

    // Called by HarkDuplex (the FullDuplexStream) when both streams have data ready.
    // input = mono mic (numInputFrames), output = stereo speaker (numOutputFrames).
    oboe::DataCallbackResult processDuplex(
            const float *input, int numInputFrames,
            float *output, int numOutputFrames);

    // From oboe::AudioStreamErrorCallback
    void onErrorAfterClose(oboe::AudioStream *audioStream, oboe::Result error) override;

private:
    std::shared_ptr<oboe::AudioStream> mInStream;
    std::shared_ptr<oboe::AudioStream> mOutStream;

    std::unique_ptr<oboe::FifoBuffer> mFifoBuffer;
    std::unique_ptr<oboe::FifoBuffer> mTranscriptionFifo;
    std::unique_ptr<HarkDuplex> mDuplex;

    // Use atomic for thread-safe access from audio thread without locking
    std::atomic<float> mGain{1.0f};
    std::atomic<float> mInputGain{1.0f};
    std::atomic<int32_t> mInputDeviceId{-1};
    std::atomic<int32_t> mOutputDeviceId{-1};
    std::atomic<float> mAmbientGain{0.0f};
    std::atomic<bool> mIsNoiseSuppressionEnabled{false};
    std::atomic<bool> mIsDynamicsProcessingEnabled{false};
    std::atomic<bool> mIsTranscriptModeEnabled{false};
    std::atomic<float> mEarBalance{0.0f};          // -1 left .. +1 right
    std::atomic<float> mNoiseGateThreshold{0.0f};  // linear; 0 = off
    std::atomic<float> mNoiseSuppressionAmount{0.0f}; // 0..1
    std::atomic<float> mDynamicsAmount{0.0f};         // 0..1 (WDRC depth)
    std::atomic<bool> mUseSessionEffects{false};
    std::atomic<int32_t> mOutputSessionId{-1};
    std::atomic<float> mProximityFocus{0.0f}; // -1 far .. +1 near
    std::atomic<float> mOwnVoiceAmount{0.0f}; // 0..1
    std::atomic<bool> mOutputMuted{true};      // muted until the service says the route is safe
    std::shared_ptr<RouteWatch> mRoute = std::make_shared<RouteWatch>();
    std::atomic<int32_t> mApprovedOutput{0};   // 0 = nothing approved

    // Live audio level for transcription gating/visuals
    std::atomic<float> mTranscriptionLevel{0.0f};
    // "Sound character" hue 0..1 (cheap zero-crossing-rate proxy): tonal/voiced sounds
    // (music, speech) sit low; broadband noise/hiss sits high. Same sound -> same hue.
    std::atomic<float> mSoundHue{0.0f};
    int mPrevSign = 0; // audio-thread only, for ZCR

    // The hearing DSP itself (high-pass, speech gate, WDRC, presence, limiter). Lives in
    // dsp/speech_chain.h so it can also be run offline on WAV files. Audio thread only.
    hark::SpeechChain mChain;
    // 4th-order low-pass ahead of the 16 kHz transcription decimator (anti-aliasing).
    hark::Biquad mTapLp1, mTapLp2;

    // Stream health counters (written on the audio thread, read at stop). They exist
    // because a capture path that silently delivers half the frames looks fine in the UI.
    std::atomic<int64_t> mStatCallbacks{0};
    std::atomic<int64_t> mStatInFrames{0};
    std::atomic<int64_t> mStatOutFrames{0};
    std::atomic<int64_t> mStatShortReads{0};
    std::atomic<int64_t> mStatBusyNanos{0};   // time spent inside the callback
    std::atomic<int64_t> mStatMaxNanos{0};    // slowest single callback
    std::atomic<int64_t> mStatLate{0};        // callbacks slower than their own audio
    int32_t mDebugBypass = 0;                 // bench: 1 = skip denoiser, 2 = skip all DSP
    int64_t mStartNanos = 0;
    void logStreamStats();

    std::mutex mStreamLock;

    void closeStreams();
    // Opens and starts both streams. Caller holds mStreamLock. pinOutput=false ignores the
    // user's pinned output device (used when that device has just disappeared).
    bool openStreamsLocked(bool pinOutput);
    void logGrantedModes();

    // ---- Disconnect recovery (X1 gate A2) -----------------------------------------------
    // Oboe closes a disconnected stream on its own thread and then calls onErrorAfterClose.
    // The streams are reopened on a separate restart thread (never on Oboe's callback thread,
    // never on the audio thread). One restart at a time; stop() always wins.
    void restartAfterDisconnect();
    std::atomic<bool> mWantRunning{false};      // the user wants audio on
    std::atomic<bool> mRestartPending{false};   // a restart thread is queued or running
    std::atomic<int32_t> mRestartCount{0};
    std::atomic<int32_t> mState{static_cast<int32_t>(State::Stopped)};
    // Raw pointers of the CURRENT streams, so an error callback from an already replaced
    // stream (the second stream of the pair reporting the same unplug) is ignored.
    std::atomic<oboe::AudioStream *> mLiveOut{nullptr};
    std::atomic<oboe::AudioStream *> mLiveIn{nullptr};
    std::thread mRestartThread;
    std::mutex mRestartThreadLock;
    std::atomic<int64_t> mTranscriptionDrops{0}; // 16 kHz samples dropped because the reader fell behind

    void tapTranscription(const float* input, int32_t numFrames);

    // Resampling for transcription
    void pushToTranscriptionFifo(const float* data, int32_t numFrames);
    static constexpr int32_t kEngineSampleRate = 48000; // RNNoise is a 48 kHz model
    int32_t mSampleRate = kEngineSampleRate;
    double mResampleAccumulator = 0;

    // Pre-allocated buffers for audio processing to avoid heap allocation in callback
    static constexpr int32_t kMaxFrames = 2048;
    float mResampleBuffer[kMaxFrames]{};
    float mGainedBuffer[kMaxFrames]{};
    float mMonoOut[kMaxFrames]{};      // mono copy of the output for the recorder
    float mInBuf[kMaxFrames]{};        // mic after the input-gain slider
    float mDryBuf[kMaxFrames]{};       // mic delayed to line up with the denoiser output
    float mWetBuf[kMaxFrames]{};       // denoiser output
    float mOutL[kMaxFrames]{};
    float mOutR[kMaxFrames]{};
    int32_t mPreviousXRuns = 0;        // for adaptive buffer growth

    // Neural noise reduction (RNNoise). Driven by the noise-suppression slider.
    hark::AudioEnhancer mEnhancer;

    WavRecorder mInputRec;   // raw mic
    WavRecorder mOutputRec;  // processed output (mono)
};

#endif //HARK_AUDIO_ENGINE_H
