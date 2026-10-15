# snippets — verbatim excerpts for README "How it works" (role 03)

Generated from line ranges; lines are copied byte for byte, cuts are `// …` lines, common
indentation removed. Re-checked by `verify_readme.py` through the `<!-- src: -->` tags.

## callback — `app/src/main/cpp/hark_audio_engine.cpp` lines 370–462

<!-- src: app/src/main/cpp/hark_audio_engine.cpp -->
```cpp
oboe::DataCallbackResult HarkAudioEngine::processDuplex(
        const float *input, int numInputFrames,
        float *output, int numOutputFrames) {
    // …
    // Input-gain slider first, so the denoiser and every level threshold downstream see
    // the mic at the level the user dialled in.
    float inGain = mInputGain.load(std::memory_order_acquire);
    for (int i = 0; i < n; ++i) mInBuf[i] = std::clamp(input[i] * inGain, -1.0f, 1.0f);

    // Denoise. mDryBuf comes back delayed to line up with mWetBuf, so the chain can mix them.
    if (mDebugBypass >= 1) {
        for (int i = 0; i < n; ++i) { mDryBuf[i] = mInBuf[i]; mWetBuf[i] = mInBuf[i]; }
    } else {
        mEnhancer.process(mInBuf, mDryBuf, mWetBuf, n);
    }
    // …
    if (mDebugBypass >= 2) {
        for (int i = 0; i < n; ++i) { mOutL[i] = mInBuf[i]; mOutR[i] = mInBuf[i]; }
    } else {
        mChain.process(mDryBuf, mWetBuf, n, params, mOutL, mOutR);
    }

    // Muted: the processed signal is still recorded and metered, but nothing is played.
    const bool muted = mOutputMuted.load(std::memory_order_acquire);
    for (int i = 0; i < n; ++i) {
        float l = mOutL[i];
        float r = mOutR[i];
        mMonoOut[i] = 0.5f * (l + r); // mono copy for the output recorder
        if (muted) continue;          // output buffer was already zeroed by FullDuplexStream
    // …
    }
    // …
    return oboe::DataCallbackResult::Continue;
}
```

## worker — `app/src/main/cpp/enhance/audio_enhancer.cpp` lines 106–129

<!-- src: app/src/main/cpp/enhance/audio_enhancer.cpp -->
```cpp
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
            sleepMicros(500);
        }
    }
}
```

## handoff — `app/src/main/cpp/enhance/audio_enhancer.cpp` lines 233–330

<!-- src: app/src/main/cpp/enhance/audio_enhancer.cpp -->
```cpp
void AudioEnhancer::process(const float* in, float* dry, float* wet, int32_t numFrames) {
    // …
    if ((m == NrMode::Rnnoise || m == NrMode::Both) && mImpl->rnnoise) {
        // …
        if (s.async) {
            // The worker thread denoises; this thread only moves samples. The output for
            // input position p is taken exactly ASYNC_LATENCY samples later. If the worker
            // has not delivered it by then, the (equally delayed) un-denoised sample is
            // used for that stretch, so audio is never dropped or stalled.
            // …
            for (int32_t i = 0; i < numFrames; ++i) {
                const float x = in[i];
                const int64_t p = s.pos;
                s.dryRing[p & dmask] = x;
                s.aIn[p & amask] = x;
                s.pos = p + 1;
                s.written.store(p + 1, std::memory_order_release);

                const int64_t src = p - Impl::ASYNC_LATENCY;
                // …
                const float d = s.dryRing[src & dmask];
                const int64_t k = src + Impl::ALGO;
                dry[i] = d;
                // …
                if (k >= validFrom && k < produced) {
                    wet[i] = s.aOut[k & amask];
                } else {
                    wet[i] = d;
                    ++missed;
                }
            }
            // …
            return;
        }
    // …
    }
// …
}
```

## chain — `app/src/main/cpp/dsp/speech_chain.h` lines 126–224

<!-- src: app/src/main/cpp/dsp/speech_chain.h -->
```cpp
void process(const float *dry, const float *wet, int32_t n, const ChainParams &p,
             float *outL, float *outR) {
    // …
    for (int32_t i = 0; i < n; ++i) {
        // …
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
    // …
    }
}
```

## safety — `app/src/main/java/com/thivyanstudios/hark/service/AudioStreamingService.kt` lines 324–332

<!-- src: app/src/main/java/com/thivyanstudios/hark/service/AudioStreamingService.kt -->
```kotlin
private fun applyOutputSafety(route: OutputRoute) {
    val unsafe = !route.isConnected || pinnedOutputIsBuiltIn ||
        route.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER ||
        route.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
    audioEngine.setOutputMuted(unsafe)
    if (unsafe && _isStreaming.value) {
        audioEngine.sendError("No earphones connected: sound output is muted to prevent feedback.")
    }
}
```
