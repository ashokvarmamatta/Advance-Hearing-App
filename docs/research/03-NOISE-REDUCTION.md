# Noise Reduction / Suppression — Survey & Integration Guide

Single-channel, on-device (no cloud), low-latency speech enhancement for a C++/Kotlin Android hearing app.

> **Latency note:** a hearing app's budget is tighter than VoIP — total mouth-to-ear should stay well under ~30–40 ms before comb-filter/echo artifacts appear against sound leaking around the device. **Algorithmic look-ahead matters as much as compute cost**: a fast model needing 40 ms look-ahead is worse than a cheaper one with ~0 ms.

## ML / DNN suppressors

### 1. RNNoise (Xiph) — **Rank #1 to integrate first**
- https://github.com/xiph/rnnoise · paper arXiv 1709.08243 · **License BSD-3** (commercial-friendly)
- Hybrid DSP + tiny GRU: 22 Bark-band gains + pitch comb filter; ~85k–215k params; pure C, no runtime.
- **Latency/ARM:** excellent — 48 kHz, **10 ms frames, ~0 look-ahead**, a fraction of one core; many-times-realtime on low-end ARM.
- **NDK:** easiest of all — `rnnoise_create()` / `rnnoise_process_frame()` (480-sample float frames) / `rnnoise_destroy()`, `rnnoise_model_from_file()` to swap models. Drop sources into CMake.
- Caveat: weaker than DeepFilterNet/GTCRN on hard non-stationary noise; can sound "muffly." Best baseline.

### 2. DeepFilterNet / DF2 / DF3 — **Rank #2 (high-quality tier)**
- https://github.com/Rikorose/DeepFilterNet · Android JNI https://github.com/KaleyraVideo/AndroidDeepFilterNet · papers DF1 2110.05588, DF2 2205.05474, DF3 2305.08227 · realtime ONNX https://github.com/shimondoodkin/deepfilter-rt · **License MIT/Apache-2.0**
- Two-stage: ERB-band gains + deep filtering; 48 kHz full-band; ~1.8M params (SOTA quality). Rust over `tract`; ONNX export feasible.
- **Latency/ARM:** real-time on mobile, but **watch look-ahead** — 10 ms hop (5 ms low-latency); ~1.7 ms avg/5.2 ms max per frame on a notebook; RTF ~0.04–0.19. Default DF2/3 carries tens-of-ms look-ahead → use the **low-latency config** and measure on-device.
- **NDK:** (a) use the **Kaleyra AndroidDeepFilterNet** lib (JNI, 48k/16-bit/mono in-place, ~8 MB model, NDK r21+) — far less work; or (b) export ONNX → ONNX Runtime Mobile / compile Rust `tract` for aarch64.

### 3. GTCRN — **Rank #3 (DF-class quality at RNNoise-class cost)**
- https://github.com/Xiaobin-Rong/gtcrn · via sherpa-onnx https://github.com/k2-fsa/sherpa-onnx · **License MIT**
- Grouped TCRN, **ultra-light** ~48.2k params, ~33 MMACs/s (beats RNNoise at similar size), 16 kHz wideband, has a **streaming** impl.
- **Latency/ARM:** RTF ~0.07 on i5; tiny MACs → comfortable real-time on modern ARM. 16 kHz (not full-band). Measure on-device (no Snapdragon number published).
- **NDK:** best path = **ONNX via sherpa-onnx** (prebuilt arm64-v8a libs + JNI/Kotlin bindings). Streaming model carries GRU state across frames (the thing that broke naive NSNet2).

### 4. NSNet/NSNet2 (MS DNS baseline) — **low rank**
- https://github.com/microsoft/DNS-Challenge · real-time fork https://github.com/MediaEnhanced/DNS-NSNet2 · **MIT**
- GRU spectral-gain RNN (the DNS comparison baseline), ships ONNX. **Stock ONNX export doesn't carry GRU state across runs → unsuitable for streaming without modification.** Quality now below DF/GTCRN. Use as benchmark only.

### 5. PercepNet (RNNoise successor) — **low rank for now**
- https://github.com/jzi040941/PercepNet (unofficial) · paper 2008.04259 — perceptual hybrid, <5% of a core, 48 kHz. Only unofficial impls, no production Android artifact. Higher risk than RNNoise/GTCRN.

### 6. Facebook Denoiser (Demucs) — **not recommended**
- https://github.com/facebookresearch/denoiser — causal waveform-domain, but "real-time on a **laptop CPU**" is the ceiling; far heavier than RNNoise/GTCRN, each filter step +16 ms. Bad mobile latency, PyTorch-centric.

### 7. Krisp SDK — **commercial fallback**
- https://krisp.ai/developers/ — proprietary on-device DNN, strong quality, embeddable mobile SDK, but closed binary + per-seat cost. Only if open models fall short and budget allows.

## Classical DSP suppressors

### 8. WebRTC Audio Processing Module (APM) — **Rank #1 classical / always-on front-end**
- standalone https://gitlab.freedesktop.org/pulseaudio/webrtc-audio-processing · Android .so https://github.com/Yishiba/chromium_libwebrtc_audio_preprocessing_for_android · guide https://github.com/mail2chromium/Android-Audio-Processing-Using-WebRTC · **License BSD-3**
- Mature suite: **NS + AEC3 + AGC1/AGC2 + VAD + HPF**. For a *hearing* app the **AEC + AGC are arguably more valuable than its NS** (tame speaker-into-mic leakage + level swings).
- **Latency/ARM:** built for mobile VoIP — cheap, real-time on low-end ARM, **10 ms frames**, low delay.
- **NDK:** Meson cross-build (aarch64/armv7a) or prebuilt .so. `AudioProcessingBuilder().Create()`, set `Config` (noise_suppression, echo_canceller, gain_controller), `ProcessStream()`. Fixed 10 ms frame contract.

### 9. SpeexDSP — **solid lightweight fallback**
- https://github.com/xiph/speexdsp · **BSD-style, patent-free**
- Classical preprocessor: MMSE noise suppression + AGC + VAD + dereverb (+ separate AEC). Plain C, runs on ESP32 → trivially real-time on ARM. Below WebRTC NS quality but rock-solid. Trivial CMake; `speex_preprocess_run()` per frame.

### 10. Statistical methods — **baseline/teaching tier**
- Spectral subtraction, Wiener, **MMSE-STSA / log-MMSE** (Ephraim–Malah 1984/85), **Minimum-Statistics** noise estimation (Martin), VAD. Refs: real-time spectral-sub arXiv 2302.10313; Loizou "Speech Enhancement" code.
- Cheapest of all (one FFT/frame, ~10–20 ms windows, look-ahead = one frame). log-MMSE sounds best (least musical noise). Limited on non-stationary noise. Pure C + FFT (KissFFT/PFFFT/Ne10). WebRTC NS effectively packages this class.

## Datasets / benchmarks (for training & eval)
- **Microsoft DNS-Challenge** — https://github.com/microsoft/DNS-Challenge — clean speech + noise + RIR corpora + synthesis scripts. Editions DNS-1..4 (wideband→fullband, personalized, reverb). Eval: ITU-T **P.808 → P.835** (SIG/BAK/OVRL); non-intrusive **DNSMOS / DNSMOS P.835** (arXiv 2110.01763) predicts MOS with no reference — the practical on-device metric. RNNoise/NSNet2/DeepFilterNet/GTCRN all report against this → comparable.

## Prioritized recommendation (integrate first)
1. **WebRTC APM (BSD-3)** as the always-on DSP front-end — wire NS + **AEC3 + AGC2** + VAD. AEC/AGC matter most for a hearing app. Foundation regardless of which neural model follows.
2. **RNNoise (BSD-3)** as default neural denoiser — lowest latency/CPU, trivial pure-C NDK, run on the WebRTC-cleaned signal. Best risk-adjusted start.
3. **DeepFilterNet (DF3) via Kaleyra AndroidDeepFilterNet (Apache-2.0)** as a "max clarity" mode — better non-stationary removal for a little more latency; validate low-latency config on target Snapdragons.

**Phase-2 candidates:** GTCRN (sherpa-onnx) for DF-class quality at RNNoise cost; SpeexDSP / log-MMSE as owned fallbacks; Krisp only as a paid escape hatch. **Skip:** Facebook Denoiser (laptop latency), stock NSNet2 (broken streaming state).

**Runtime chain:** `mic → WebRTC HPF+AEC+AGC → [RNNoise default | DeepFilterNet clarity] → output`, with a user toggle + DNSMOS A/B during dev.

> Verification caveat: exact mobile/Snapdragon latency for DeepFilterNet & GTCRN is **not published** (PC RTF only). Benchmark end-to-end (including look-ahead) on real target devices before committing. RNNoise/DF param counts are approximate (from papers, not repos).
