---
name: denoiser-delay
description: The vendored RNNoise path delays audio by 1439 samples (30.0 ms at 48 kHz)
---
Derived from the code (2 frames inside RNNoise + 479 samples of framing) and measured by
cross-correlation on the phone: both give 1439 (ledger C2).
**Why:** any signal mixed with the denoiser output must be delayed by the same amount, or
the sum is a comb filter.
**How to apply:** `AudioEnhancer::process` returns a delay-matched dry signal; use that,
never the raw input. A replacement denoiser needs its own number, measured the same way.
