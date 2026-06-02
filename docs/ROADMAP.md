# Advance Hearing App — Build Roadmap

Phased plan derived from `docs/research/`. The app starts from HARK's proven architecture (Oboe engine, Hilt/Compose/Room/DataStore, whisper.cpp) and evolves the audio quality, output flexibility, and latency.

## Design principles (from research)
- **Output-agnostic, latency-honest.** Any output (speaker / wired / USB / BT). Detect the active route; run true "live mode" only on wired/USB/speaker; on **A2DP Bluetooth warn or reroute to SCO / LE Audio** — never pretend BT is zero-lag.
- **Processing budget <5–8 ms** end-to-end; prefer causal / low-look-ahead DSP & models; prefer closed (occluding) earphones to avoid comb-filtering.
- **Run DSP/ML off the audio I/O thread** via a lock-free ring buffer; bound worst-case per-frame cost; zero alloc/lock/IO in the Oboe callback.
- **Permissive licenses only in shipped code** (Oboe/WebRTC/RNNoise/whisper.cpp/GTCRN/DeepFilterNet/libebur128). openMHA (AGPL) & TheOpenHearingProject (GPL) = reference/reimplement only.

## Phase 0 — Project base (clone & rebrand HARK)
- New module from HARK: keep Oboe engine, Hilt DI, Compose UI, Room, DataStore, whisper.cpp.
- New identity: app name "Advance Hearing", new package/namespace, reset version.
- **Drop the ASHA/Bluetooth gate**: remove `disableHearingAidPriority` / hearing-aid-only routing; replace with output-route detection + a "live-usable?" indicator per the latency table.

## Phase 1 — Output-agnostic low-latency engine
- Rebuild the native engine around Oboe **`FullDuplexStream`** (LiveEffect pattern): output-driven callback, non-blocking input read, `LowLatency` + `Exclusive` MMAP, device-native rate/burst, buffer = burst×2, adaptive growth on `getXRunCount()`.
- Implement `onErrorAfterClose()` rebuild + Kotlin `AudioDeviceCallback`; for BT voice use `setCommunicationDevice()` (API 33+).
- UX: diagnostics (MMAP/sharing/perf-mode/measured latency); per-output "live / lag" badge.

## Phase 2 — Strong noise reduction
- **WebRTC APM** front-end (BSD): HPF + **AEC3 + AGC2** + VAD (AEC/AGC tame speaker→mic leakage + level swings).
- **RNNoise** (BSD, pure C) as default neural denoiser on the cleaned signal.
- **GTCRN via sherpa-onnx** (Apache) and/or **DeepFilterNet** (MIT/Apache) as a "Max Clarity" mode; A/B with DNSMOS during dev. Run all NR off the audio thread.

## Phase 3 — Voice boosting & stability
- Port **Tympan/BTNRH multiband WDRC** (level-dependent per-band gain) — the core "stable, clear, comfortable" boost.
- Frequency-shaping EQ (RBJ biquads): presence boost 1–4 kHz, tilt control; optional **NAL-NL2** fit from an in-app audiogram (see Phase 5).
- Speech-clarity stage (transient/consonant emphasis + de-esser); slow **AGC / LUFS** leveling (~−16 LUFS, libebur128); soft-knee **look-ahead limiter** (safety + anti-clip) as the last stage.
- Final chain: `HPF → NR → [filterbank → multiband WDRC → recombine] → EQ → clarity → AGC/LUFS → limiter`.

## Phase 4 — Better transcription
- Re-architect whisper.cpp to **VAD-gated fixed sliding window** (`step≈3 s`, `length≈10 s`, `keep≈200 ms`); quantized tiny/base (q5_1/q8_0); threads = big cores; no growing-buffer re-decode. Optional distil-small.en; optional sherpa-onnx streaming Zipformer if needed.

## Phase 5 — Personalization & UX differentiators
- In-app **audiogram** (start from `woheller69/audiometry`) → per-band gain via NAL-NL2.
- Named sound **modes** (Boost / Clear / Quiet) instead of raw sliders; per-ear tuning; location-aware auto-profiles.
- Keep HARK's transcription history + sharing.

## Validation
- Objective: **STOI/ESTOI** (intelligibility) + **DNSMOS P.835** (no-reference quality) for NR A/B; **OboeTester** round-trip latency per output device.
- Subjective: own-voice/echo check per output (target none@2 ms, slight@4 ms).

## License ledger (shipped)
Oboe (Apache-2.0) · WebRTC APM (BSD-3) · RNNoise (BSD-3) · whisper.cpp/ggml (MIT) · GTCRN+sherpa-onnx (MIT/Apache-2.0) · DeepFilterNet (MIT/Apache-2.0) · libebur128 (BSD). **Reference-only (do not link):** openMHA (AGPL-3.0), TheOpenHearingProject (GPL-3.0), Tympan/BTNRH (own terms — reimplement the math).
