# Advance Hearing — Engineering Handoff & Learnings

> Living handoff doc so any AI/dev can continue without re-deriving anything. Pairs with
> `docs/research/` (the initial 6-topic sweep) and `docs/ROADMAP.md`. This file captures the
> **debugging session** that fixed the audio + everything learned along the way.

## 1. What the app is / current state
Android phone hearing-assistant (successor to HARK). Captures the mic, cleans + boosts the
voice, plays to **any** output (speaker/wired/USB/BT). On-device Whisper captions. Stack:
Kotlin + Jetpack Compose + Hilt + Room + DataStore; native C++ **Oboe** audio + **RNNoise**
+ **whisper.cpp**. `applicationId com.thivyanstudios.advancehearing`, **arm64-v8a only**,
namespace/JNI package still `com.thivyanstudios.hark`. Repo:
github.com/ashokvarmamatta/Advance-Hearing-App (private). Released v1.0.0, v1.1.0.

## 2. Build / install (verified working)
- **JBR (JAVA_HOME):** newest `C:\Users\DELL\AppData\Local\Programs\Android Studio N\jbr`
  (currently `Android Studio 4`, JDK 21). Re-resolve per the global feedback memory.
- **SDK:** `C:\Users\DELL\AppData\Local\Android\Sdk` (android-36, NDK 29.0.14206865 pinned,
  CMake 3.22.1). Gradle wrapper 9.4.1.
- **GOTCHA:** run gradlew via the **PowerShell** tool (`& "...\gradlew.bat" -p "..."`), NOT
  Bash — the project path has a space ("Advance Hearing App") that breaks Bash's `.bat` call.
- Build: `:app:assembleDebug` (~2 min incremental; ~12 min first; the 75 MB RNNoise model
  compiles at -O0). Install: `adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk`.
- **Wireless adb serial keeps changing** (`10.0.0.105:PORT` or `adb-…_adb-tls-connect._tcp`).
  Always re-run `adb devices` and match `device` rows ending in `:PORT` or `_adb-tls-connect`.

## 3. THE BIG BUG and how it was found (most important learning)
Symptom: streaming "worked" but the listener heard **only the first syllable then silence**;
later **total silence / flat waveform** even with a song playing nearby.

Two independent root causes, both confirmed:

**(a) The OS was MUTING the mic.** Found via `adb logcat`:
```
AudioRecordImpl: [audioRecordData][mute] ... ch 1   ← mic delivered all-zeros
AudioTrackImpl:  [audioTrackData][zero] ... ch 2    ← so output silent
```
Cause: input stream used `oboe::InputPreset::VoiceCommunication`, which routes through the
**telephony/comms path**; with our playback active the comms policy **muted the uplink mic**
(aggravated on MIUI/HyperOS). **FIX:** use `InputPreset::VoiceRecognition` (plain ambient
capture, widely supported) + `AudioManager.setMicrophoneMute(false)` + `mode = MODE_NORMAL`
on stream start. After the fix logcat shows `[audioRecordData][fine] ... m:0` (capturing).
**Lesson:** for a hearing app that must pick up ambient/room sound, NEVER use
VoiceCommunication. Prefer VoiceRecognition (or Unprocessed if the device supports it —
`PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED`; Unprocessed can be silent on some AAudio devices).
**Always diagnose mic issues with logcat `audioRecordData` first** — `[mute]` vs `[fine]`, and
`m:` (muted-frame counter) vs `f:` (total). Fastest possible diagnosis.

**(b) The monitor glitched (first-word-then-silence) — clock drift.** The original engine used
**two independent Oboe streams (mic + speaker) joined by a `FifoBuffer`** with no shared clock.
Two MMAP threads on two hardware clocks drift; the FIFO starves to empty within ms → silence.
**FIX:** rewrote to Oboe's official **`oboe::FullDuplexStream`** (bundled in oboe 1.10.0 prefab):
output owns the only data callback; input is opened callback-less and read non-blocking inside
it; the base class handles drain (20 cb) + cushion + discard (30 cb) to reach equilibrium.
A hand-rolled 3-callback warm-up was tried first and FAILED (returned silence) — the official
drain/cushion counts are essential. `HarkDuplex : public oboe::FullDuplexStream` in
`hark_audio_engine.cpp`; `HarkAudioEngine::processDuplex(in,nIn,out,nOut)` is the per-block hook.

## 4. DSP — what was wrong and the speech-safe fixes (research-backed)
The DSP was *destroying* speech. Research (agents, this session) conclusions, all applied:
- **Hard noise gate muted speech → REMOVED.** A gate with a 0-gain target below `nsAmount*0.025`
  (~−32 dBFS) slammed shut on every consonant/pause. Hearing aids never hard-gate. The NS
  slider now drives an **RNNoise dry/wet mix** (`wet = 0.6*nsAmount`, so ≥40% dry always) —
  it can never mute speech. `applyNoiseGate()` is now a no-op stub.
- **RNNoise:** run RNNoise-only (NOT `NrMode::Both` — never stack two suppressors), 48 kHz,
  contiguous 480-sample frames (cross-block ring in `audio_enhancer.cpp`), mix dry/wet. Feeding
  it discontinuous/glitchy audio makes its VAD collapse to silence.
- **WDRC:** the 8× upward compressor pumped/distorted. Now gentle (≤~3.5×, target 0.15,
  slow release). Real hearing-aid params: ratio ≤3:1, thr ~−40 dBFS, attack 5–10 ms,
  release 50–150 ms, makeup capped ~+12 dB.
- **High-pass:** replaced the voice-thinning differentiator with a clean ~110 Hz 1st-order HPF
  (a≈0.9857), always on (not slider-blended).
- **Limiter:** always-on soft-knee at ~−1 dBFS, applied as a gain-reduction on the L/R peak
  (fixed a divide-by-near-zero); final `clamp(±1)` is a never-hit safety only.
- **LoudnessEnhancer (Android audiofx) is unreliable on Oboe/AAudio** (often a no-op, forces
  off the fast path) → REMOVED. "Extra loudness" now adds DSP makeup gain (`micGain + extra*12 dB`).
- **Per-ear balance** (different gain on stereo L/R from a mono mic) IS valid — but only on
  **stereo earphones** (phone speaker is mono). Attenuate one side; never boost above unity.
- **Boost shown in dB** (VLC-style % hit absurd 17000% numbers — reverted).

**Default speech-safe chain (in `processDuplex`):**
`mic → (RNNoise dry/wet) → 110 Hz HPF → proximity focus → gentle WDRC → makeup/boost gain →
per-ear split → soft-knee limiter → clamp → stereo out`.

## 5. Mic focus (near/far) — single-mic approach
Android `MicrophoneDirection`/`setPreferredMicrophoneFieldDimension` is Java-only, needs
multi-mic, and returns a no-op on almost all devices — and is unavailable on Oboe. So we ship a
**single-mic DRR-proxy**: estimate "nearness" from loudness + fast/slow-envelope ratio
(direct-to-reverberant proxy), tilt gain ±9 dB toward the slider end. Slider: 0=near (own voice),
0.5=neutral, 1=far (TV). Phase-2 upgrade = 2-mic Power-Level-Difference, which requires switching
capture to Java `AudioRecord` + UNPROCESSED (device-fragmented). See
`docs/learning/audio-research-session2.md`.

## 6. Diagnostic recording (WAV) + export
Real-time-safe `WavRecorder` (`cpp/wav_recorder.h`): audio thread only `push()`es into a
lock-free ring; a worker thread drains to 16-bit PCM mono WAV. Records **raw mic** (`mic_input.wav`)
and **processed output** (`processed_output.wav`) into `filesDir/debug/`. Home screen has
**⏺ Record / ⏹ Stop** + **📤 Export** (shares both WAVs via FileProvider `ACTION_SEND_MULTIPLE`).
Compare the two WAVs in Audacity to isolate capture vs DSP problems.

## 7. Home UI controls (all live, in a collapsible "🎛 Audio controls" card)
Device volume (system media vol), Boost (dB makeup), 🎤 Microphone (input gain dB),
Ear balance, 🛡 Noise suppression (RNNoise mix), 📈 Dynamic compression (WDRC),
🔥 Extra loudness (makeup), 🎯 Mic focus (near/far), ↺ Reset all controls. Plus a live
**waveform** (RMS bar meter) under the mic. Screen is scrollable; tabs Transcribe/History hide
if no model or if "Show transcription" is off. Settings has "Keep running in background"
(service is START_STICKY + onTaskRemoved-aware).

## 8. Key native files
`cpp/hark_audio_engine.{h,cpp}` (FullDuplex engine + DSP), `cpp/enhance/audio_enhancer.{h,cpp}`
(+ vendored `enhance/rnnoise/`), `cpp/wav_recorder.h`, `cpp/jni_bridge.cpp`, `cpp/whisper_bridge.cpp`,
`cpp/whisper/` (vendored). Kotlin: `audio/AudioEngine.kt` (JNI wrapper + LoudnessEnhancer/recording),
`service/AudioStreamingService.kt`, `ui/screens/HomeScreen.kt`, `ui/viewmodel/MainViewModel.kt`.

## 9. Still pending / next
- Verify on-device that audio is now clear (mic fix just landed); tune RNNoise/WDRC by ear.
- Phase-2 2-mic beamforming for real near/far (needs AudioRecord+UNPROCESSED).
- WebRTC APM (AEC) — useful if speaker→mic feedback occurs; scaffold noted in research.
- Signed Play-Store release (current APKs are debug, arm64-only).
- Consider Git LFS for the 75 MB `rnnoise_data.c`.
