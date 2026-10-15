<div align="center">

# 🦻 Advance Hearing

### Turn any Android phone into a real-time hearing assistant — clearer, louder, cleaner speech to *any* earphones.

<img src="https://readme-typing-svg.herokuapp.com?font=Fira+Code&weight=500&size=18&pause=1000&color=00D4AA&center=true&vCenter=true&width=560&lines=Real-time+noise+removal+(RNNoise);Boost+beyond+100%25+loudness;Any+output+-+no+Bluetooth+needed;Live+on-device+captions+(Whisper);Per-ear+balance+%2B+WDRC" />

<br/>

![Platform](https://img.shields.io/badge/Platform-Android_9%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Kotlin_+_C++-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/Jetpack_Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-4CAF50?style=for-the-badge)

</div>

---

## 🤔 Why This Project Exists

I built **Advance Hearing** because the people I made it for don't have a fancy hearing aid — they have a phone and a pair of earphones. Most "phone-as-hearing-aid" apps either lock you into specific Bluetooth hearing aids, or they just crank the volume (which makes the *noise* louder too). I wanted something that actually cleans up speech and works with whatever you already own.

> 🤔 **Do I need special hearing-aid hardware?** → No. It plays to your phone speaker, wired earphones, USB-C audio, or Bluetooth — whatever's connected.
>
> 🤔 **If I turn the boost up, does the background noise get louder too?** → No. A neural denoiser and a noise gate hold the hiss down while a compressor lifts the *quiet speech*.
>
> 🤔 **Can I watch TV with it without the sound lagging behind the picture?** → On wired/USB/speaker, yes — it runs on a low-latency audio path. Over Bluetooth there's an unavoidable delay (that's physics, not the app), and the app warns you when that happens.

This is **actively being worked on** and has real limitations: the bundled APK is a debug build, the neural denoiser adds ~10 ms of latency, and Bluetooth audio will always lag for live use. AI tools (Claude) were used as an *engineering assistant* — to research the audio DSP literature, scaffold the native engine, and speed up the boilerplate — not as a replacement for the design decisions.

---

## 📖 What is Advance Hearing?

It listens through your phone's microphone, cleans and amplifies the speech in real time, and plays it straight into your ears — with optional live captions of what's being said. Think of it as a smart, software-only hearing booster that fits in your pocket.

```
🎙️ Phone mic → 🧹 Noise removal → 📢 Boost + clarity (WDRC) → 🛡️ Safety limiter → 👂 Your earphones
                      └────────────→ 📝 Whisper → 💬 Live captions
```

---

## ✨ Features

### 👂 Hearing & Boost &nbsp; ![](https://img.shields.io/badge/✅_Stable-4CAF50?style=flat-square) ![](https://img.shields.io/badge/Real--time-00D4AA?style=flat-square)

| Feature | What it does |
|---|---|
| 🔊 **Boost (MAX)** | Amplifies quiet voices up to +45 dB. |
| 🧠 **WDRC compression** | Lifts soft speech a lot, loud sounds little — so quiet voices become clear without anything getting painful. |
| 🔥 **Extra loudness** | Pushes volume *beyond* the system maximum using Android's LoudnessEnhancer. |
| 🎚️ **Per-ear balance** | Send more sound to your weaker ear with a single slider. |
| 🛡️ **Safety limiter** | Always-on soft-knee limiter stops clipping and protects your hearing. |

### 🧹 Noise Reduction &nbsp; ![](https://img.shields.io/badge/✅_Stable-4CAF50?style=flat-square) ![](https://img.shields.io/badge/RNNoise-7F52FF?style=flat-square)

| Feature | What it does |
|---|---|
| 🤖 **Neural denoise** | RNNoise removes background noise from speech in real time, on-device. |
| 🚪 **Noise gate** | Silences the noise floor between words so boosting never raises the hiss. |
| 〰️ **Speech enhancement** | High-pass filtering cuts rumble, wind and handling noise. |

### 🔌 Output & Latency &nbsp; ![](https://img.shields.io/badge/Any_Output-2196F3?style=flat-square) ![](https://img.shields.io/badge/Latency--aware-00D4AA?style=flat-square)

| Feature | What it does |
|---|---|
| 🔈 **Works with anything** | Speaker, wired headset, USB-C DAC, or Bluetooth — no special hardware. |
| 🟢 **Live / lag indicator** | Shows the active output and its real latency (green = live, red = laggy). |
| ⚠️ **Bluetooth honesty** | Warns when classic Bluetooth (A2DP) adds 150–300 ms, so you know to go wired for TV. |

### 📝 Live Transcription &nbsp; ![](https://img.shields.io/badge/✅_Stable-4CAF50?style=flat-square) ![](https://img.shields.io/badge/On--device-4CAF50?style=flat-square) ![](https://img.shields.io/badge/Free-4CAF50?style=flat-square)

| Feature | What it does |
|---|---|
| 💬 **Live captions** | On-device OpenAI Whisper turns speech into text — no internet, nothing leaves your phone. |
| 🔔 **Sound events** | Flags non-speech sounds like music, laughter, applause, doorbell, siren. |
| 🗂️ **History** | Saves past transcriptions you can revisit and share. |
| 🎛️ **Model picker** | Choose Tiny / Base / Turbo Whisper models to trade speed for accuracy. |

---

## 🚧 Work in Progress

| Area | Status |
|---|---|
| Core hearing engine, RNNoise, WDRC, captions | ![](https://img.shields.io/badge/✅_Stable-4CAF50?style=flat-square) |
| Extra-loudness session effect | ![](https://img.shields.io/badge/Opt--In-blue?style=flat-square) (allocates a session, slightly higher latency) |
| WebRTC AEC/AGC denoise front-end | ![](https://img.shields.io/badge/🔧_Planned-FF9800?style=flat-square) |
| Signed Play-Store release | ![](https://img.shields.io/badge/🔧_Planned-FF9800?style=flat-square) (current APK is a debug build) |
| Bluetooth A2DP live monitoring | ![](https://img.shields.io/badge/🐛_Physics_Limit-F44336?style=flat-square) (use wired/USB for zero-lag) |

🐞 Found something broken? Open an issue → [github.com/ashokvarmamatta/Advance-Hearing-App/issues](https://github.com/ashokvarmamatta/Advance-Hearing-App/issues) · deep design notes live under [`docs/`](docs/).

---

## 🛠️ Tech Stack

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![C++](https://img.shields.io/badge/C++-00599C?style=flat-square&logo=cplusplus&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Oboe](https://img.shields.io/badge/Oboe-Audio-FF6F00?style=flat-square)
![Hilt](https://img.shields.io/badge/Hilt-DI-2196F3?style=flat-square)
![Room](https://img.shields.io/badge/Room-DB-4CAF50?style=flat-square)
![Whisper](https://img.shields.io/badge/whisper.cpp-000000?style=flat-square&logo=openai&logoColor=white)
![RNNoise](https://img.shields.io/badge/RNNoise-7F52FF?style=flat-square)

| | Layer | Technology |
|---|---|---|
| 🎨 | UI | Jetpack Compose + Material 3 |
| 🧩 | Architecture | MVVM, Hilt DI, Kotlin coroutines / StateFlow |
| 🔊 | Audio engine | Google **Oboe** (AAudio) low-latency C++ |
| 🧹 | Noise removal | **RNNoise** (neural) + noise gate + high-pass |
| 📢 | Amplification | WDRC compression, per-ear gain, soft-knee limiter, Android LoudnessEnhancer |
| 📝 | Transcription | **whisper.cpp** (ggml, on-device) |
| 💾 | Storage | Room (history) + DataStore (settings) |

---

## 🏗️ Architecture

<details>
<summary>📂 Project structure</summary>

```
Advance Hearing App/
├── 📁 app/src/main/
│   ├── 📁 java/com/thivyanstudios/hark/
│   │   ├── 🎵 audio/         # AudioEngine, OutputRoute, processors
│   │   ├── 💾 data/          # Room, DataStore, Whisper model manager
│   │   ├── 🔌 di/            # Hilt modules
│   │   ├── 🛎️ service/        # Foreground streaming service
│   │   ├── 🖼️ ui/            # Compose screens (Home/Transcribe/History/Settings)
│   │   └── 🧰 util/          # Logging, permissions, constants
│   └── 📁 cpp/
│       ├── ⚙️ hark_audio_engine.cpp   # Oboe full-duplex + DSP (WDRC, gate, limiter)
│       ├── 🌉 jni_bridge.cpp          # Kotlin ↔ native
│       ├── 🧹 enhance/rnnoise/        # vendored RNNoise denoiser
│       └── 🗣️ whisper/                # vendored whisper.cpp / ggml
└── 📚 docs/                  # Audio research knowledge base + roadmap
```
</details>

---

## 🚀 Getting Started

**📦 Just want to try it?** Grab the APK from [**Releases**](https://github.com/ashokvarmamatta/Advance-Hearing-App/releases) (arm64 debug build) and sideload it.

### 🧰 Prerequisites
- 🤖 Android Studio (with NDK + CMake)
- ☕ JDK 21 (the bundled JetBrains Runtime works)
- 📱 An arm64 Android device (Android 9 / API 28+)

### 🔨 Build & run
```bash
./gradlew :app:assembleDebug
# APK → app/build/outputs/apk/debug/app-debug.apk
```

### ▶️ First-time setup
1. 🎧 Plug in earphones (wired/USB for the lowest latency).
2. 🎙️ Grant the **microphone** permission when asked.
3. 🟢 Tap the big mic button to start streaming.
4. 🎚️ Slide **Boost**, **Noise suppression** and **Extra loudness** to taste.
5. 📝 (Optional) Download a Whisper model in Settings to enable live captions.

---

<div align="center">

### 🦻 Hearing assistance should work on any phone, with any earphones.

### 👤 ashokvarmamatta

<p align="center">
<a href="https://github.com/ashokvarmamatta"><img src="https://img.shields.io/badge/GitHub-181717?style=for-the-badge&logo=github&logoColor=white" /></a> &nbsp;
<a href="mailto:designforapps@gmail.com"><img src="https://img.shields.io/badge/Email-D14836?style=for-the-badge&logo=gmail&logoColor=white" /></a>
</p>

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:0d1117,50:00D4AA,100:7C5CFC&height=80&section=footer" width="100%"/>

</div>
