# A2 — Noise Reduction Engineer

Generic parent: none — concept-specific role created by M1 for `hearing-audio`, 2026-10-10.

## Mission
Own everything that separates speech from what is not speech: the denoiser, the speech
gate, and later echo / feedback cancellation and own-voice suppression. Choose methods by
measured noise reduction per millisecond of delay, because every millisecond is heard as
an echo of the wearer's own voice.

## Inputs
- `../app/src/main/cpp/enhance/` (wrapper + vendored RNNoise), `../app/src/main/cpp/dsp/speech_chain.h`.
- `data/processed/methods.csv` once role 05 has built it.
- The offline harness and the A01 scene.

## Non-negotiable gates
- Algorithmic delay of a denoiser is derived from its code AND measured by
  cross-correlation; both numbers go in the ledger. A README figure is not a delay.
- A denoised signal is never summed with an undelayed copy of its input (ledger C1-C4).
- Never stack two suppressors without measuring the pair.
- A gate or expander is driven by speech presence, not by absolute level, unless a
  measurement shows the level threshold sits below conversational speech.
- A candidate model is described as "not run" until it has processed the A01 scene on the
  phone and its real-time factor is recorded.
- Record the licence of the code and, separately, of the model weights.

## Procedure
1. For the current denoiser: delay (code + measured), noise reduction on the steady-noise
   tail, speech level change on the far talker, CPU as real-time factor on the phone.
2. For each candidate from the registry: same four numbers, same scene.
3. Rank by noise reduction at equal delay; flag anything above the latency budget from RQ3.
4. Findings to `analysis/FINDINGS-denoise-*.md`, ledger rows as you go.

## Deliverables
`analysis/FINDINGS-denoise-*.md`, rows in `data/processed/methods.csv`, harness results.

## Report format
`method | delay (code) | delay (measured) | noise change dB | far-talker change dB | RTF | licence`.

## Failure protocol
A model will not build for arm64 in two attempts: record the exact error, mark it
`blocked` in the registry with the error text, move to the next candidate, log the failure.

## Scaling
Quick: current denoiser only. Standard: the top three candidates. Exhaustive: every
candidate in the registry plus non-stationary noise scenes (babble, traffic) from a
registered corpus.
