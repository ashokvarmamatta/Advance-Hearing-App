# FINDINGS — audit of the v1.3.0 audio path, and what was changed

Written by: roles `A1-hearing-dsp-engineer` and `A2-noise-reduction-engineer`, 2026-10-10.
Inputs: the app repository at commit `97ccf3a644bdf014e9c7d72c410ea82c9a0d83d9`
(branch `feature/device-routing`, v1.3.0), read directly; the offline harness in
`app/src/main/cpp/tests/` run on the phone `2311DRK48I` (arm64).
Every claim below has a row in `VERIFICATION.md` (C-numbers in brackets).

## What the user reported
"i can t hear what other speaking clearly toomuch noice and my voice combines"

## How it was tested
The per-sample DSP was moved into a platform-free header (`app/src/main/cpp/dsp/speech_chain.h`)
so the same code that runs in the audio callback can be run over WAV files. The harness
(`tests/dsp_offline_test.cpp`) was built for arm64 with the NDK, pushed to the phone and
run there in 192-frame blocks. Inputs were synthetic: two Windows text-to-speech voices,
one scaled to -50 dBFS (a talker at conversational distance) and one to -30 dBFS (the
wearer's own voice), over pink noise at -62 dBFS plus 60 Hz hum. The v1.3.0 chain was
ported to Python line by line for the "before" column (`tests/dsp_check.py`,
`legacy_chain`). Results: `data/processed/A01-harness-results.txt`; audio:
`data/raw/A01-dsp-harness/`.

Limits of this evidence: the speech is synthetic, the noise is stationary, and no person
has listened to the result yet. The numbers show the defects were real and that the new
code removes them on this input. They do not show the app now sounds good in a room.

## Defects found

### D1. The denoiser path doubled every voice (comb filter) [C1, C2, C3, C4]
v1.3.0 mixed the live microphone signal with the denoiser output:
`float den = nsEnabled ? (dry * (1.0f - wet) + wetS * wet) : dry;`
(`hark_audio_engine.cpp:312`). The denoiser output is late. RNNoise synthesises each
output frame from the previous frame's spectrum (`frame_synthesis(st, out, st->delayed_X);`,
`denoise.c:496`), and the wrapper adds one frame minus one sample of buffering. Measured
on the phone: the denoised signal trails the input by 1439 samples (30.0 ms). Summing a
signal with a 30 ms late copy of itself is a comb filter: the measured frequency response
of that mix on clean speech has 15.3 dB of ripple between 300 and 3000 Hz. The earlier research
note `docs/learning/audio-research-session2.md` says the output is "delayed 1 frame" and
recommends the dry/wet mix in the same line, with no delay compensation.

Fix: `AudioEnhancer::process` now returns the input delayed by the same 1439 samples next
to the denoised signal, and the chain mixes those two. Measured: lag 0 samples between
them, ripple 0.7 dB.

### D2. Normal-distance speech was turned DOWN; only loud, close sound passed [C5, C6, C7]
Two stages used fixed level thresholds near -34 dBFS:
- the expander: `float thr = 0.004f + amount * 0.020f;` (`:427`) is 0.019 at the default
  slider value 0.75, and signal below it was attenuated;
- the compressor: `const float floorEnv = 0.02f;` / `if (env < floorEnv) return input;`
  (`:459`, `:461`) gave no gain at all below 0.02.
A talker at conversational distance arrives well below that on a phone microphone, so
they were attenuated and never amplified, while the wearer's own voice (close, loud) was
above both thresholds and passed at full level or was boosted. Measured on the test
scene: the far talker went from -49.4 to -60.6 dBFS (11.2 dB quieter) and the own voice
from -30.0 to -26.4 dBFS (3.6 dB louder). The gap between them grew from 19.4 dB to
34.1 dB. This matches "can't hear others" and "my voice combines" together.

Fix: (a) the gate is now driven by the denoiser's speech detector, whose output v1.3.0
discarded (`rnnoise_process_frame(mImpl->rnnoise, mImpl->inAcc, mImpl->inAcc);` with the
return value unused, `audio_enhancer.cpp:139`), so a quiet talker opens it as well as a
loud one; (b) the compressor is a real WDRC curve in dB: full gain for soft input, gain
falling smoothly as level rises, loud input turned down. Measured with defaults and 0 dB
boost: far talker -41.1 dBFS (8.3 dB louder), own voice -29.5 dBFS, gap 11.6 dB.

### D3. The compressor gain jumped at its threshold [C8] [inferred]
Just above `floorEnv` the old gain was `target / env` limited by
`float maxG = 1.0f + amount * 4.0f;` (`:465`); just below it the gain was 1. At the
default depth 0.6 that is a step from 1.0 to 2.44 as the envelope crosses 0.02, about
7.7 dB, every time speech fades through that level. [inferred: arithmetic on the quoted
lines, not measured in isolation.] The new curve is continuous.

### D4. The limiter let onsets through to the hard clip [C9] [inferred]
`if (mEnvelope <= threshold - kneeWidth / 2.0f) return input;` (`:406`) decides from a
smoothed envelope, so a sudden onset passes unlimited until the envelope catches up and is
then cut by `std::clamp`. [inferred from reading; not measured on v1.3.0.] The new limiter
has instant attack; measured output peak at +24 dB boost is -1.01 dBFS, never clipped.

### D5. Fresh installs started with noise suppression and compression OFF [C10]
`noiseSuppressionLevel = preferences[PreferenceKeys.NOISE_SUPPRESSION_LEVEL] ?: 0f,` and
the same for dynamics (`UserPreferencesRepository.kt:74-75`), although the data class
defaults are 0.75 and 0.6 and `docs/learning/BUGS.md` says "Defaults ON". With both at 0
the app is a plain amplifier. Fixed to 0.75 / 0.6.

### D6. A wired or USB headset's own microphone was used by default [C11] [inferred]
`useBuiltInMicOnly` defaulted to false (`UserPreferencesRepository.kt:79`), so with a
headset plugged in the system may route capture to the headset microphone, which hangs at
the wearer's mouth. [inferred: Android routing behaviour is recalled, not tested this
session.] Default changed to the phone's built-in microphone; the device picker still
allows any microphone.

### D7. Captions were fed clipped audio at high boost [C12] [inferred]
`float transcriptionGain = currentGain * inGain * 10.0f;` (`:236`) multiplied the Whisper
feed by the listener's Boost with no clamp, and the 48 -> 16 kHz step dropped samples with
no low-pass filter. Fixed: gain no longer follows Boost, the feed is clamped, and a
4th-order 7 kHz low-pass runs before decimation. [inferred: effect on caption accuracy
not measured.]

### D8. The engine could run the 48 kHz denoiser at another sample rate [C13] [inferred]
`start()` used the device's reported rate and only logged a warning when it was not
48000. The engine now always opens 48 kHz streams and lets Oboe resample.

## What was NOT fixed, and why
- **Delay on the wearer's own voice.** With noise suppression on, the signal path is
  30.0 ms long before the audio hardware adds its own delay [C2]. That is inherent in
  this RNNoise build. Setting noise suppression to 0 removes those 30 ms. A lower-latency
  denoiser is research question RQ2.
- **Bluetooth earphones** add their own delay on top; no DSP removes it (RQ3).
- **Single-band compression.** Real hearing aids compress per frequency band (RQ4).
- **No echo / feedback cancellation** (RQ5). Use earphones, not the phone speaker.
- **Second microphone.** The app uses one microphone; telling near from far properly
  needs two (RQ1, RQ6).

## Default changes a user will notice
Boost default 0 -> +12 dB; noise suppression and compression on for fresh installs; phone
microphone used even when a headset is connected. An existing install keeps its stored
slider values; "Reset all controls" on the Home screen applies the new defaults for the
sliders it covers.
