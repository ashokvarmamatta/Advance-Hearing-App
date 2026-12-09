#include "audio_enhancer.h"
#include <semaphore.h>
#include <ctime>

#include <android/log.h>
#include <algorithm>
#include <atomic>
#include <cmath>
#include <cstdio>
#include <iterator>
#include <sched.h>
#include <sys/resource.h>
#include <thread>
#include <time.h>
#include <unistd.h>

#ifdef HARK_USE_RNNOISE
#include "rnnoise.h"
#endif

#define TAG "HarkAudioEnhancer"

namespace hark {

namespace {

// Best effort: keep the denoiser worker on the fastest cores. The audio callback thread
// tends to sit on slow cores at a low clock, which is where this model took 87 % of real
// time; a normal thread on a fast core needs a fraction of that.
void pinToFastCores() {
    long freq[16] = {0};
    long best = 0;
    for (int c = 0; c < 16; ++c) {
        char path[96];
        snprintf(path, sizeof(path), "/sys/devices/system/cpu/cpu%d/cpufreq/cpuinfo_max_freq", c);
        FILE *f = fopen(path, "r");
        if (!f) continue;
        if (fscanf(f, "%ld", &freq[c]) != 1) freq[c] = 0;
        fclose(f);
        best = std::max(best, freq[c]);
    }
    if (best <= 0) return;
    cpu_set_t set;
    CPU_ZERO(&set);
    int n = 0;
    for (int c = 0; c < 16; ++c) {
        if (freq[c] * 10 >= best * 8) { CPU_SET(c, &set); ++n; }
    }
    if (n > 0 && sched_setaffinity(0, sizeof(set), &set) != 0) {
        __android_log_print(ANDROID_LOG_WARN, TAG, "could not pin denoiser worker to fast cores");
    }
    setpriority(PRIO_PROCESS, 0, -10);
}

} // namespace

// ---------------------------------------------------------------------------
//  Impl
// ---------------------------------------------------------------------------
struct AudioEnhancer::Impl {
#ifdef HARK_USE_RNNOISE
    // RNNoise works on 480-sample frames (10 ms @ 48 kHz) of int16-scaled float and its
    // output is two frames late (it synthesises from the PREVIOUS frame's spectrum).
    static constexpr int32_t F = 480;
    static constexpr int32_t ALGO = 2 * F;            // delay inside RNNoise
    static constexpr int32_t SYNC_LATENCY = ALGO + F - 1;      // 1439: inline framing
    static constexpr int32_t WORKER_BUDGET = F;                // 10 ms for the worker to finish
    static constexpr int32_t ASYNC_LATENCY = ALGO + F + WORKER_BUDGET;  // 1920 = 40 ms
    static constexpr int32_t DRY_RING = 4096;         // power of two, > either latency
    static constexpr int32_t A_RING = 16384;          // power of two, async in/out rings

    DenoiseState* rnnoise = nullptr;
    bool async = false;

    // Dry delay line (both modes), addressed by absolute input position.
    float dryRing[DRY_RING] = {};
    int64_t pos = 0;            // audio thread: samples accepted since configure()
    int64_t activeSince = 0;    // audio thread: `pos` when the denoiser was last switched on

    // --- synchronous mode (offline harness): RNNoise runs inside process() ---
    float inAcc[F] = {};
    int32_t inFill = 0;
    float outRing[DRY_RING] = {};
    int32_t outHead = 0, outTail = 0, outCount = 0;

    // --- asynchronous mode (the app): RNNoise runs on a worker thread ---
    // Both rings are addressed by absolute input position. aOut[m] holds the denoised
    // version of input sample (m - ALGO); positions in [validFrom, produced) are valid.
    float aIn[A_RING] = {};
    float aOut[A_RING] = {};
    std::atomic<int64_t> written{0};
    std::atomic<int64_t> produced{0};
    std::atomic<int64_t> validFrom{0};
    std::atomic<int64_t> misses{0};
    std::atomic<float> vad{1.0f};
    std::atomic<bool> run{false};
    std::thread worker;
    // Wakes the worker when the audio thread completes a 480-sample frame (~100 posts/s).
    // sem_post is lock-free and safe on the audio thread; it replaced a 500 us polling sleep
    // that woke the worker ~2000 times a second whether or not there was work.
    sem_t wake{};

    Impl() { sem_init(&wake, 0, 0); }
    ~Impl() { sem_destroy(&wake); }

    void stopWorker() {
        if (run.exchange(false)) {
            sem_post(&wake);
            if (worker.joinable()) worker.join();
        }
    }

    void waitForWork() {
        timespec ts{};
        clock_gettime(CLOCK_REALTIME, &ts);
        ts.tv_nsec += 50 * 1000000L;   // safety net only; normally woken by the audio thread
        if (ts.tv_nsec >= 1000000000L) { ts.tv_sec += 1; ts.tv_nsec -= 1000000000L; }
        sem_timedwait(&wake, &ts);
    }

    void workerLoop() {
        pinToFastCores();
        const int64_t mask = A_RING - 1;
        int64_t consumed = produced.load();
        float frame[F];
        while (run.load(std::memory_order_acquire)) {
            const int64_t w = written.load(std::memory_order_acquire);
            // Too far behind to be useful (or the input ring has lapped us): jump to the
            // newest whole frame. The skipped stretch is played un-denoised by process().
            if (w - consumed > 3 * F) {
                consumed = (w / F) * F - F;
                validFrom.store(consumed, std::memory_order_release);
            }
            if (w - consumed >= F) {
                for (int32_t t = 0; t < F; ++t) frame[t] = aIn[(consumed + t) & mask] * 32768.0f;
                vad.store(rnnoise_process_frame(rnnoise, frame, frame), std::memory_order_release);
                for (int32_t t = 0; t < F; ++t) aOut[(consumed + t) & mask] = frame[t] / 32768.0f;
                consumed += F;
                produced.store(consumed, std::memory_order_release);
            } else {
                waitForWork();
            }
        }
    }
#endif
};

AudioEnhancer::AudioEnhancer() : mImpl(std::make_unique<Impl>()) {}

AudioEnhancer::~AudioEnhancer() {
#ifdef HARK_USE_RNNOISE
    if (mImpl) {
        mImpl->stopWorker();
        if (mImpl->rnnoise) {
            rnnoise_destroy(mImpl->rnnoise);
            mImpl->rnnoise = nullptr;
        }
    }
#endif
}

bool AudioEnhancer::isNeuralAvailable() {
#if defined(HARK_USE_RNNOISE)
    return true;
#else
    return false;
#endif
}

void AudioEnhancer::configure(int32_t sampleRate, int32_t channelCount, bool async) {
    mSampleRate = sampleRate;
    mChannelCount = channelCount;

#ifdef HARK_USE_RNNOISE
    mImpl->stopWorker();
    if (mImpl->rnnoise) rnnoise_destroy(mImpl->rnnoise);
    mImpl->rnnoise = rnnoise_create(nullptr);
    mImpl->async = async;
    mImpl->pos = 0;
    mImpl->activeSince = 0;
    mImpl->inFill = 0;
    mImpl->outHead = mImpl->outTail = mImpl->outCount = 0;
    std::fill(std::begin(mImpl->dryRing), std::end(mImpl->dryRing), 0.0f);
    std::fill(std::begin(mImpl->outRing), std::end(mImpl->outRing), 0.0f);
    std::fill(std::begin(mImpl->aIn), std::end(mImpl->aIn), 0.0f);
    std::fill(std::begin(mImpl->aOut), std::end(mImpl->aOut), 0.0f);
    mImpl->written.store(0);
    mImpl->produced.store(0);
    mImpl->validFrom.store(0);
    mImpl->misses.store(0);
    mImpl->vad.store(1.0f);
    mSpeechProb = 1.0f;
    mWasActive = false;
    if (sampleRate != 48000) {
        __android_log_print(ANDROID_LOG_WARN, TAG,
            "RNNoise expects 48kHz but engine rate is %d; quality may suffer.", sampleRate);
    }
    if (async) {
        mImpl->run.store(true);
        mImpl->worker = std::thread([this] { mImpl->workerLoop(); });
    }
#else
    (void) async;
#endif

    __android_log_print(ANDROID_LOG_INFO, TAG,
        "Enhancer configured: %d Hz, %d ch, neuralAvailable=%d, async=%d",
        sampleRate, channelCount, isNeuralAvailable() ? 1 : 0, async ? 1 : 0);
}

void AudioEnhancer::shutdown() {
#ifdef HARK_USE_RNNOISE
    mImpl->stopWorker();
#endif
}

void AudioEnhancer::setMode(NrMode mode) {
    mMode.store(static_cast<int32_t>(mode), std::memory_order_release);
}

NrMode AudioEnhancer::mode() const {
    return static_cast<NrMode>(mMode.load(std::memory_order_acquire));
}

void AudioEnhancer::reset() {
    mSpeechProb = 1.0f;
    mWasActive = false;   // next active block re-arms the start-up silence
}

int32_t AudioEnhancer::latencyFrames() const {
#ifdef HARK_USE_RNNOISE
    const NrMode m = mode();
    if ((m == NrMode::Rnnoise || m == NrMode::Both) && mImpl->rnnoise) {
        return mImpl->async ? Impl::ASYNC_LATENCY : Impl::SYNC_LATENCY;
    }
#endif
    return 0;
}

int64_t AudioEnhancer::missedFrames() const {
#ifdef HARK_USE_RNNOISE
    return mImpl->misses.load(std::memory_order_relaxed);
#else
    return 0;
#endif
}

void AudioEnhancer::process(const float* in, float* dry, float* wet, int32_t numFrames) {
    if (in == nullptr || dry == nullptr || wet == nullptr || numFrames <= 0) return;
    const NrMode m = mode();

#ifdef HARK_USE_RNNOISE
    if ((m == NrMode::Rnnoise || m == NrMode::Both) && mImpl->rnnoise) {
        Impl &s = *mImpl;
        if (!mWasActive) {          // just switched on: nothing before this point is valid
            s.activeSince = s.pos;
            s.inFill = 0;
            s.outHead = s.outTail = s.outCount = 0;
            mWasActive = true;
        }
        const int64_t dmask = Impl::DRY_RING - 1;

        if (s.async) {
            // The worker thread denoises; this thread only moves samples. The output for
            // input position p is taken exactly ASYNC_LATENCY samples later. If the worker
            // has not delivered it by then, the (equally delayed) un-denoised sample is
            // used for that stretch, so audio is never dropped or stalled.
            const int64_t amask = Impl::A_RING - 1;
            int64_t produced = s.produced.load(std::memory_order_acquire);
            int64_t validFrom = s.validFrom.load(std::memory_order_acquire);
            int64_t missed = 0;
            for (int32_t i = 0; i < numFrames; ++i) {
                const float x = in[i];
                const int64_t p = s.pos;
                s.dryRing[p & dmask] = x;
                s.aIn[p & amask] = x;
                s.pos = p + 1;
                s.written.store(p + 1, std::memory_order_release);

                const int64_t src = p - Impl::ASYNC_LATENCY;
                if (src < s.activeSince) {
                    dry[i] = 0.0f;
                    wet[i] = 0.0f;
                    continue;
                }
                const float d = s.dryRing[src & dmask];
                const int64_t k = src + Impl::ALGO;
                dry[i] = d;
                if (k >= produced) {   // the worker may have finished during this block
                    produced = s.produced.load(std::memory_order_acquire);
                    validFrom = s.validFrom.load(std::memory_order_acquire);
                }
                if (k >= validFrom && k < produced) {
                    wet[i] = s.aOut[k & amask];
                } else {
                    wet[i] = d;
                    ++missed;
                }
            }
            if (missed) s.misses.fetch_add(missed, std::memory_order_relaxed);
            if (s.pos / Impl::F != (s.pos - numFrames) / Impl::F) sem_post(&s.wake);   // a frame is ready
            mSpeechProb = s.vad.load(std::memory_order_acquire);
            return;
        }

        // Synchronous mode: denoise inline (offline harness; too slow for an audio thread).
        for (int32_t i = 0; i < numFrames; ++i) {
            const float x = in[i];
            const int64_t p = s.pos;
            s.dryRing[p & dmask] = x;
            s.pos = p + 1;
            const int64_t src = p - Impl::SYNC_LATENCY;
            dry[i] = src >= s.activeSince ? s.dryRing[src & dmask] : 0.0f;

            s.inAcc[s.inFill++] = x * 32768.0f;
            if (s.inFill >= Impl::F) {
                mSpeechProb = rnnoise_process_frame(s.rnnoise, s.inAcc, s.inAcc);
                for (int32_t k = 0; k < Impl::F; ++k) {
                    if (s.outCount < Impl::DRY_RING) {
                        s.outRing[s.outTail] = s.inAcc[k];
                        s.outTail = (s.outTail + 1) & (Impl::DRY_RING - 1);
                        s.outCount++;
                    }
                }
                s.inFill = 0;
            }
            if (s.outCount > 0) {
                wet[i] = s.outRing[s.outHead] / 32768.0f;
                s.outHead = (s.outHead + 1) & (Impl::DRY_RING - 1);
                s.outCount--;
            } else {
                wet[i] = 0.0f;   // start-up: first frame not ready yet
            }
        }
        return;
    }
#endif

    // Pass-through.
    mWasActive = false;
    mSpeechProb = 1.0f;
    for (int32_t i = 0; i < numFrames; ++i) {
        dry[i] = in[i];
        wet[i] = in[i];
    }
}

} // namespace hark
