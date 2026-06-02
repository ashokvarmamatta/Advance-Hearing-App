#ifndef HARK_AUDIO_ENGINE_H
#define HARK_AUDIO_ENGINE_H

#include <oboe/Oboe.h>
#include <mutex>
#include <atomic>
#include <memory>
#include <cstdint>
#include <vector>
#include "enhance/audio_enhancer.h"

namespace oboe {
    class FifoBuffer;
}

class HarkAudioEngine : public oboe::AudioStreamDataCallback, public oboe::AudioStreamErrorCallback {
public:
    HarkAudioEngine();
    ~HarkAudioEngine() override;

    bool start(int32_t sampleRate, int32_t framesPerBurst);
    void stop();

    int32_t readTranscriptionData(float *target, int32_t numFrames);
    float getTranscriptionLevel();

    void setMicrophoneGain(float gain);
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

    // From oboe::AudioStreamDataCallback
    oboe::DataCallbackResult onAudioReady(
            oboe::AudioStream *audioStream,
            void *audioData,
            int32_t numFrames) override;

    // From oboe::AudioStreamErrorCallback
    void onErrorAfterClose(oboe::AudioStream *audioStream, oboe::Result error) override;

private:
    std::shared_ptr<oboe::AudioStream> mInStream;
    std::shared_ptr<oboe::AudioStream> mOutStream;

    std::unique_ptr<oboe::FifoBuffer> mFifoBuffer;
    std::unique_ptr<oboe::FifoBuffer> mTranscriptionFifo;

    // Use atomic for thread-safe access from audio thread without locking
    std::atomic<float> mGain{1.0f};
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

    // Processing state (only accessed on audio thread)
    float mEnvelope = 0.0f;
    float mPrevInput = 0.0f;
    float mPrevOutput = 0.0f;
    float mGateEnv = 0.0f;
    float mGateGain = 1.0f;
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

    // Resampling for transcription
    void pushToTranscriptionFifo(const float* data, int32_t numFrames);
    int32_t mSampleRate = 48000;
    double mResampleAccumulator = 0;

    // Pre-allocated buffers for audio processing to avoid heap allocation in callback
    static constexpr int32_t kMaxFrames = 2048;
    float mResampleBuffer[kMaxFrames]{};
    float mGainedBuffer[kMaxFrames]{};
    float mMonoOut[kMaxFrames]{};   // mono scratch for the (stereo) output path

    // Phase 2: neural/classical noise-reduction stage on the monitor (output) path.
    // Pass-through until a library is vendored (see cpp/enhance/). Driven by the
    // existing noise-suppression toggle.
    hark::AudioEnhancer mEnhancer;
};

#endif //HARK_AUDIO_ENGINE_H
