# Noise Reduction — Vendoring Guide

The `AudioEnhancer` (`audio_enhancer.h/.cpp`) is wired into the engine's output path and
driven by the existing **Noise Suppression** toggle, but ships as a **pass-through** until
you vendor one or both denoisers below. Both are BSD-3 (safe for a closed app). See
`docs/research/03-NOISE-REDUCTION.md` for the full evaluation.

Integration points already in place:
- `HarkAudioEngine::start()` calls `mEnhancer.configure(sampleRate, 1)`.
- `HarkAudioEngine::setNoiseSuppressionEnabled()` sets `NrMode::Both`/`Off`.
- `HarkAudioEngine::onAudioReady()` (output) calls `mEnhancer.process(outputData, framesRead)`.
- `CMakeLists.txt` compiles `enhance/audio_enhancer.cpp` and has commented blocks for both libs.

---

## 1. RNNoise (recommended first — tiny, ~0 look-ahead)
Repo: https://github.com/xiph/rnnoise (BSD-3)

1. Clone into `app/src/main/cpp/enhance/rnnoise/` (keep `src/`, `include/`; run `autogen.sh`
   on a dev box first to fetch the model, or commit a `rnnoise_data.c`).
2. In `CMakeLists.txt`, uncomment the **RNNoise** block (adds `src/*.c` and the include dir)
   and add `target_compile_definitions(hark PRIVATE HARK_USE_RNNOISE)`.
3. Rebuild. `audio_enhancer.cpp` already calls `rnnoise_create` / `rnnoise_process_frame`
   (480-sample, int16-scaled-float frames) / `rnnoise_destroy`.
4. **TODO for production:** add a cross-block ring buffer so the `< 480` leftover samples at
   each block boundary aren't passed through unprocessed; and resample if the device rate is
   not 48 kHz (RNNoise is 48 kHz only).

## 2. WebRTC APM (NS + AEC + AGC — biggest win for a hearing app)
Repo: https://gitlab.freedesktop.org/pulseaudio/webrtc-audio-processing (BSD-3)
Prebuilt Android `.so`: https://github.com/Yishiba/chromium_libwebrtc_audio_preprocessing_for_android

1. Either build the standalone module with Meson + Android cross-files for each ABI
   (`arm64-v8a`, `armeabi-v7a`, `x86_64`), or drop a prebuilt static/shared lib under
   `enhance/webrtc/libs/<ABI>/` and headers under `enhance/webrtc/include/`.
2. In `CMakeLists.txt`, uncomment the **WebRTC APM** block + the `add_library(... IMPORTED)`
   + `target_link_libraries(hark webrtc_apm)` + `target_compile_definitions(hark PRIVATE HARK_USE_WEBRTC_APM)`.
3. In `audio_enhancer.cpp`, finish the `process()` WebRTC branch: feed `audio` through
   `apm->ProcessStream(...)` in fixed **10 ms** frames using `webrtc::StreamConfig`
   (e.g. 480 samples @ 48 kHz mono). `configure()` already builds + configures the APM
   (HPF + AEC3 + AGC2 + high NS).
4. **AEC note:** to cancel the device's own output leaking into the mic you must also call
   `apm->ProcessReverseStream()` with the playback signal. The current engine is a monitor
   loop (mic→speaker); feed the output block as the reverse stream for true echo control.

## Ordering
`NrMode::Both` = WebRTC front-end (HPF/AEC/AGC/NS) **then** RNNoise, matching the recommended
chain. WebRTC's AEC/AGC tame leakage and level swings that a pure denoiser ignores; RNNoise
then removes residual broadband/non-stationary noise.

## Verifying it's active
`AudioEnhancer::isNeuralAvailable()` returns true only when a macro is defined. Surface it in
diagnostics so QA can confirm the denoiser is compiled in (logged at `configure()`).

## Phase-2+ upgrade path
For higher quality than RNNoise, evaluate **GTCRN via sherpa-onnx** (ONNX Runtime Mobile,
~48K params, Android-ready) or **DeepFilterNet** (full-band). These use a different runtime
(ONNX) rather than a C drop-in, so they'd be a sibling backend behind a new `NrMode`.
