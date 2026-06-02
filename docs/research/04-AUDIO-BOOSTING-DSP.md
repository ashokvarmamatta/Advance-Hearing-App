# Audio Boosting / Voice-Clarity DSP

Amplification & clarity techniques from real hearing aids / sound amplifiers, with implementation sketches for a real-time C++ engine (Oboe/AAudio callback @ 48 kHz, 64–256-frame blocks). Parameter ranges are what openMHA / Tympan(BTNRH) actually ship.

## 1. Wide Dynamic Range Compression (WDRC) — the core "boost"
**What:** level- *and* frequency-dependent gain — lots of gain for quiet sounds, little for loud — compressing a wide input range into the listener's narrowed residual range. WDRC = low threshold (<50 dB SPL), low ratio (<5:1), short attack (<5 ms), short release (20–100 ms).
**Why:** impaired ears have *loudness recruitment* — usable range can be 30–40 dB not ~100 dB. Flat gain leaves soft consonants inaudible or makes loud sounds painful. **Highest-impact technique.**
**Multiband:** loss is sloping → split into N bands (3–18; commonly 4–16), compress each, recombine. openMHA example: **9 log bands** `[177 297 500 841 1414 2378 4000 6727 11314]` Hz; Tympan ships single- and 8-band FIR.
**Per-band sketch:**
- Envelope: `env = sqrt(smooth(x^2))` one-pole. Attack/release `alpha = exp(-1/(tau*fs))`; openMHA `dc` defaults `tau_attack≈0.02 s`, `tau_decay≈0.1 s` (fast attack rising, slow release falling).
- Env → dB SPL via calibration `maxdB` (full-scale→SPL; Tympan `maxdB=115`).
- Broken-stick curve: below `tk` (knee threshold dB SPL) apply linear `tkgain`; above, ratio `cr` (1.0 linear … 3–10). Optional expansion below `exp_end_knee` (`exp_cr`) to suppress very quiet noise; hard broadband output limit `bolt` at top.
  `gain_dB = tkgain` (input < tk); `gain_dB = tkgain − (1 − 1/cr)·(input_dB − tk)` (above knee). Soft knee 5–10 dB (quadratic) to avoid "breathing."
- openMHA `dc` uses a **precomputed gain LUT** (`gtdata` indexed from `gtmin` in `gtstep` dB) — fast, arbitrary shape; worth copying.
**Refs:** openMHA dc cfg https://github.com/HoerTech-gGmbH/openMHA/blob/master/examples/01-dynamic-compression/dynamiccompression.cfg · Tympan WDRC https://github.com/Tympan/Tympan_Library/blob/main/examples/03-Intermediate/WDRC_FIR_8Band/WDRC_FIR_8Band.ino · single-band https://github.com/Tympan/Tympan_Library/blob/main/examples/03-Intermediate/WDRC_SingleBand/WDRC_SingleBand.ino · I/O plotter https://tympan.github.io/Tympan_Library/WDRC_Plotter.html · theory https://pmc.ncbi.nlm.nih.gov/articles/PMC4172289/ , https://www.ncbi.nlm.nih.gov/pmc/articles/PMC10260239 , release-time vs #channels https://pmc.ncbi.nlm.nih.gov/articles/PMC4336616/

## 2. AGC & Loudness Normalization (LUFS)
**What:** slow broadband leveler holding long-term loudness near a target (distinct from fast per-band WDRC). AGC-i (input, protect) and AGC-o (output, stabilize).
**LUFS (EBU R128 / ITU-R BS.1770):** normalize to *perceived* loudness via K-weighting (high-shelf >2 kHz + bass roll-off <100 Hz). Targets: broadcast −23 LUFS; **phone-speaker speech ~−16 LUFS**. Windows: momentary 400 ms, short-term 3 s.
**Why:** environments swing whisper→bus engine; user shouldn't keep touching volume. Keeps WDRC in its sweet spot; K-weighting de-emphasizes rumble.
**Sketch:** true-RMS or log-envelope detector, **slow** constants (attack ~50–200 ms, release ~1–5 s). `gain_dB += k·(target_dB − measured_dB)`, slew-limited. LUFS: K-weight biquads → running mean-square over 400 ms/3 s → `LUFS = −0.691 + 10·log10(meanSquare)`; absolute −70 LUFS gate. **Use libebur128 (BSD)** for the math.
**Refs:** https://en.wikipedia.org/wiki/EBU_R_128 · https://essentia.upf.edu/reference/std_LoudnessEBUR128.html · AGC design https://hal.univ-lorraine.fr/hal-01397371/document

## 3. Frequency Shaping / EQ for hearing loss
**What:** fixed (or fitting-derived) gain-vs-frequency to compensate the audiogram. Standard = **NAL-NL2** (DSL m[i/o] 5 for pediatrics) — prescribe target gain per freq + compression ratios.
**NAL-NL2 character:** more low+high gain, less mid; individualized by loss, gender, age, experience, language.
**Why:** sloping high-freq loss is exactly where consonants live. Presence boost **1–4 kHz** + HF lift restores /s/ /f/ /t/ /k/. A **tilt filter** (low-shelf cut + high-shelf boost, pivot ~1 kHz) is a one-knob proxy without a full audiogram.
**De-essing:** HF boost re-amplifies sibilance/feedback → one-band dynamic EQ: 4–8 kHz bandpass detector ducks a high-shelf when sibilance spikes (dynamic, not static cut).
**Sketch:** cascaded **RBJ biquads** (Audio EQ Cookbook): peaking `fc≈2.5–3 kHz, Q≈0.7–1.5, +3–10 dB`; high-shelf `fc≈4–6 kHz` for slope; HPF for rumble. With audiogram: thresholds → NAL-NL2 → per-band gains (openMHA can compute the fit).
**Refs:** NAL-NL2 white paper https://www.phonak.com/content/dam/phonak/en/evidence-library/white-paper/technical-paper/Focus_40_NAL-NL2_Prescription_GB.pdf · openMHA fits https://github.com/HoerTech-gGmbH/openMHA/blob/master/README_NALNL2.md , https://github.com/HoerTech-gGmbH/openMHA/blob/master/README_DSLmio5.md · de-essing https://www.izotope.com/en/learn/the-dos-and-donts-of-de-essing

## 4. Speech-Clarity / Intelligibility Boosting
Beyond audibility — lift the *information-bearing* parts of speech:
- **Transient enhancement:** amplify fast onsets (plosive/consonant bursts) that carry most intelligibility but are weak vs vowels. ~8–18% intelligibility gain at low SNR, minimal at high SNR.
- **Formant emphasis / spectral sharpening:** raise spectral peaks, deepen valleys (vowels more distinct).
- **Consonant-to-vowel ratio (CVR) boost:** raise low-energy consonants vs vowels.
- **"Speech focus" dynamic EQ:** boost 1–4 kHz when speech-like modulation (4–16 Hz envelope) is detected; back off in steady noise.
**Sketch:** transient detector compares fast (~5 ms) vs slow (~50 ms) envelope per band; when fast≫slow add short gain (3–6 dB, decay 20–40 ms). Formant: LPC/smoothed-FFT envelope raised to power γ>1, renormalized. CVR: voiced (low ZCR, strong pitch) vs unvoiced (high ZCR, broadband) → add gain to unvoiced/transient. Pair with NR so you don't amplify hiss.
**Refs:** transients dissertation http://d-scholarship.pitt.edu/8357/1/DanRasetshwaneDissertation.pdf · tunable EQ for intelligibility https://www.researchgate.net/publication/224711524 · neural WDRC+NR https://journals.sagepub.com/doi/10.1177/23312165241309301

## 5. Limiter / Soft-Knee (hearing protection)
**What:** very-high-ratio compressor with a ceiling. Two jobs: (1) **protection** — never exceed loudness-discomfort level (`bolt`, e.g. 98 dB SPL); (2) **anti-clip** — keep below 0 dBFS.
**Why:** aggressive WDRC+EQ+transient can produce painful/clipping peaks. Mandatory final stage.
**Sketch:** soft knee = quadratic over 5–10 dB. **Look-ahead brickwall:** delay audio by attack window (1–5 ms) via circular buffer, compute gain-reduction on the un-delayed signal (true look-ahead). Attack≈0, release 50–200 ms, cascade two release stages (less pumping). Ceiling ~−1 dBFS + SPL `bolt`.
**Refs:** https://signalsmith-audio.co.uk/writing/2022/limiter/ · look-ahead https://github.com/DanielRudrich/SimpleCompressor/blob/master/docs/lookAheadLimiter.md · JUCE C++ https://github.com/p-hlp/CTAGDRC

## 6. Supporting stages
- **HPF 80–120 Hz** at the very front: kills handling/wind/mains hum/DC, saves headroom.
- **Single-channel NR** before WDRC (so the compressor doesn't pump up noise in pauses). openMHA ships MMSE NR.
- **Adaptive feedback cancellation:** high gain + close mic/speaker → howl. openMHA ships an adaptive feedback canceller + coherence filter; also rely on echo suppression and encourage headset use.
- Beamforming (delay-and-sum, MVDR) documented in openMHA. platform paper https://pmc.ncbi.nlm.nih.gov/articles/PMC9022875/

## 7. Recommended signal-chain order
```
Input (mic, 48 kHz)
 1. Calibration / input gain      → map dBFS ↔ dB SPL (maxdB)
 2. High-pass filter (80–120 Hz)  → rumble/wind/DC, save headroom
 3. Noise reduction (MMSE/Wiener / neural) → clean before amplifying
 4. (Feedback cancellation)       → if mic↔speaker coupling
 5. Analysis filterbank           → N bands (FFT or biquad bank)
 6. Multiband WDRC (per band)     → core boost: soft + loud levelled
 7. Recombine bands
 8. Frequency-shaping EQ          → NAL-NL2 / presence 1–4 kHz / tilt
 9. Speech-clarity stage          → transient/formant/CVR + de-esser
10. Slow AGC / LUFS normalize     → steady loudness (~−16 LUFS)
11. Soft-knee look-ahead limiter  → ceiling = min(bolt SPL, −1 dBFS)
Output (speaker/headset)
```
Rationale: NR before WDRC (no "breathing"); WDRC before EQ (or fold prescription into per-band WDRC gain tables, openMHA `dc` style → merge 5–8); de-esser right after the HF boost that causes sibilance; AGC after clarity; **limiter always dead last**. Light v1 = HPF + (multiband-WDRC-with-prescription) + limiter.

**Best to port:** (1) **Tympan/BTNRH WDRC C code** (most directly portable real-time multiband WDRC); (2) **openMHA** as reference + NAL-NL2/DSL math (AGPL — reimplement, don't link); (3) **libebur128** (BSD) for LUFS + **RBJ biquad** EQ + **look-ahead limiter** (CTAGDRC/SimpleCompressor refs).

> License: openMHA GPL-3.0 and BTNRH/Tympan carry their own terms — verify before copying verbatim; the algorithms/parameters themselves are free to reimplement.
