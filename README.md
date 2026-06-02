# Advance Hearing

**Advance Hearing** turns your Android phone into a real-time hearing assistant: it captures the microphone, cleans and boosts the voice, and plays it straight to **whatever output you have** — the built-in speaker, wired earphones, a USB-C DAC, or Bluetooth — with on-device speech transcription. It is a successor to **HARK**, rebuilt to drop the hearing-aid/ASHA requirement and to push much harder on noise reduction, voice stability, and latency.

---

## 🎯 What it does
- Captures real-time audio from the phone's microphone
- **Strong, multi-stage noise reduction** (echo/gain control + neural denoise)
- **Stable, clear voice** via dynamic-range compression, clarity shaping and a safety limiter
- Plays to **any connected output** — no special hearing-aid hardware required
- **Latency-honest routing**: true live monitoring on wired/USB/speaker; on Bluetooth it tells you the real lag and routes to the lowest-latency profile available
- On-device transcription powered by [OpenAI Whisper](https://openai.com/index/whisper/) (whisper.cpp)

## 🦻 Who it's for
- Anyone who wants clearer, louder, cleaner speech in meetings, classrooms, or noisy places
- Users without a dedicated hearing aid — earbuds, a wired headset, or even the phone speaker work
- People who want live captions alongside amplified audio

## 🧱 How it's built
Low-latency C++ audio core (Google **Oboe**) with a Kotlin / Jetpack Compose front-end, Hilt DI, Room + DataStore, and **whisper.cpp** for transcription. See [`docs/`](docs/) for the full research knowledge base and the phased [build roadmap](docs/ROADMAP.md).

> **A note on Bluetooth latency:** true "zero lag" is only possible on wired/USB/built-in-speaker output. Classic Bluetooth (A2DP) adds 150–300 ms and is not usable for live monitoring; the app detects this and warns or reroutes. See [`docs/research/05-LOW-LATENCY-AUDIO.md`](docs/research/05-LOW-LATENCY-AUDIO.md).

---

## 🙋‍♂️ Author
Built by Thivyan Pillay, as the next generation of HARK.

"Hearing assistance should be accessible — on any phone, with any earphones."
