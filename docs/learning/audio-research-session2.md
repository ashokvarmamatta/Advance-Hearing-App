# Audio Debugging Research — Session 2 (deep-research agents)

Findings from the agents run during the audio-fix session. The actionable distillation is in
`HANDOFF.md`; this preserves the reasoning + source links so nothing is lost.

## A. Glitch-free Oboe mic→speaker monitor
- Two independent input+output Oboe streams + a manual FIFO = textbook "first syllable then
  silence": two hardware clocks drift, no rate matching, FIFO starves → silence. A bigger FIFO
  only delays it. Cold-start race (output fires before input filled) gives the stutter.
- Correct: **`oboe::FullDuplexStream`** — output owns the only callback; input opened
  callback-less and read non-blocking (`timeoutNanos=0`) inside it; base drains 20 callbacks +
  cushion + discards 30 to reach "input empty / output full" equilibrium; override
  `onBothStreamsReady()`. Open output FIRST, input second; input `setBufferCapacityInFrames(out
  capacity*2)`, same sample rate. Mono-in → duplicate to stereo-out in the callback. Don't open
  stereo-exclusive-output + mono-exclusive-input mismatched; keep heavy DSP (RNNoise) bounded or
  off-thread. Adaptive buffer growth on `getXRunCount()`.
- Links: https://github.com/google/oboe/wiki/Using-FullDuplexStream-for-Synchronized-IO ·
  https://google.github.io/oboe/classoboe_1_1_full_duplex_stream.html ·
  https://github.com/google/oboe/wiki/TechNote_Glitches ·
  https://android.googlesource.com/platform/external/oboe/+/refs/heads/main/samples/LiveEffect/README.md ·
  https://github.com/google/oboe/issues/618 · https://github.com/google/oboe/blob/main/docs/FullGuide.md

## B. Speech-safe hearing DSP (why it muted speech, and the fixes)
- Hard noise gate (0-gain below threshold) removes low-energy consonants (/s/,/f/,/t/,/k/) and
  inter-word gaps → "chopped"/silent. Hearing aids never gate. **Remove it.** If a residual floor
  is wanted: gentle **downward expander**, ratio 1.5–2:1, threshold −45..−50 dBFS, **floor −12 dB
  (never mutes)**, attack 5–10 ms, release 80–150 ms, hold 150–250 ms, hysteresis 3–6 dB.
- RNNoise: 48 kHz, contiguous 480-frames, output delayed 1 frame, **mix dry/wet (≥20–40% dry,
  `wet≈0.6*slider`)**, never 100% wet, never stack with WebRTC NS. Discontinuous frames collapse
  its VAD → silence.
- WDRC: ratio ≤3:1 (1.5–3:1), threshold ~45–55 dB SPL, attack 5–10 ms, release 50–150 ms,
  makeup capped +12..+15 dB; operate on a dB envelope, smoothed (NOT per-sample `target/env` at 8×).
- Boost: dB-mapped (`10^(dB/20)`), useful range 0..+18 dB; gain AFTER NS+WDRC, BEFORE limiter.
- Limiter mandatory & last: threshold −1 dBFS, lookahead 2–5 ms, attack ~1 ms, release 30–100 ms,
  soft knee; `clamp(±1)` is only a never-hit safety. Hard clamp alone = clipping/distortion.
- Per-ear balance from mono→stereo is valid (stereo earphones only; attenuate, don't boost > unity).
- **Android `LoudnessEnhancer` is unreliable on Oboe/AAudio** ("Cannot initialize effect engine",
  forces off the fast path) — don't ship it; do loudness in your own DSP.
- Defaults to ship: gate REMOVED; RNNoise on ~50% mix; fixed 110 Hz HPF; gentle WDRC on;
  boost default +6 dB (0..18); limiter always on; LoudnessEnhancer off; balance centered.
- Links: https://www.lewitt-audio.com/blog/what-is-a-noise-gate-expander ·
  https://www.hearingaid.org.uk/hearing-aid-technology/speech-enhancement-in-hearing-aids ·
  https://jmvalin.ca/demo/rnnoise/ · https://github.com/werman/noise-suppression-for-voice ·
  https://pmc.ncbi.nlm.nih.gov/articles/PMC10260239/ · https://pmc.ncbi.nlm.nih.gov/articles/PMC4336616/ ·
  https://www.audiologyonline.com/articles/siemens-expert-series-nal-nl2-11355 ·
  https://mastering.com/brickwall-limiter/ · https://github.com/google/oboe/issues/296 ·
  https://developer.android.com/reference/android/media/audiofx/LoudnessEnhancer

## C. Near/far mic focus (single + dual mic)
- Platform `MicrophoneDirection` / `setPreferredMicrophoneFieldDimension` (API 29): Java-only
  (`AudioRecord`/`MediaRecorder`, NOT AAudio/Oboe), needs multi-mic, returns `false`/no-op on
  almost all devices. Don't depend on it.
- Single mono mic: fuse **level** (inverse-square: near=loud) + **DRR proxy** (fast/slow envelope
  ratio: near=dry/high-ratio, far=reverberant/~1) + optional spectral tilt → "nearness"; tilt gain
  ±9 dB by a focus slider (`emphasis = focus*(2*nearness−1)`). Params: fast env atk/rel 0.30/0.02,
  slow 0.01/0.0015, level window −50..−10 dBFS, DRR map 1.2..3.0, fuse 0.6·level+0.4·DRR, ~50 ms
  smoothing, ±9 dB tilt, centre = passthrough. **Shipped this.**
- Phase-2: 2-mic **Power-Level-Difference** (near source ~10 dB inter-mic diff; far/diffuse ≈0) or
  differential beamforming — needs Java `AudioRecord` + `AudioSource.UNPROCESSED` + channel-index
  mask, gated on `PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED`; AAudio `Unprocessed` is silent on
  many devices.
- Links: https://developer.android.com/reference/android/media/MicrophoneDirection ·
  https://arxiv.org/pdf/2207.00562 ·
  https://www.sciencedirect.com/science/article/abs/pii/S0003682X09001091 ·
  https://developer.android.com/media/platform/sharing-audio-input · https://github.com/google/oboe/issues/1110

## D. Live waveform + WAV recording
- Compose waveform: keep history in a plain array (NOT `mutableStateListOf`); redraw frame-paced
  via `withFrameNanos`; cache Path/Stroke with `drawWithCache`; for true PCM scope, fill a
  preallocated `FloatArray`/direct `ByteBuffer` from native once per frame (no per-sample JNI).
- WAV recording: **never do file I/O on the audio callback** — push to a lock-free SPSC ring on
  the audio thread, drain to file on a worker thread. 44-byte RIFF/WAVE header, 16-bit PCM mono,
  patch the two size fields on close. Record raw-mic and processed-output to separate files to
  isolate capture vs DSP. Save in `filesDir` (app-private, no permission); share via FileProvider
  `ACTION_SEND_MULTIPLE`, `content://` + `FLAG_GRANT_READ_URI_PERMISSION`. **Shipped this** (`cpp/wav_recorder.h`).
- Links: https://developer.android.com/develop/ui/compose/graphics/draw/modifiers ·
  https://www.glureau.com/2021/09/03/Compose-Sound-Visualizer/ ·
  http://tiny.systems/software/soundProgrammer/WavFormatDocs.pdf ·
  https://github.com/google/oboe/blob/main/docs/FullGuide.md ·
  https://developer.android.com/training/secure-file-sharing/share-file
