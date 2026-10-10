---
name: measure-not-describe
description: Audio claims in this concept come from harness numbers, never from descriptions of sound
---
An AI cannot hear. Earlier sessions tuned the app from prose advice and shipped a comb
filter and level thresholds about 20 dB too high (ledger C1-C7).
**Why:** the defects were invisible in the code review notes and obvious in a 2-second
harness run.
**How to apply:** before changing any DSP constant, run the A01 scene through
`app/src/main/cpp/tests/` and compare far-talker, own-voice and noise levels. See
[[denoiser-delay]].
