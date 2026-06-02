#include "hark_audio_engine.h"
#include <android/log.h>
#include <algorithm>
#include <cmath>
#include <oboe/FifoBuffer.h>

#define TAG "HarkAudioEngine"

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
    mWdrcEnv = 0.0f;
    mProxFast = 0.0f;
    mProxSlow = 0.0f;
    mProxNear = 0.5f;

    // Configure the noise-reduction stage for this rate (mono). Done here, off the
    // audio callback hot path. Pass-through unless a denoiser library is compiled in.
    mEnhancer.configure(sampleRate, 1);
    mEnhancer.setMode(mIsNoiseSuppressionEnabled.load(std::memory_order_acquire)
                          ? hark::NrMode::Both
                          : hark::NrMode::Off);

    uint32_t fifoCapacity = static_cast<uint32_t>(framesPerBurst) * 8;
    mFifoBuffer = std::make_unique<oboe::FifoBuffer>(sizeof(float), fifoCapacity);

    // Whisper.cpp usually expects 16kHz audio.
    // 16000 * 10 seconds = 160000 samples capacity.
    mTranscriptionFifo = std::make_unique<oboe::FifoBuffer>(sizeof(float), 160000);

    oboe::AudioStreamBuilder inBuilder;
    inBuilder.setDirection(oboe::Direction::Input)
            ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
            ->setSharingMode(oboe::SharingMode::Exclusive)
            ->setFormat(oboe::AudioFormat::Float)
            ->setChannelCount(oboe::ChannelCount::Mono)
            ->setSampleRate(sampleRate)
            ->setInputPreset(oboe::InputPreset::VoiceCommunication)
            ->setDataCallback(this)
            ->setErrorCallback(this);

    oboe::Result result = inBuilder.openStream(mInStream);
    if (result != oboe::Result::OK) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "Error opening input stream: %s", oboe::convertToText(result));
        return false;
    }

    oboe::AudioStreamBuilder outBuilder;
    outBuilder.setDirection(oboe::Direction::Output)
            ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
            ->setSharingMode(oboe::SharingMode::Exclusive)
            ->setFormat(oboe::AudioFormat::Float)
            // Stereo output so we can steer level to each ear independently.
            ->setChannelCount(oboe::ChannelCount::Stereo)
            ->setSampleRate(sampleRate)
            ->setDataCallback(this)
            ->setErrorCallback(this);

    // Opt-in: allocate a session id so Java audio effects (LoudnessEnhancer etc.) can
    // attach. Only when the user enabled extra loudness — otherwise keep the fast path.
    if (mUseSessionEffects.load(std::memory_order_acquire)) {
        outBuilder.setSessionId(oboe::SessionId::Allocate);
    }

    result = outBuilder.openStream(mOutStream);
    if (result != oboe::Result::OK) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "Error opening output stream: %s", oboe::convertToText(result));
        closeStreams();
        return false;
    }

    mOutStream->setBufferSizeInFrames(framesPerBurst * 2);

    // Capture the allocated output session id (if any) for Java-side effect attachment.
    mOutputSessionId = mUseSessionEffects.load(std::memory_order_acquire)
                       ? static_cast<int32_t>(mOutStream->getSessionId())
                       : -1;
    __android_log_print(ANDROID_LOG_INFO, TAG, "Output session id: %d", mOutputSessionId);

    mInStream->requestStart();
    mOutStream->requestStart();

    return true;
}

void HarkAudioEngine::stop() {
    std::lock_guard<std::mutex> lock(mStreamLock);
    closeStreams();
}

void HarkAudioEngine::closeStreams() {
    if (mOutStream) { mOutStream->stop(); mOutStream->close(); mOutStream.reset(); }
    if (mInStream) { mInStream->stop(); mInStream->close(); mInStream.reset(); }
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

void HarkAudioEngine::setMicrophoneGain(float gain) { mGain.store(gain, std::memory_order_release); }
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
    // Drives the neural/classical denoiser stage...
    mEnhancer.setMode(on ? hark::NrMode::Both : hark::NrMode::Off);
    // ...and the noise gate gets stronger as suppression increases, so cranking the
    // boost never amplifies the noise floor between words.
    mNoiseGateThreshold.store(amount * 0.025f, std::memory_order_release);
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
void HarkAudioEngine::setTranscriptModeEnabled(bool enabled) {
    mIsTranscriptModeEnabled.store(enabled, std::memory_order_release);
}

oboe::DataCallbackResult HarkAudioEngine::onAudioReady(
        oboe::AudioStream *audioStream,
        void *audioData,
        int32_t numFrames) {

    if (audioStream->getDirection() == oboe::Direction::Input) {
        mFifoBuffer->write(audioData, numFrames);

        // Apply gain to transcription data as well so Whisper gets a usable signal
        float currentGain = mGain.load(std::memory_order_acquire);
        auto *inputData = static_cast<const float*>(audioData);

        // Boost gain specifically for transcription on emulators if needed
        float transcriptionGain = currentGain * 10.0f;

        float sumSquares = 0.0f;
        int32_t framesToProcess = std::min(numFrames, kMaxFrames);
        for (int i = 0; i < framesToProcess; ++i) {
            float sample = inputData[i] * transcriptionGain;
            mGainedBuffer[i] = sample;
            sumSquares += sample * sample;
        }

        // Calculate RMS level for visualization/gating
        float rms = std::sqrt(sumSquares / static_cast<float>(framesToProcess));

        // Exponential moving average for smoothing the level
        float alpha = 0.1f;
        float currentLevel = mTranscriptionLevel.load(std::memory_order_acquire);
        mTranscriptionLevel.store(currentLevel * (1.0f - alpha) + rms * alpha, std::memory_order_release);

        pushToTranscriptionFifo(mGainedBuffer, framesToProcess);
    } else {
        auto *outputData = static_cast<float *>(audioData);
        int32_t channels = audioStream->getChannelCount();   // usually 2 (stereo)
        if (channels < 1) channels = 1;
        int32_t totalSamples = numFrames * channels;

        if (mIsTranscriptModeEnabled.load(std::memory_order_acquire)) {
            std::fill_n(outputData, totalSamples, 0.0f);
            return oboe::DataCallbackResult::Continue;
        }

        // FIFO holds MONO mic samples; read mono then expand to the output layout.
        int32_t monoFrames = std::min(numFrames, kMaxFrames);
        int32_t framesRead = mFifoBuffer->read(mMonoOut, monoFrames);

        float currentGain = mGain.load(std::memory_order_acquire);
        float currentAmbientGain = mAmbientGain.load(std::memory_order_acquire);
        float nsAmount = mNoiseSuppressionAmount.load(std::memory_order_acquire);  // 0..1
        float dynAmount = mDynamicsAmount.load(std::memory_order_acquire);          // 0..1
        bool nsEnabled = nsAmount > 0.001f;
        float balance = mEarBalance.load(std::memory_order_acquire); // -1 L .. +1 R

        // Per-ear gains: attenuate the opposite ear as the slider moves.
        float gainL = currentGain * (balance > 0.0f ? (1.0f - balance) : 1.0f);
        float gainR = currentGain * (balance < 0.0f ? (1.0f + balance) : 1.0f);

        if (framesRead > 0) {
            // NOISE REDUCTION stage: neural/classical denoiser in place (mono) before gain.
            // Pass-through until a lib is vendored (see cpp/enhance/).
            if (nsEnabled) {
                mEnhancer.process(mMonoOut, framesRead);
            }

            for (int i = 0; i < framesRead; i++) {
                float rawSample = mMonoOut[i];

                // 1. Speech enhancement (high-pass), blended by the suppression amount.
                //    Called every sample so the filter state stays continuous.
                float enhanced = applySpeechEnhancement(rawSample);
                float processedSample = rawSample + nsAmount * (enhanced - rawSample);

                // 2. Noise gate: stop the boost from amplifying the noise floor.
                processedSample = applyNoiseGate(processedSample);

                // 2b. Near/far mic focus (emphasise close voice vs a distant TV).
                processedSample = applyProximity(processedSample);

                // 3. WDRC: upward compression — lift quiet speech a lot, loud sounds little.
                //    This is the "advanced" boost (a flat volume slider can't do this).
                processedSample = applyWdrc(processedSample, dynAmount);

                float ambientSignal = rawSample * currentAmbientGain;
                float mixL = processedSample * gainL + ambientSignal;
                float mixR = processedSample * gainR + ambientSignal;

                // 4. SAFETY: a soft-knee limiter ALWAYS runs (the big boost can overshoot),
                //    computed on a mono reference and applied equally to both ears.
                {
                    float monoRef = processedSample * currentGain + ambientSignal;
                    float limited = applySoftKneeLimiter(monoRef);
                    float reduction = (std::fabs(monoRef) > 1e-6f) ? (limited / monoRef) : 1.0f;
                    mixL *= reduction;
                    mixR *= reduction;
                }
                mixL = std::clamp(mixL, -1.0f, 1.0f);
                mixR = std::clamp(mixR, -1.0f, 1.0f);

                if (channels >= 2) {
                    outputData[i * channels] = mixL;
                    outputData[i * channels + 1] = mixR;
                    for (int c = 2; c < channels; ++c) outputData[i * channels + c] = mixL;
                } else {
                    outputData[i] = 0.5f * (mixL + mixR); // mono fallback
                }
            }

            if (framesRead < numFrames) {
                std::fill_n(outputData + framesRead * channels,
                            (numFrames - framesRead) * channels, 0.0f);
            }
        } else {
            std::fill_n(outputData, totalSamples, 0.0f);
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
            // FIFO overflow - clear it to avoid stale data
            // Reading in larger chunks is more efficient than sample-by-sample
            float dump[256];
            while(mTranscriptionFifo->read(dump, 256) > 0);
        }
    }
}


float HarkAudioEngine::applySpeechEnhancement(float input) {
    // Simple DC-offset / High-pass filter to reduce low-end rumble
    float output = input - mPrevInput + 0.95f * mPrevOutput;
    mPrevInput = input;
    mPrevOutput = output;
    return output;
}

float HarkAudioEngine::applySoftKneeLimiter(float input) {
    const float threshold = 0.8f;
    const float kneeWidth = 0.2f;
    const float attack = 0.01f;
    const float release = 0.1f;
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

float HarkAudioEngine::applyNoiseGate(float input) {
    float thr = mNoiseGateThreshold.load(std::memory_order_acquire);
    if (thr <= 0.0f) return input;
    float a = std::fabs(input);
    // Fast attack so speech opens the gate instantly; slow release so it doesn't chatter.
    if (a > mGateEnv) mGateEnv = a * 0.5f + mGateEnv * 0.5f;
    else              mGateEnv = a * 0.02f + mGateEnv * 0.98f;
    float target = (mGateEnv >= thr) ? 1.0f : 0.0f;
    // Smooth the gate gain to avoid clicks.
    mGateGain += (target - mGateGain) * 0.05f;
    return input * mGateGain;
}

// Wide Dynamic Range Compression (upward): boost quiet sounds toward a target level so
// soft speech becomes clearly audible, while loud sounds are left alone (the limiter caps
// them). `amount` (0..1) sets how aggressively quiet sounds are lifted. This is the core
// hearing-aid behaviour from the research — a plain gain slider cannot do this.
float HarkAudioEngine::applyWdrc(float input, float amount) {
    if (amount <= 0.001f) return input;
    float a = std::fabs(input);
    // Envelope follower: fast attack, slow release.
    if (a > mWdrcEnv) mWdrcEnv = a * 0.3f + mWdrcEnv * 0.7f;
    else              mWdrcEnv = a * 0.05f + mWdrcEnv * 0.95f;

    const float target = 0.2f;     // desired level for quiet speech
    const float floorEnv = 0.0008f; // below this it's noise — leave it to the gate
    float env = mWdrcEnv;
    if (env < floorEnv) return input;

    float g = target / env;        // > 1 when the signal is quieter than the target
    if (g < 1.0f) g = 1.0f;        // never attenuate here (that's the limiter's job)
    float maxG = 1.0f + amount * 7.0f; // up to ~8x extra lift for very quiet sounds
    if (g > maxG) g = maxG;
    g = 1.0f + amount * (g - 1.0f); // scale the lift by the slider
    return input * g;
}

// Near/far "mic focus" from a single mono mic (see docs/research). Distance leaves
// monaural cues: near sounds are LOUDER (inverse-square) and DRIER (high direct-to-
// reverberant ratio); far sounds are quieter and more reverberant. We estimate
// "nearness" from a level cue + a DRR proxy (fast/slow envelope ratio), then tilt the
// gain toward whichever end the focus slider selects (±9 dB, centre = no change).
float HarkAudioEngine::applyProximity(float input) {
    float focus = mProximityFocus.load(std::memory_order_acquire); // -1 far .. +1 near
    if (focus > -0.02f && focus < 0.02f) return input;             // neutral = passthrough

    float a = std::fabs(input);
    // Fast env tracks direct/transient energy; slow env tracks the reverberant floor.
    mProxFast += (a > mProxFast ? 0.30f : 0.02f) * (a - mProxFast);
    mProxSlow += (a > mProxSlow ? 0.01f : 0.0015f) * (a - mProxSlow);

    float drr = mProxFast / (mProxSlow + 1e-6f);                   // ~1 far, >~2 near
    float lvlDb = 20.0f * std::log10(mProxFast + 1e-6f);
    float lvlNear = std::clamp((lvlDb + 50.0f) / 40.0f, 0.0f, 1.0f); // -50dB->far .. -10dB->near
    float drrNear = std::clamp((drr - 1.2f) / 1.8f, 0.0f, 1.0f);
    float nearness = 0.6f * lvlNear + 0.4f * drrNear;             // level-dominant fusion
    mProxNear += 0.0007f * (nearness - mProxNear);               // ~30 ms smoothing

    // emphasis > 0 when the frame's class matches the slider's focus.
    float emphasis = focus * (2.0f * mProxNear - 1.0f);
    float gainDb = 9.0f * emphasis;
    return input * std::pow(10.0f, gainDb / 20.0f);
}

void HarkAudioEngine::onErrorAfterClose(oboe::AudioStream *audioStream, oboe::Result error) {
    __android_log_print(ANDROID_LOG_ERROR, TAG, "Stream error: %s", oboe::convertToText(error));
}
