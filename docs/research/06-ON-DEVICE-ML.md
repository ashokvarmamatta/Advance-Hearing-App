# On-Device / Real-Time ML (Denoise + Transcription)

Speech enhancement, voice focus, and transcription that run locally on Android (ARM CPU, optional NNAPI/GPU/Vulkan). RTF < 1.0 = faster than real-time (good).

## A. Real-time on-device denoising
1. **GTCRN** — https://github.com/Xiaobin-Rong/gtcrn · mobile via sherpa-onnx https://github.com/k2-fsa/sherpa-onnx/releases/tag/speech-enhancement-models — ONNX Runtime, streaming+offline; **~23.7K–48.2K params**, `gtcrn_simple.onnx` a few hundred KB; **RTF ~0.07** desktop, comfortable real-time on phone ARM; license permissive/Apache (wrapper). **Verdict: top pick for live NR** — smallest, lowest-latency, Android-ready (sherpa-onnx). 16 kHz streaming fits hearing assistance.
2. **DeepFilterNet 2/3** — https://github.com/Rikorose/DeepFilterNet · papers 2305.08227, 2205.05474 — Rust core (libDF) + LADSPA real-time, full-band 48 kHz; ~1–2M params (perceptual variant ~112K/0.22 MMACs); min latency ~20 ms, no-lookahead model available; **RTF ~0.04** notebook, real-time on RPi4; a HA deployment hit ~2 ms inference. MIT/Apache. **Verdict: best-quality full-band**, but you do the ARM/NDK build (no drop-in Android lib). Strong runner-up.
3. **DPDFNet (sherpa-onnx family)** — https://github.com/k2-fsa/sherpa-onnx/releases/tag/speech-enhancement-models — ONNX via sherpa-onnx; 8.5–14.1 MB, 2.3–3.5M params; `dpdfnet2` tagged real-time/embedded. Apache-2.0. **Verdict: viable middle ground**, same integration path; benchmark on low-end devices.
4. **RNNoise** — https://github.com/xiph/rnnoise — plain C, no runtime; ~120K weights; **~60× RT x86, ~7× RT on RPi3** → essentially free on a phone; BSD. **Verdict: lightweight fallback / first stage** (quality below GTCRN/DF, 48 kHz VoIP-tuned).
5. **FSPEN / LiSenNet / UL-UNAS / ULCNet (2024–25)** — FSPEN https://ieeexplore.ieee.org/document/10446016/ , LiSenNet https://arxiv.org/pdf/2409.13285 , UL-UNAS https://arxiv.org/pdf/2503.00340 — research PyTorch, need ONNX/TFLite export; FSPEN ~79K params/89 MMACs, PESQ 2.97. **Verdict: WATCH** (no turnkey mobile runtime).

## B. Target-speaker / "voice focus" separation
6. **VoiceFilter-Lite (Google)** — https://research.google/blog/improving-on-device-speech-recognition-with-voicefilter-lite/ · papers 2009.04323, 1810.04826 — on-device by design (INT8, log-Mel features), but **no public model**. Original VoiceFilter was "not feasible for mobile." **Verdict: future R&D, not adopt-now.** Near-term substitute for "voice focus" = strong denoiser (GTCRN/DF) + VAD gate; true single-target isolation in a crowd isn't cheaply solved on-device today. (sherpa-onnx ships some separation models to prototype with.)

## C. whisper.cpp on Android (HARK already uses it)
- https://github.com/ggml-org/whisper.cpp · stream example https://github.com/ggml-org/whisper.cpp/blob/master/examples/stream/stream.cpp — ggml C/C++, CPU NEON; experimental Vulkan GPU (issue #2370); NNAPI not first-class. **MIT.**
- Model sizes (GGML): tiny ~75 MB f16 / **~31 MB q5_1**; base ~142 MB f16 / ~57 MB q5_1; large-v3-turbo ~1.5 GB / ~547 MB q5_0. Quantization q4/q5/q8.
- RTF on phone ARM: tiny/base near real-time to ~1.5–2× RT **in batch** on flagships; distil-small.en ~2× faster than RT on an S24 Ultra.
- **CRITICAL pitfall:** naive streaming (re-calling `whisper_full` on a *growing* buffer) is **~5× slower than real-time** — latency balloons 3s→10s→30s and crashes (discussion #3567). Batch on a fixed window is fast; re-decoding an ever-growing buffer is the killer.
- **Best-practice streaming:** (1) fixed sliding window — `--step 3000` / `--length 10000` / `--keep 200` ms; (2) **VAD-gate** so it only runs on speech (biggest speedup; whisper.cpp ships VAD, threshold ~0.6); (3) tiny/base (or distil-small.en) q5_1/q8_0; (4) threads = physical big cores (~4), greedy, prompt only the current window's last tokens; (5) emit finalized block on VAD silence, show interim text.
- **Verdict: keep whisper.cpp**, switch to VAD-gated fixed-window streaming. Alternative: **sherpa-onnx streaming Zipformer/transducer** (purpose-built low-latency streaming ASR on Android) if Whisper latency stays unacceptable.

## D. Inference runtimes for Android
| Runtime | Best for | Pros | Cons |
|---|---|---|---|
| **ggml** | whisper.cpp | self-contained C/C++, NEON, q4/q5/q8, no bloat (already used) | batch-oriented; streaming needs manual windowing; GPU experimental |
| **ONNX Runtime Mobile** | via **sherpa-onnx** | runs GTCRN/DPDFNet streaming today, NNAPI/XNNPACK, broad zoo | larger lib; NNAPI gains model-dependent |
| **TF Lite** | Google HW | best mobile delegates (GPU/NNAPI/Hexagon) | few SOTA SE models as TFLite; conversion friction |
| **ncnn** | ARM | tiny, NEON/Vulkan, no deps | smaller audio ecosystem |
| **MNN** | mobile | light, good ARM kernels | ecosystem gap for streaming SE |

Real-time-audio caveat (anira, https://arxiv.org/pdf/2506.12665): engines optimize *average* latency — for a live audio thread you must bound **worst-case** per-frame inference (pre-allocate, no GC/alloc in callback, run inference **off** the audio I/O thread via a ring buffer).
Pragmatic stack: **ONNX Runtime Mobile (sherpa-onnx) for the denoiser + ggml for whisper.** CPU NEON single-thread is usually enough and more predictable than NNAPI/GPU for these tiny models.

## Prioritized recommendation
**(a) Live noise reduction:** 1) **GTCRN** (16 kHz streaming, ORT/sherpa-onnx) — adopt now; 2) **DeepFilterNet 2/3** (full-band, NDK effort) or `dpdfnet2` as quality upgrade; 3) **RNNoise** low-end fallback / first stage. Skip VoiceFilter (no model) & FSPEN/LiSenNet (no runtime) — watchlist.
**(b) Live transcription:** 1) **keep whisper.cpp** re-architected to VAD-gated fixed sliding window, quantized tiny/base, threads=big cores, no growing-buffer re-decode; 2) **distil-small.en** quantized for accuracy within budget; 3) **sherpa-onnx streaming Zipformer** if Whisper streaming stays too slow.
**Pipeline:** `mic → ring buffer → GTCRN denoise (ORT) → VAD → whisper.cpp sliding-window → UI`, denoise+ASR **off** the audio I/O thread.
