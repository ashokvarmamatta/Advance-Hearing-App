# SOURCES — registry (role 03 owns this file)

Status values: `lead` (named, nothing checked) · `verified` (opened, fields filled from the
source) · `acquired` (in `data/raw/<id>/` with MANIFEST) · `blocked` (with the error).
Seeded by M1 on 2026-10-10. **Every S-row below marked `lead` was written from memory: the
URL has not been opened this session and no version, date, licence or size is claimed.**
Role 02 confirms or replaces them; role 03 fills the fields.

## Acquired / measured (ours)
### A01 — Offline DSP harness run, default settings   [T1] [acquired]
- Where: `data/raw/A01-dsp-harness/` (MANIFEST.md there), results `data/processed/A01-harness-results.txt`
- Category: own measurement · Format: WAV + text
- Coverage: current chain vs v1.3.0 chain on one synthetic scene; RQ1, RQ2, RQ4
- Verified: 2026-10-10 · Spot-check: delay derived from code equals measured delay (ledger C2)

### S01 — Prior research notes inside the app repository   [T3] [verified]
- Where: `../docs/research/` (7 files), `../docs/learning/` (3 files), `../docs/ROADMAP.md`
- Category: in-repo prose · Format: markdown
- Coverage: an earlier AI-run sweep of similar apps, papers, noise reduction, boosting DSP,
  low-latency audio, on-device ML
- Verified: 2026-10-10 · Spot-check: `audio-research-session2.md` recommends the dry/wet
  mix that ledger C1-C3 show to be a defect, so treat its DSP parameter advice as T3 prose
- Notes: every link in those files is itself an unverified lead for role 02

### S02 — The app's own code   [T1] [verified]
- Where: `../app/` at commit `97ccf3a644bdf014e9c7d72c410ea82c9a0d83d9` and the working tree
- Coverage: the subject of the audit

## Leads (unverified, from memory)
| ID | Name | URL (unopened) | Category | Serves | Why it is a lead |
|---|---|---|---|---|---|
| S10 | RNNoise | https://github.com/xiph/rnnoise | denoiser code | RQ2 | upstream of the vendored denoiser |
| S11 | DeepFilterNet | https://github.com/Rikorose/DeepFilterNet | denoiser code | RQ2 | named in `../docs/ROADMAP.md` |
| S12 | GTCRN | https://github.com/Xiaobin-Rong/gtcrn | denoiser code | RQ2 | named in `../docs/ROADMAP.md` |
| S13 | sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx | runtime + models | RQ2 | named in `../docs/ROADMAP.md` |
| S14 | DTLN | https://github.com/breizhn/DTLN | denoiser code | RQ2 | real-time dual-signal LSTM denoiser |
| S15 | SpeexDSP | https://github.com/xiph/speexdsp | classic DSP (denoise, AEC) | RQ2, RQ5 | low-delay non-neural baseline |
| S16 | WebRTC audio processing | https://webrtc.googlesource.com/src | AEC3 / NS / AGC2 | RQ2, RQ5 | named in `../docs/ROADMAP.md` |
| S17 | noise-suppression-for-voice | https://github.com/werman/noise-suppression-for-voice | RNNoise integration | RQ2 | linked from `../docs/learning/audio-research-session2.md` |
| S20 | openMHA | https://github.com/HoerTech-gGmbH/openMHA | hearing-aid platform | RQ1, RQ4, RQ5 | named in `../docs/ROADMAP.md` as reference-only |
| S21 | Tympan Library | https://github.com/Tympan/Tympan_Library | hearing-aid platform | RQ4, RQ5 | named in `../docs/ROADMAP.md` |
| S22 | Open Speech Platform | https://github.com/nihospr01/OpenSpeechPlatform | hearing-aid platform | RQ4, RQ5 | open hearing-aid research software |
| S23 | Clarity Challenge | https://github.com/claritychallenge/clarity | hearing-aid enhancement + metrics | RQ1, RQ7 | hearing-loss-aware evaluation code |
| S30 | Oboe | https://github.com/google/oboe | Android audio | RQ3, RQ6 | the app's audio library |
| S31 | Android CDD, audio section | https://source.android.com/docs/compatibility/cdd | platform contract | RQ6 | needed to verify ledger C13 |
| S32 | Android audio input sharing / capture docs | https://developer.android.com/media/platform/sharing-audio-input | platform doc | RQ6 | linked from `../docs/learning/audio-research-session2.md` |
| S40 | Microsoft DNS Challenge | https://github.com/microsoft/DNS-Challenge | corpus + DNSMOS | RQ7 | noise recordings and a no-reference metric |
| S50 | Google Sound Amplifier | Play Store listing, URL not recalled | shipped app | RQ8 | the platform vendor's own hearing app |

Row count is produced by `grep -c '^| S' sources/SOURCES.md`, never typed.

## Coverage matrix (which RQ has at least one lead)
RQ1: S20, S23 · RQ2: S10-S17 · RQ3: S30 · RQ4: S20-S22 · RQ5: S15, S16, S20-S22 ·
RQ6: S30-S32 · RQ7: S23, S40 · RQ8: S50.
Thin: RQ1 (own voice) and RQ3 (latency tolerance) have no paper lead yet; scouts SC-4 and
SC-5 exist for exactly that.

## Acquisition order (proposed, after the user signs off the registry)
1. S31 (settles C13) 2. S10 (confirm the delay of the upstream denoiser against C2)
3. the top denoiser candidates from SC-1 4. S20-S22 for WDRC and feedback cancellation.
