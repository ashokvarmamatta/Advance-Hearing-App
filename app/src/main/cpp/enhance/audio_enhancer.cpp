#include "audio_enhancer.h"

#include <android/log.h>
#include <algorithm>
#include <cmath>
#include <vector>

// Optional vendored libraries — see enhance/VENDORING.md. The default build
// defines neither macro, so AudioEnhancer is a pass-through that still compiles.
#ifdef HARK_USE_RNNOISE
#include "rnnoise.h"
#endif

#ifdef HARK_USE_WEBRTC_APM
#include "modules/audio_processing/include/audio_processing.h"
#endif

#define TAG "HarkAudioEnhancer"

namespace hark {

// ---------------------------------------------------------------------------
//  Impl — holds whatever state the compiled-in libraries need.
// ---------------------------------------------------------------------------
struct AudioEnhancer::Impl {
#ifdef HARK_USE_RNNOISE
    // RNNoise runs on fixed frames (480 = 10 ms @ 48 kHz) of int16-scaled float
    // (range ~ +/-32768). The audio callback delivers smaller blocks, so we
    // accumulate input into whole frames and drain denoised output through a ring
    // buffer. Steady-state latency is ~one frame (~10 ms).
    static constexpr int32_t RNN_MAX_FRAME = 512;  // >= frameSize (480)
    static constexpr int32_t RNN_RING = 4096;      // > frameSize + max block
    DenoiseState* rnnoise = nullptr;
    int32_t frameSize = 480;
    float inAcc[RNN_MAX_FRAME] = {};
    int32_t inFill = 0;
    float outRing[RNN_RING] = {};
    int32_t outHead = 0, outTail = 0, outCount = 0;
#endif
#ifdef HARK_USE_WEBRTC_APM
    std::unique_ptr<webrtc::AudioProcessing> apm;
    std::vector<float> scratch;
#endif
};

AudioEnhancer::AudioEnhancer() : mImpl(std::make_unique<Impl>()) {}
AudioEnhancer::~AudioEnhancer() {
#ifdef HARK_USE_RNNOISE
    if (mImpl && mImpl->rnnoise) {
        rnnoise_destroy(mImpl->rnnoise);
        mImpl->rnnoise = nullptr;
    }
#endif
}

bool AudioEnhancer::isNeuralAvailable() {
#if defined(HARK_USE_RNNOISE) || defined(HARK_USE_WEBRTC_APM)
    return true;
#else
    return false;
#endif
}

void AudioEnhancer::configure(int32_t sampleRate, int32_t channelCount) {
    mSampleRate = sampleRate;
    mChannelCount = channelCount;

#ifdef HARK_USE_RNNOISE
    if (mImpl->rnnoise) rnnoise_destroy(mImpl->rnnoise);
    mImpl->rnnoise = rnnoise_create(nullptr);
    mImpl->frameSize = rnnoise_get_frame_size();
    if (mImpl->frameSize > Impl::RNN_MAX_FRAME) mImpl->frameSize = Impl::RNN_MAX_FRAME;
    mImpl->inFill = 0;
    mImpl->outHead = mImpl->outTail = mImpl->outCount = 0;
    // RNNoise expects 48 kHz. The engine targets the device-native rate (usually 48k).
    if (sampleRate != 48000) {
        __android_log_print(ANDROID_LOG_WARN, TAG,
            "RNNoise expects 48kHz but engine rate is %d; quality may suffer.", sampleRate);
    }
#endif

#ifdef HARK_USE_WEBRTC_APM
    mImpl->apm.reset(webrtc::AudioProcessingBuilder().Create());
    webrtc::AudioProcessing::Config cfg;
    cfg.high_pass_filter.enabled = true;
    cfg.echo_canceller.enabled = true;            // tame device-output -> mic leakage
    cfg.gain_controller2.enabled = true;          // AGC2
    cfg.noise_suppression.enabled = true;
    cfg.noise_suppression.level =
        webrtc::AudioProcessing::Config::NoiseSuppression::kHigh;
    mImpl->apm->ApplyConfig(cfg);
    // WebRTC APM processes fixed 10 ms frames; wire StreamConfig + ProcessStream
    // in process() once vendored (see VENDORING.md for the exact call sequence).
#endif

    __android_log_print(ANDROID_LOG_INFO, TAG,
        "Enhancer configured: %d Hz, %d ch, neuralAvailable=%d",
        sampleRate, channelCount, isNeuralAvailable() ? 1 : 0);
}

void AudioEnhancer::setMode(NrMode mode) {
    mMode.store(static_cast<int32_t>(mode), std::memory_order_release);
}

NrMode AudioEnhancer::mode() const {
    return static_cast<NrMode>(mMode.load(std::memory_order_acquire));
}

void AudioEnhancer::reset() {
#ifdef HARK_USE_RNNOISE
    mImpl->inFill = 0;
    mImpl->outHead = mImpl->outTail = mImpl->outCount = 0;
#endif
}

void AudioEnhancer::process(float* audio, int32_t numFrames) {
    const NrMode m = mode();
    if (m == NrMode::Off || audio == nullptr || numFrames <= 0) {
        return; // pass-through
    }

#ifdef HARK_USE_WEBRTC_APM
    if ((m == NrMode::WebRtc || m == NrMode::Both) && mImpl->apm) {
        // TODO(vendoring): feed `audio` through mImpl->apm in 10 ms StreamConfig
        // frames (ProcessStream). See enhance/VENDORING.md §WebRTC.
    }
#endif

#ifdef HARK_USE_RNNOISE
    if ((m == NrMode::Rnnoise || m == NrMode::Both) && mImpl->rnnoise) {
        const int32_t F = mImpl->frameSize;
        for (int32_t i = 0; i < numFrames; ++i) {
            // Accumulate one input sample (scaled to RNNoise's int16 range).
            if (mImpl->inFill < F) {
                mImpl->inAcc[mImpl->inFill++] = audio[i] * 32768.0f;
            }
            // Once a full frame is buffered, denoise it and queue the output.
            if (mImpl->inFill >= F) {
                rnnoise_process_frame(mImpl->rnnoise, mImpl->inAcc, mImpl->inAcc);
                for (int32_t k = 0; k < F; ++k) {
                    if (mImpl->outCount < Impl::RNN_RING) {
                        mImpl->outRing[mImpl->outTail] = mImpl->inAcc[k];
                        mImpl->outTail = (mImpl->outTail + 1) % Impl::RNN_RING;
                        mImpl->outCount++;
                    }
                }
                mImpl->inFill = 0;
            }
            // Emit one denoised sample (delayed ~1 frame). Until the first frame is
            // ready (startup), pass the original sample through.
            if (mImpl->outCount > 0) {
                float s = mImpl->outRing[mImpl->outHead];
                mImpl->outHead = (mImpl->outHead + 1) % Impl::RNN_RING;
                mImpl->outCount--;
                audio[i] = s / 32768.0f;
            }
        }
    }
#endif

    (void) numFrames;
}

} // namespace hark
