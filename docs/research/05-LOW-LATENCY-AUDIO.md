# Lowest-Latency Mic→Output Audio on Android (Oboe / AAudio / NDK)

A "live monitoring" engine: capture mic, play to whatever output is connected, with the least lag physically achievable per output type.

## 1. Architecture: Oboe + AAudio + MMAP
Use **Google Oboe** (https://github.com/google/oboe). It calls **AAudio** on API 27+ and falls back to **OpenSL ES** on older — one C++ path.
Lowest-latency path = **AAudio → MMAP (`SharingMode::Exclusive`) → device fast mixer/DSP** (your app writes directly into the DSP-read buffer, bypassing the normal mixer). If the exclusive endpoint is busy it silently falls back to SHARED, and exclusive streams disconnect more often → handle that (§7).

Google OboeTester round-trip numbers (https://developer.android.com/games/sdk/oboe/low-latency-audio):

| Configuration | Round-trip |
|---|---|
| **All recommendations followed** | **20 ms** |
| SHARED instead of EXCLUSIVE | 26 ms |
| Performance mode NOT low-latency | 205 ms |
| 44100 Hz forced (AAudio resampler) | 160 ms |
| 44100 Hz via Oboe SRC | 23 ms |
| No output callback but MMAP | 21 ms |
| No output callback, no MMAP (blocking write) | 62 ms |
| Buffer size = maximum | 53 ms |

Takeaways: **always use a callback**, and **never let the system resampler run**.

## 2. Hitting the fast mixer
The fast mixer runs ~2–3 ms period; any resampling/reformatting kicks you to the slow mixer with a bigger buffer. **Match the device native rate & burst** (from Kotlin) and pass to native:
```kotlin
val am = getSystemService(AUDIO_SERVICE) as AudioManager
val sampleRate = am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)        // usually "48000"
val framesPerBurst = am.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)
// Use the same rate & burst for INPUT too.
```
- Buffer = a **multiple of** `PROPERTY_OUTPUT_FRAMES_PER_BUFFER`.
- Probe `PackageManager.hasSystemFeature(FEATURE_AUDIO_LOW_LATENCY)` and `FEATURE_AUDIO_PRO` (the latter ⇒ ≤20 ms round-trip).
- In Oboe: leave rate **unspecified** (AAudio picks native), read it back after open.

## 3. Recommended Oboe config
```cpp
// OUTPUT stream (drives the callback)
out.setDirection(Direction::Output)
   ->setPerformanceMode(PerformanceMode::LowLatency)   // mandatory
   ->setSharingMode(SharingMode::Exclusive)            // requests MMAP/DSP
   ->setFormat(AudioFormat::Float)
   ->setChannelCount(ChannelCount::Stereo)             // or Mono
   ->setUsage(Usage::Game)                             // lowest-latency hint*
   ->setContentType(ContentType::Music)
   ->setSampleRateConversionQuality(SampleRateConversionQuality::Medium)
   ->setDataCallback(cb)->setErrorCallback(errCb);     // do NOT hard-set rate
// INPUT stream — non-blocking, read inside the output callback
in.setDirection(Direction::Input)
  ->setPerformanceMode(PerformanceMode::LowLatency)
  ->setSharingMode(SharingMode::Exclusive)
  ->setFormat(/*same*/)->setChannelCount(/*same*/)->setSampleRate(/*output's actual rate*/);
```
*For pure low-latency monitoring `Usage::Game` routes lowest. For BT-SCO eligibility / voice routing use `Usage::VoiceCommunication` + `InputPreset::VoiceCommunication` — but that enables AEC/AGC/NS that add latency; for raw monitoring prefer `InputPreset::Unprocessed` or `VoicePerformance`.

After open, verify & double-buffer:
```cpp
int32_t burst = stream->getFramesPerBurst();
stream->setBufferSizeInFrames(burst * 2);          // double buffering
stream->usesAAudioMMAP();  stream->getSharingMode();  stream->getPerformanceMode();
```
Adaptive buffer tuning vs underruns (real-time safe):
```cpp
int32_t xruns = stream->getXRunCount();
if (xruns > previousXRuns) { previousXRuns = xruns;
  bufferSize = std::min(bufferSize + burst, stream->getBufferCapacityInFrames());
  stream->setBufferSizeInFrames(bufferSize); }
```

## 4. Full-duplex (mic→speaker) the right way
1. **OUTPUT owns the callback** (only output gets the low-latency callback path).
2. **INPUT is non-blocking** — `read(timeoutNanos=0)` from *inside* the output callback.
3. Use Oboe's **`FullDuplexStream`** helper (handles the 3-phase drain/skip/steady-state sync). See the **LiveEffect** sample (mic→effect→speaker — exactly our use case): https://github.com/google/oboe/tree/main/samples/LiveEffect
4. Open input rate/format/channels **identical** to output's actual values.

**NEVER in the audio callback:** allocate/free memory, file/network I/O, lock a mutex, sleep, call read/write/stop/close on the invoking stream, or heavy one-time CPU. Use **lock-free SPSC ring buffers**. Oboe runs the callback on a high-priority thread — don't block it. Known pitfall: full-duplex latency creeps up if you read the wrong frame count → read/write exactly `getFramesPerBurst()` and let FullDuplexStream manage coupling (issue #165).

## 5. Output routing reality — added latency per path (the "0 lag" truth)
The engine work above gets app+device round-trip ~20 ms; the **transport** then adds fixed delay you cannot remove:
- **Built-in speaker / wired 3.5 mm:** lowest, no transport delay — the ~10–20 ms class.
- **USB-C DAC:** small fixed delay (USB framing + DAC), usually still live-usable.
- **BT Classic A2DP** (SBC/AAC/aptX/LDAC): **150–300 ms — fundamentally unsuitable for live.** Buffers+compresses for quality. (Oboe TechNote_BluetoothAudio)
- **BT SCO / HFP** (voice profile): ~20–30 ms over-air (Android total 30–100 ms), but **mono 8/16 kHz** only — the only viable Classic-BT route for a hearing app.
- **BT LE Audio (LC3), Android 13+ (API 33):** isochronous channels + faster LC3 → ~20–30 ms. **Needs both phone & earbuds to support it** (patchy as of 2025–26).

> **"0 lag over Bluetooth" is impossible.** Best wireless (SCO / LE Audio) adds ~20–30 ms on top of engine latency; A2DP adds 150–300 ms. True live monitoring = **wired / USB / built-in speaker only.** Detect A2DP output and warn/reroute.

## 6. Realistic latency table (round-trip mic→output)
| Output path | Typical RT | Live-usable? | Notes |
|---|---|---|---|
| Built-in speaker | ~15–30 ms | Yes | hits the native fast path |
| Wired 3.5 mm | ~15–30 ms | Yes | what loopback tests measure |
| USB-C DAC | ~20–40 ms | Usually | + small USB+DAC delay |
| BT SCO / HFP | ~50–130 ms | Marginal | mono 8/16 kHz, voice-grade |
| BT LE Audio (LC3), A13+ | ~35–60 ms | Marginal–OK | needs phone+earbud support |
| BT A2DP | ~170–330 ms | **No** | music profile, unavoidable buffering |

Device floors (wired loopback): Pixel XL ~13.5 ms, Pixel/Pixel 2 ~18 ms, Note 9 ~19.3 ms, S9 ~21 ms. Pro-audio bar = ≤10 ms one-way / ~20 ms RT (Pixel 3a was first to the 10 ms class). Oboe device list is **DRAFT** — measure on your own hardware with **OboeTester**.

## 7. Output device changes at runtime
On plug/unplug/BT-connect AAudio **disconnects** the stream → Oboe calls `onErrorBeforeClose()`, stops+closes, then `onErrorAfterClose()` — **reopen there** (re-query native rate/burst; the new device may differ):
```cpp
void onErrorAfterClose(AudioStream* s, Result e) override {
  if (e == Result::ErrorDisconnected) restartDuplexEngine();  // Oboe already on its own thread
}
```
Guard open/close with your own state lock (the close thread can race a user device pick — issues #917/#764).
**Kotlin routing:** register `AudioDeviceCallback` on AudioManager; pin output via `AudioRouting.setPreferredDevice()` (null = default) or Oboe `setDeviceId()`. **BT voice on API 33+:** use `AudioManager.setCommunicationDevice()` / `clearCommunicationDevice()` (`startBluetoothSco()` is deprecated, no LE Audio); listen via `OnCommunicationDeviceChangedListener`.

## 8. Engine recommendations summary
1. Oboe, output-driven `FullDuplexStream`, AAudio, `LowLatency` + `Exclusive` on both streams.
2. Don't hard-set rate — adopt `PROPERTY_OUTPUT_SAMPLE_RATE`; buffer = `getFramesPerBurst()*2`; if resampling, Oboe SRC (never system resampler — 160 ms penalty).
3. Verify `usesAAudioMMAP()/getSharingMode()/getPerformanceMode()` after open; show diagnostics.
4. Adaptive buffer growth via `getXRunCount()`; zero alloc/lock/IO in callback; lock-free ring buffer.
5. Detect active output; on **A2DP warn/disable live mode** or route to SCO/LE Audio; wired/USB/speaker = full live.
6. Implement `onErrorAfterClose()` rebuild on device change.
7. UX: true near-zero lag only on wired/USB/built-in; communicate the BT floor.

### Key docs
- Low-latency checklist https://developer.android.com/games/sdk/oboe/low-latency-audio
- Full Guide https://github.com/google/oboe/blob/main/docs/FullGuide.md
- FullDuplex IO https://github.com/google/oboe/wiki/Using-FullDuplexStream-for-Synchronized-IO
- Disconnect note https://github.com/google/oboe/wiki/TechNote_Disconnect
- Bluetooth note https://github.com/google/oboe/wiki/TechNote_BluetoothAudio
- LiveEffect sample https://github.com/google/oboe/tree/main/samples/LiveEffect
- AAudio NDK guide https://developer.android.com/ndk/guides/audio/aaudio/aaudio
- AOSP app low-latency https://source.android.com/docs/core/audio/latency/app
- AOSP fast-mixer design https://source.android.com/docs/core/audio/latency/design
- BLE Audio / setCommunicationDevice https://developer.android.com/develop/connectivity/bluetooth/ble-audio/audio-manager
- Superpowered 10 ms explainer https://superpowered.com/androidaudiopathlatency
