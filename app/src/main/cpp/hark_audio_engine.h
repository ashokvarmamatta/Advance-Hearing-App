#ifndef HARK_AUDIO_ENGINE_H
#define HARK_AUDIO_ENGINE_H

#include <oboe/Oboe.h>
#include <oboe/FullDuplexStream.h>
#include <mutex>
#include <atomic>
#include <memory>
#include <cstdint>
#include <vector>
#include "enhance/audio_enhancer.h"
#include "wav_recorder.h"

namespace oboe {
    class FifoBuffer;
}

class HarkDuplex; // FullDuplexStream subclass defined in the .cpp

class HarkAudioEngine : public oboe::AudioStreamErrorCallback {
public:
    HarkAudioEngine();
    ~HarkAudioEngine();

    bool start(int32_t sampleRate, int32_t framesPerBurst);
    void stop();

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
    // Linear amplitude gate threshold (0 disables). Below it, output is attenuated so
    // boosting the gain does not amplify the noise floor between words.
    void setNoiseGateThreshold(float threshold);
    // 0..1 amount controls: noise suppression (HPF blend + gate strength + denoiser)
    // and dynamics (WDRC upward compression — lifts quiet speech, caps loud sounds).
    void setNoiseSuppressionLevel(float amount);
    void setDynamicsLevel(float amount);
    // -1 = emphasise FAR sounds (e.g. a TV), 0 = neutral, +1 = emphasise NEAR (own voice).
    void setProximityFocus(float focus);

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
    int32_t mOutputSessionId = -1;
    std::atomic<float> mProximityFocus{0.0f}; // -1 far .. +1 near

    // Live audio level for transcription gating/visuals
    std::atomic<float> mTranscriptionLevel{0.0f};
    // "Sound character" hue 0..1 (cheap zero-crossing-rate proxy): tonal/voiced sounds
    // (music, speech) sit low; broadband noise/hiss sits high. Same sound -> same hue.
    std::atomic<float> mSoundHue{0.0f};
    int mPrevSign = 0; // audio-thread only, for ZCR

    // Processing state (only accessed on audio thread)
    float mEnvelope = 0.0f;
    float mPrevInput = 0.0f;
    float mPrevOutput = 0.0f;
    float mGateEnv = 0.0f;
    float mGateGain = 1.0f;
    float mPresLp = 0.0f;    // presence/clarity one-pole low-pass state (audio-thread only)
    float mWdrcEnv = 0.0f;   // WDRC envelope follower (audio-thread only)
    // Proximity (near/far focus) state — DRR-proxy via fast/slow envelopes + level.
    float mProxFast = 0.0f;
    float mProxSlow = 0.0f;
    float mProxNear = 0.5f;

    std::mutex mStreamLock;

    void closeStreams();
    float applySpeechEnhancement(float input);
    float applySoftKneeLimiter(float input);
    float applyNoiseGate(float input);
    float applyWdrc(float input, float amount);  // upward compression for quiet sounds
    float applyProximity(float input);           // near/far focus (DRR-proxy)
    float applyPresence(float input);            // consonant-band lift for intelligibility

    void tapTranscription(const float* input, int32_t numFrames);

    // Resampling for transcription
    void pushToTranscriptionFifo(const float* data, int32_t numFrames);
    int32_t mSampleRate = 48000;
    double mResampleAccumulator = 0;

    // Pre-allocated buffers for audio processing to avoid heap allocation in callback
    static constexpr int32_t kMaxFrames = 2048;
    float mResampleBuffer[kMaxFrames]{};
    float mGainedBuffer[kMaxFrames]{};
    float mMonoOut[kMaxFrames]{};      // mono scratch for the (stereo) output path
    float mInputScratch[kMaxFrames]{}; // full-duplex: mic read inside the output callback
    float mDryScratch[kMaxFrames]{};   // dry copy for the RNNoise dry/wet mix
    int32_t mWarmupRemaining = 0;      // prime the input buffer before consuming (anti-glitch)
    int32_t mPreviousXRuns = 0;        // for adaptive buffer growth

    // Phase 2: neural/classical noise-reduction stage on the monitor (output) path.
    // Pass-through until a library is vendored (see cpp/enhance/). Driven by the
    // existing noise-suppression toggle.
    hark::AudioEnhancer mEnhancer;

    WavRecorder mInputRec;   // raw mic
    WavRecorder mOutputRec;  // processed output (mono)
};

#endif //HARK_AUDIO_ENGINE_H
