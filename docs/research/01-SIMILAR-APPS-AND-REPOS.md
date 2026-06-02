# Similar Hearing Apps & Open-Source Repos

Competitive apps similar to HARK (phone-as-live-mic → amplified, noise-reduced audio → headphones/hearing aids, + on-device transcription) and the building-block repos worth borrowing.

---

## Part 1 — Commercial / Closed Apps

### Live-listen / sound-amplifier (closest direct competitors)
1. **Google Sound Amplifier** (Android) — https://play.google.com/store/apps/details?id=com.google.android.accessibility.soundamplifier — amplifies/filters ambient sound to headphones; Conversation Mode isolates a speaker (Pixel 3+), per-ear tuning, noise reduction, visualizer. *Borrow:* the exact mental model HARK uses; per-ear tuning UI; Conversation Mode = the directional-focus feature to beat.
2. **Apple Live Listen** (iOS, built-in) — https://support.apple.com/en-us/102479 — phone→AirPods/MFi hearing aids, ~40 ft, now with **live captions of the session**. *Borrow:* captions layered on a listen session validates HARK's amplify+transcribe combo.
3. **Petralex Hearing Aid** (iOS/Android/Win) — https://petralex.pro/en — **strongest commercial overlap**: in-app hearing test → auto-fit per-ear curve, +30 dB, dynamic compression, **built-in live transcriber**, tinnitus masking. *Borrow:* self-administered audiogram → personalized amplification (the biggest thing HARK lacks).
4. **Chatable** (iOS/Android) — AI speech-enhancement amplifier; real-time denoise/speech isolation. *Borrow:* AI speech isolation (vs flat gain) is the modern bar. ref: https://www.hearingtracker.com/opinion/apps-that-boost-speech-live-listen-sound-amplifier-and-chatable
5. **EarMachine** (iOS) — NIH-funded; two-dial (Loudness + Fine-Tuning) "no audiogram" personalization. *Borrow:* low-cognitive-load two-knob setup.
6. **BioAid** (iOS) — Univ. of Essex; cochlea-inspired non-linear compression, preset tree. https://newatlas.com/bioaid-iphone-hearing-aid-app/26857/ *Borrow:* compress-loud/lift-quiet safety philosophy.
7. **HearMax (Super Hearing Aid)** (Android, Ronasoft) — https://play.google.com/store/apps/details?id=com.ronasoftstudios.hearmax — **AEC + AGC**, EQ/presets, bass boost, noise suppression. *Borrow:* AEC+AGC to stop feedback howl & clipping — the mass-market feature set.
8. **Olive Smart Ear / Olive Pro** (companion) — named sound modes Boost/Clear/Quiet. *Borrow:* modes instead of sliders.
9. **Nuheara IQbuds² MAX** — in-app **NAL-NL2** hearing personalization ("Ear ID"). https://www.nuheara.com/usa/products/iqbuds-max/ *Borrow:* clinically-validated NAL-NL2 fitting for credibility.

### Hearing-aid OEM companion apps (control, not amplify-via-phone)
10–13. **myPhonak, Oticon ON, My Starkey/Thrive, ReSound Smart 3D** — volume/program control, geotagged auto-programs, remote tele-audiology tuning. *Borrow:* location-aware auto-profiles ("Restaurant" preset). comparison: https://puretonetest.com/blog/best-hearing-aid-apps/

### Live-transcription / captioning (the "Whisper" axis)
14. **Live Transcribe (Google)** — https://www.android.com/accessibility/live-transcribe/ — 120+ languages + sound-event cues (cloud). *Borrow:* sound-event cues + fast caption refresh.
15. **Otter.ai** — https://play.google.com/store/apps/details?id=com.aisense.otter — real-time + speaker labels + summaries (cloud). *Borrow:* diarization + session summary/export.
16. **Ava** — https://www.ava.me/ — 24/7 captions, color-coded speakers, in-person mode. *Borrow:* multi-speaker conversation UI.
17. **Apple Live Listen captions / Hearing Helper / Deaf Transcribe** (iOS) — minimalist full-screen face-to-face captions.

---

## Part 2 — Open-Source Repositories

### Real-time mic → headphone engines (the core loop)
18. **google/oboe** — https://github.com/google/oboe — **Apache-2.0** — low-latency C++ audio; ships **LiveEffect** (mic→speaker passthrough) and **FXLab**. *The recommended foundation.*
19. **vatbub/HearingAidAndroid** — https://github.com/vatbub/HearingAidAndroid — **Apache-2.0** (bundles Superpowered) — closest open-source twin: mic→amplify→headphones ~10 ms, EQ + setup wizard. *Borrow:* whole amplify-to-headphone flow + per-user EQ wizard.
20. **pgys/TheOpenHearingProject** — https://github.com/pgys/TheOpenHearingProject — **GPL-3.0** — JUCE cross-platform live mic freq/gain/resonance. *Caution: copyleft.*
21. **jellyyams/mic-repeater-android** — https://github.com/jellyyams/mic-repeater-android — *(no license file — don't copy without clarifying)* — routes a BT mic to default output.
22. **hardcodedjoy/android-lib-audioinput** — https://github.com/hardcodedjoy/android-lib-audioinput — lightweight capture primitives.
23. **reuniware/OboeAudioRecorder** — https://github.com/reuniware/OboeAudioRecorder — Oboe capture in background/foreground service pattern.

### Open-source hearing-aid DSP (NR / compression / feedback)
24. **HoerTech-gGmbH/openMHA** — https://github.com/HoerTech-gGmbH/openMHA — **AGPL-3.0** — gold-standard: multiband WDRC, single-channel NR, **adaptive feedback cancellation**, beamformers, NAL-NL2/DSL fitting. paper https://arxiv.org/abs/2103.02313 *Use as reference/spec only — AGPL.*
25. **m-r-s/hearingaid-prototype** — https://github.com/m-r-s/hearingaid-prototype — consumer prototype on openMHA; calibration methodology.
26. **openaudiology/openha** — https://github.com/openaudiology/openha — open hearing-aid HW + embedded DSP.
27. **yihu2015/openhasp** — https://github.com/yihu2015/openhasp — open hearing-aid signal processing routines.
28. **woheller69/audiometry** — https://github.com/woheller69/audiometry — Android hearing-test app → start for our in-app audiogram.

### On-device Whisper / streaming ASR for Android
29. **ggml-org/whisper.cpp** — https://github.com/ggml-org/whisper.cpp — **MIT** — reference port + `whisper.android` sample. *What HARK already uses.*
30. **argmaxinc/WhisperKitAndroid** — https://github.com/argmaxinc/WhisperKitAndroid — **MIT** — **streaming/chunked** + Qualcomm NPU/GPU accel (archived Jan 2026 → successor `argmax-sdk-kotlin` on LiteRT). *Best streaming reference.*
31. **liam-mceneaney/androidwhisper.cpp** — https://github.com/liam-mceneaney/androidwhisper.cpp — real-time ~0.5 s sliding-window demo. *Closest to our streaming need.*
32. **vilassn/whisper_android** — https://github.com/vilassn/whisper_android — **MIT** — offline Whisper via TFLite + live demo.
33. **nyadla-sys/whisper.tflite** — https://github.com/nyadla-sys/whisper.tflite — quantized ~40 MB TFLite.
34. **EberronBruce/WhisperCore_Android** — https://github.com/EberronBruce/WhisperCore_Android — coroutine-friendly Kotlin wrapper over whisper.cpp.
35. **mikeesto/whispercpp-android** — https://github.com/mikeesto/whispercpp-android — smallest working integration.
36. **godmode2k/whisper.cpp.android** — https://github.com/godmode2k/whisper.cpp.android — adds OpenCL GPU + ML-Kit translation + TTS.
37. **kafkasl/phone-whisper** — https://github.com/kafkasl/phone-whisper — uses sherpa-onnx models.

---

## Takeaways
- Direct twins exist but each is partial. **Petralex** = strongest commercial overlap; **vatbub/HearingAidAndroid** = strongest open-source twin.
- **Gaps to exploit:** in-app audiogram→personalized gain (Petralex/Nuheara/woheller69), AEC+AGC feedback control (HearMax/openMHA), AI speech isolation vs flat gain (Chatable/openMHA), and *streaming* (not batch) Whisper captions.
- **Foundation:** `google/oboe` (Apache) + `whisper.cpp` (MIT) — both safe for a closed app.
- **License watch:** openMHA (AGPL) & TheOpenHearingProject (GPL) = reference only; mic-repeater-android = no license.
