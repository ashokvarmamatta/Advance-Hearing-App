# Bug Log — Advance Hearing

Every bug hit during development + the fix + where it lives. Newest issues first. Use this to
point at a symptom and jump straight to the cause/fix.

## Audio (the important ones)

### 0. "Only noise, no clear voice; boosting hurts my ear" — the app was a brute amplifier (v1.2.1)
- **Symptom:** constant loud noise even in silence; voice buried; raising Boost/Mic/Loudness was painful, never clearer. User: "original HARK at least had no noise."
- **Cause (multiple, compounding):**
  1. Every noise-reduction stage defaulted **OFF** (`noiseSuppressionLevel=0`, `dynamicsLevel=0`), so out of the box the chain was just high-pass → **raw makeup gain** → limiter. Pure amplification of ambient noise.
  2. The "soft gate" (`applyNoiseGate`) from fix #3 was left a **no-op AND was never called** — nothing suppressed the noise floor between words.
  3. WDRC's floor gate sat at 0.002 (~−54 dBFS), so when enabled it **lifted the noise floor** ~3.5×.
  4. RNNoise dry/wet capped at 0.6 (40% dry) → weak denoise.
  5. Boost ranged to **+45 dB (×178)**, stacking with +12 dB loudness and +50 dB mic gain. +45 dB of noise into a −1 dBFS limiter = a constant full-scale **noise wall** + painful transients.
- **Fix (v1.2.1):**
  - Real **soft downward expander** in `applyNoiseGate` (fast-open/slow-close, strength scales with the NS slider) — now actually **called** after denoise+HPF. Silences the between-words floor instead of amplifying it.
  - RNNoise **wet 0.6 → 0.9** (it's a real speech denoiser; lean on it).
  - WDRC floor **0.002 → 0.02** so it never lifts the noise floor.
  - New **presence/clarity** stage (`applyPresence`): +~4 dB consonant-band (~1.4 kHz+) lift → voice sounds *clear*, not just loud.
  - **Defaults ON**: `noiseSuppressionLevel=0.75`, `dynamicsLevel=0.4` (and `resetAudioControls()` writes the same, so existing installs recover with one "Reset all" tap — DataStore keeps old stored values otherwise).
  - **Safer ceilings**: Boost max **45 → 24 dB** (still ×16/1600%, 8× a media player's 200%); extra-loudness stack **12 → 6 dB**.
- **Files:** `cpp/hark_audio_engine.{cpp,h}` (`applyNoiseGate` rewrite, `applyPresence` new, chain order, RNNoise wet, WDRC floor), `data/model/UserPreferences.kt` + `data/UserPreferencesRepository.kt` (defaults/reset), `util/Constants.kt` (boost cap), `service/AudioStreamingService.kt` + `ui/screens/HomeScreen.kt` (loudness stack 6 dB).
- **How to verify:** in a quiet room with streaming on you should hear near-silence (not hiss); speech comes through clear; boosting raises the *voice*, not a noise wall. Tap **Reset all audio** once after updating.

### 1. Mic delivered SILENCE (flat waveform, no sound) — the OS was muting it
- **Symptom:** streaming on, song playing nearby, but waveform flat and nothing heard.
- **Proof:** `adb logcat` → `AudioRecordImpl: [audioRecordData][mute] ... ch 1` (every frame muted).
- **Cause:** input used `InputPreset::VoiceCommunication` → telephony/comms path → with playback
  active the comms policy mutes the uplink mic (worse on MIUI/HyperOS).
- **Fix:** `InputPreset::VoiceRecognition` + `AudioManager.setMicrophoneMute(false)` + `MODE_NORMAL`.
  logcat then shows `[audioRecordData][fine] ... m:0`.
- **Files:** `cpp/hark_audio_engine.cpp` (input builder), `service/AudioStreamingService.kt` (startStreaming).
- **How to verify:** logcat `audioRecordData` → `[fine]`/`m:0` good, `[mute]` bad.

### 2. "First word then silence" — choppy monitor
- **Cause:** two independent Oboe streams (mic+speaker) joined by a `FifoBuffer`, no shared clock →
  clock drift starves the FIFO to empty in ms.
- **Fix:** rewrote to **`oboe::FullDuplexStream`** (output owns the callback; input read inside it;
  drain/cushion warm-up). A hand-rolled 3-callback warm-up FAILED first (needs the official 20-drain).
- **File:** `cpp/hark_audio_engine.cpp` (`HarkDuplex`, `processDuplex`).

### 3. Noise suppression MUTED speech (max = silence, mid = silence)
- **Cause:** a hard noise gate with a 0-gain target below ~−32 dBFS killed consonants + pauses.
- **Fix:** removed the gate; NS slider now drives an **RNNoise dry/wet mix** (≥40% dry always).
- **File:** `cpp/hark_audio_engine.cpp` (`applyNoiseGate` now a no-op; `processDuplex` dry/wet).

### 4. "Weird vocal sound, not the song" + too loud
- **Cause(s):** (a) RNNoise run on MUSIC → it tries to extract "voice" → artifacts; (b) output to the
  phone **speaker** while mic open → acoustic **feedback** howl at high gain.
- **Fix/guidance:** keep Noise suppression = 0 for music; use **earphones** (not speaker). NS defaults off.

### 5. Boost / loudness sounded distorted
- **Cause:** 8× upward WDRC + hard clip; plus unreliable platform LoudnessEnhancer.
- **Fix:** gentle WDRC (≤~3.5×), clean 110 Hz HPF, proper soft-knee limiter; dropped LoudnessEnhancer
  (no-op on Oboe/AAudio) — "Extra loudness" is now DSP makeup gain.
- **File:** `cpp/hark_audio_engine.cpp` (`applyWdrc`, `applySpeechEnhancement`, `applySoftKneeLimiter`).

### 6. Boost showed crazy numbers (e.g. 17000%)
- **Cause:** VLC-style % of a +45 dB gain is ~17800%.
- **Fix:** show Boost in **dB**. **File:** `ui/screens/HomeScreen.kt`.

### 7. Waveform "kept showing the same" (static/maxed)
- **Cause:** the level meter was computed AFTER the gain → saturated at high Boost.
- **Fix:** meter reads the mic level (incl. mic input gain, not Boost); perceptual sqrt×6 scaling so
  quiet/distant sources are visible. **File:** `cpp/hark_audio_engine.cpp` (`tapTranscription`), `HomeScreen.kt`.

### 8. Mic-gain slider raised only the OUTPUT, not the mic waveform
- **Cause:** level meter excluded the mic input gain.
- **Fix:** meter now includes mic input gain (green waveform grows with it); output factor drops mic
  to avoid double-count. Range set to −20…+50 dB. **Files:** `tapTranscription`, `HomeScreen.kt`.

### 9. "Whisper is running" stuck after turning transcription off
- **Cause:** the chip keyed only on model-available; Whisper ran regardless of the Show-transcription toggle.
- **Fix:** chip gated on `showTranscription` (instant); service skips Whisper init + loop when off.
- **Files:** `ui/HarkAppContent.kt`, `service/AudioStreamingService.kt`.

## Build / tooling

### 10. `gradlew` fails from the Bash tool
- **Cause:** project path has a space ("Advance Hearing App") → breaks Bash's `.bat` invocation.
- **Fix:** always build via the **PowerShell** tool: `& "...\gradlew.bat" -p "..."`.

### 11. RNNoise wouldn't compile — `'x86/x86_arch_macros.h' file not found`
- **Cause:** `vec.h` includes it unconditionally; only the core sources were vendored.
- **Fix:** also copy `enhance/rnnoise/src/x86/*.h` (MSVC-only content, empty on clang/ARM). Do NOT
  define `RNN_ENABLE_X86_RTCD`.

### 12. NDK default mismatch for the native build
- **Fix:** pin `ndkVersion = "29.0.14206865"` in `app/build.gradle.kts`; `abiFilters = ["arm64-v8a"]`.

### 13. `INSTALL_FAILED_USER_RESTRICTED` on the Redmi
- **Cause:** MIUI/HyperOS blocks ADB installs by default.
- **Fix:** enable **Developer options → Install via USB** (+ USB debugging security settings).

### 14. Wireless adb device "not found"
- **Cause:** wireless-debug serial changes (`10.0.0.105:PORT` ↔ `adb-…_adb-tls-connect._tcp`).
- **Fix:** re-run `adb devices` each time and match the live serial.

### 15. Stale unit test (`MainViewModelTest`) wouldn't compile
- **Cause:** test used the old 3-arg `MainViewModel` constructor + old gating.
- **Fix:** rewrote against the 5-arg ctor + new output-route contract; stubbed new controller flows.

## Clarifications (not bugs, but raised)
- **Per-ear balance** works — but only through **stereo earphones** (phone speaker is mono).
- **"0 lag over Bluetooth"** is impossible (A2DP 150–300 ms); only wired/USB/speaker are truly live.
- **Boost vs other apps:** this amplifies the *live mic*, not other apps' playback (unlike VLC's own slider).
