# Advance Hearing App — Research Overview & Vision

> Knowledge base compiled 2026-06-02 from a deep multi-agent web research sweep.
> Purpose: a permanent reference ("history to improve in future") for building an
> Android hearing-assistance app that improves on **HARK** (the parent project).

## What we're building (vs. HARK)

HARK turns a phone into a live mic streaming amplified audio to **ASHA Bluetooth hearing aids**, with on-device Whisper transcription. The **Advance Hearing App** keeps the same core idea but changes the goals:

| Goal | HARK (today) | Advance Hearing App (target) |
|------|--------------|------------------------------|
| Output device | ASHA / Bluetooth hearing aid preferred; gates on it | **Any output** — built-in speaker, wired headset, USB-C DAC, or Bluetooth — no ASHA/BT requirement |
| Noise reduction | High-pass "speech enhancement" + soft-knee limiter (simple DSP) | **Strong multi-stage NR**: WebRTC APM (AEC/AGC/NS) + neural denoiser (RNNoise → GTCRN/DeepFilterNet) |
| Voice stability | Dual-path gain + limiter | **Multiband WDRC + AGC/LUFS leveling + speech-clarity stage** for stable, clear voice |
| Latency | Oboe FIFO passthrough | **Lowest-possible** via Oboe AAudio MMAP Exclusive + output-aware routing; honest about BT limits |
| Transcription | whisper.cpp (accumulate-and-redecode) | whisper.cpp **VAD-gated sliding window** (fixes the ~5× slow streaming bug) |

## The hard truths from research (read these first)

1. **"0 lag over Bluetooth is physically impossible."** Oboe + AAudio MMAP gets the *device* round-trip to ~15–25 ms on a modern phone, but the **output transport** then adds delay you cannot engineer away:
   - Wired / USB / built-in speaker: live-usable (~15–40 ms total).
   - Bluetooth A2DP (music profile): **150–300 ms — not usable for live**.
   - Best wireless case (BT SCO voice, or Android 13+ LE Audio/LC3): ~20–30 ms transport floor on top.
   - **→ The app must detect the active output, run true "live mode" only on wired/USB/speaker, and warn/reroute on A2DP Bluetooth.** This is the single most important design constraint.

2. **Latency budget for hearing is brutal.** Research (Stone & Moore; Hoffmann 2022) shows >10 ms processing delay causes audible comb-filtering / own-voice echo when processed sound mixes with sound leaking around the device. Aim for **<5–8 ms processing**, prefer **occluding (closed) earphones**, and use **causal / low-look-ahead** models (RNNoise, causal Conv-TasNet, GTCRN) over look-ahead-heavy ones.

3. **Noise is the unsolved problem for phone hearing aids.** PSAP literature shows phone+earbuds match real hearing aids *in quiet* but fall behind *in noise*. Noise robustness + UX are our differentiators.

4. **Don't re-decode a growing Whisper buffer.** The documented streaming bug makes each chunk take ~5× real-time and latency balloons (3s→10s→30s→crash). Use a fixed sliding window + VAD gating.

## Recommended end-to-end signal chain

```
mic (48 kHz, Oboe AAudio MMAP Exclusive, native-rate, callback-driven)
  → ring buffer (lock-free, off the audio I/O thread)
  → WebRTC APM:  HPF (80–120 Hz) + AEC3 + AGC2 + VAD          [classical, always-on]
  → Neural denoiser:  RNNoise (default) | GTCRN/DeepFilterNet (clarity mode)
  → Multiband WDRC  (per-band level-dependent gain; openMHA/Tympan params)
  → Frequency-shaping EQ  (presence boost 1–4 kHz; optional NAL-NL2 fit)
  → Speech-clarity stage  (transient/consonant emphasis + de-esser)
  → slow AGC / LUFS normalization  (~−16 LUFS target)
  → soft-knee look-ahead limiter  (ceiling = min(SPL safety, −1 dBFS))
  → output (speaker / wired / USB / BT, with per-path latency awareness)

parallel transcription tap:
  cleaned 16 kHz → VAD gate → whisper.cpp sliding window (tiny/base q5_1) → captions
```

## Adopt-first technology stack (all permissive licenses)

- **Audio engine:** Google **Oboe** (Apache-2.0) — start from the `LiveEffect` / `FullDuplexStream` sample.
- **Classical front-end:** **WebRTC APM** (BSD-3) — NS + **AEC + AGC** (AEC/AGC matter more than its NS for a hearing app, because the phone's own speaker leaks into the mic).
- **Neural denoiser v1:** **RNNoise** (BSD-3, pure C, ~0 look-ahead, trivial NDK).
- **Neural denoiser v2 ("max clarity"):** **GTCRN** via **sherpa-onnx** (Apache-2.0, ~48K params) or **DeepFilterNet** (MIT/Apache, full-band 48 kHz).
- **Amplification DSP:** port **Tympan/BTNRH** WDRC C code; use **openMHA** (AGPL — reference/spec only, don't link into closed code) + **libebur128** (BSD) for LUFS.
- **Transcription:** keep **whisper.cpp** (MIT), re-architected to VAD-gated sliding window.

> **License caution:** openMHA (AGPL-3.0) and TheOpenHearingProject (GPL-3.0) are copyleft — use as algorithm references / reimplement the math, do **not** link into a closed-source app. Oboe, WebRTC, RNNoise, whisper.cpp, GTCRN/sherpa-onnx, DeepFilterNet, libebur128 are Apache/BSD/MIT and safe.

## Index of this knowledge base
- `01-SIMILAR-APPS-AND-REPOS.md` — competitive apps + open-source repos to borrow from
- `02-ACADEMIC-PAPERS.md` — annotated bibliography (PSAP, speech enhancement, WDRC, intelligibility, latency)
- `03-NOISE-REDUCTION.md` — NR/NS algorithms & libraries, integration ranking
- `04-AUDIO-BOOSTING-DSP.md` — WDRC, AGC/LUFS, EQ, clarity, limiting + signal-chain order
- `05-LOW-LATENCY-AUDIO.md` — Oboe/AAudio config, output routing, realistic latency table
- `06-ON-DEVICE-ML.md` — on-device denoise + streaming Whisper/ASR runtimes
- `../ROADMAP.md` — phased build plan derived from all of the above
