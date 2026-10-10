<!-- Saved by scripts/save_scout_reply.py from the subagent transcript; the text below is the subagent's reply, unedited. Role 02 output: leads only, nothing here is verified. -->

# SCOUT ROUND 1 - SC-4 - own voice / multi-microphone (target file: sources/SCOUT-ROUND-1-SC4-own-voice.md)

Round 1: 33 leads across 7 sub-categories. Strongest: L01 (enrolled own-voice cancellation, 2 ms algorithmic latency), L13 (two-mic adaptive-filter own-voice detector, the closest match to "headset mic as reference"), L21 + L06 (power-level-difference method and its active patent). Gaps: no open CODE for own-voice detection or own-voice removal; no source at all for the exact wired-headset-mic + phone-mic pair; whether Android lets one app capture both mics at once is not answered by the page opened.

Notes on method: every URL below was opened this run. Licence / date / latency fields are copied from the page as the fetch tool returned it, otherwise "not seen". The fetch tool returns a summarised reading of each page, so figures should be re-read in the original at registration (role 03). The HH:MM stamps on my three in-run checkpoints were not read from a clock and are not real times.

## 1. What I searched (angles)
1. own-voice detection in hearing aids, two-microphone level difference
2. power level difference (PLD) dual-microphone phones
3. personalised speech enhancement / enrolled-speaker removal for hearables, with code
4. occlusion effect and own-voice processing reviews (Trends in Hearing, Hearing Review)
5. target-speaker extraction, causal / streaming, "speaker suppression / removal"
6. adaptive noise cancelling with a boom / reference microphone, hear-through
7. own-voice detection papers (arXiv / IEEE), deep learning
8. MVDR / GSC beamformer code in C/C++
9. coherence-based dual-microphone enhancement
10. openMHA own-voice plugin, adaptive differential microphone
11. pDCCRN / VoiceFilter-Lite / E3Net implementations
12. "Look Once to Hear" target speech hearing
13. own voice too loud vs compression / AGC behaviour
14. smartphone hearing-aid apps using two phone microphones (UT Dallas)
15. wired headset inline mic + phone mic, NLMS reference, sidetone
16. Elko adaptive differential microphone
17. active occlusion cancellation
18. tolerable hearing-aid delay on own voice (comb filter)
19. Android concurrent capture from two input devices
20. own-voice / in-ear datasets
21. crosstalk-resistant ANC, speech leakage into the reference
22. NLMS two-microphone C libraries on GitHub

Angles 15, 21 and 22 returned nothing directly on target (patents and student projects only). That is two-plus consecutive thin angles on the "reference mic" question, which is the stop condition for that sub-topic in this round.

## 2. Category table

| Sub-category | Found | Notes |
|---|---|---|
| Own-voice DETECTION (hearing aids) | 5 (L11, L12, L13, L22, L08) | 1 paper, 3 patents, 1 trade article. No open code found. |
| Own-voice REMOVAL by enrolment (personalised SE / TSE inverted) | 9 (L01, L02, L03, L04, L09, L10, L16, L17, L18, plus L25) | L01 is the only source whose stated goal is removing the enrolled voice; the rest keep or extract a voice. |
| Two-mic level difference / PLD / coherence on phones | 4 (L05, L06, L21, L27) | Coherence paper (Yousefian & Loizou) blocked by reCAPTCHA and a certificate error; not a lead yet. |
| Beamforming (differential, MVDR, GSC) code and papers | 7 (L14, L15, L19, L20, L23, L26, L32) | |
| Close mic as REFERENCE to cancel own voice in a far mic (wired headset + phone) | none exact; 3 adjacent (L13, L27, L28) | None exists in what I searched because products put both mics on the head; the phone + headset pair appears in no paper, repo or patent I opened. L13 describes the same adaptive-filter structure for two head-worn mics. Needs the domain's own words next round ("near-end speech canceller", "self-voice", "sidetone cancellation"). |
| Occlusion / own-voice loudness complaint and remedies | 5 (L07, L08, L24, L29, L30) | Acoustic remedies (vents, open fit, active occlusion cancellation) dominate; the DSP remedy seen is "lower gain / freeze compressor while the wearer talks". |
| Latency tolerance on own voice | 2 (L30, L31) | Belongs mainly to SC-5; listed because it bounds every method above. |
| Android capture of two mics at once | 1 (L33) | Page does not answer the same-app, two-device case. SC-3 territory. |
| Datasets for own voice | 1 (L25) | |

## 3. Lead list
Shape: URL | what it is | RQ(s) | licence as shown | last activity as shown | how found | red flags

L01. https://arxiv.org/abs/2606.23332 | Paper "Don't Listen to Me: A Lightweight, Low-Latency Model for Own-Voice Cancellation in Far-Field Speech Enhancement" (Østergaard, Zahid, Ulbæk, Bagge, Olsen, Lindrup). Removes an ENROLLED speaker from a noisy multi-talker mixture while keeping other speech; time-domain; TD-SpeakerBeam vs a Mamba-MinGRU masker; abstract: "only 2 ms algorithmic latency" | RQ1, RQ3 | CC BY 4.0 | Submitted 22 Jun 2026 | angle 5 | no code link on the page; microphones not stated on the abstract page; neural model, arm64 cost unknown; a search summary says reverberant evaluation is future work

L02. https://arxiv.org/html/2509.20875v2 | Paper PAS-SE (Ohlenbusch, Kegler, Stamenovic; Bose + Fraunhofer IDMT): personalised SE by enrolment vs auxiliary-sensor SE with an in-ear mic, and both combined; "a frame length of 32 ms and a frame shift of 16 ms" at 16 kHz; causal LSTM | RQ1 | CC BY 4.0 | stamp 04 Feb 2026 | angle 3 | goal is to KEEP the wearer's voice (voice pickup), the inverse of ours; needs an in-ear mic

L03. https://github.com/Bose/passe | Code for PAS-SE (training scripts, configs for Vibravox) | RQ1 | not seen (no licence file visible) | not seen ("20 Commits") | linked from https://bose.github.io/passe/ (also opened: audio examples, no licence, no date) | NO LICENCE shown; no pretrained weights mentioned; Python / PyTorch only

L04. https://arxiv.org/abs/2409.04136v1 | Paper "Low Complexity Own Voice Reconstruction for Hearables with an In-ear Microphone" (Ohlenbusch, Rollwage, Doclo), FT-JNF based | RQ1 | CC BY 4.0 | 6 Sep 2024 (v2 9 Sep 2024) | angle 3 | no code, no latency figure; reconstructs own voice, does not remove it

L05. https://www.iks.rwth-aachen.de/en/publications/publications-detail//jeub12a/ | Jeub, Herglotz, Krüger, Beaugeant, Vary, "Real-Time Noise Reduction for Dual-Microphone Mobile Phones", ICASSP 2012 show-and-tell: real-time demonstrator of the PLD method | RQ1, RQ2, RQ6 | not seen | Mar. 2012 | angle 2 | BibTeX only, no PDF; superseded by L21

L06. https://patents.google.com/patent/US8903722 | Patent "Noise reduction for dual-microphone communication devices" (Intel Mobile Communications; current assignee Intel Corp): noise estimate from two mics, gain from a PSD ratio, noise removed "from only the power spectral density of the second signal" | RQ1, RQ2 | patent; status shown "Active", adjusted expiration 2033-03-03 | priority 2011-08-29, granted 2014-12-02 | angle 2 | ACTIVE PATENT covering the PLD family; status is Google's assumption

L07. https://pmc.ncbi.nlm.nih.gov/articles/PMC4765810/ | Winkler, Latzel, Holube, "Open Versus Closed Hearing-Aid Fittings: A Literature Review of Both Fitting Approaches", Trends in Hearing 2016: occlusion as "the abnormal perception of the user's own voice as too loud"; remedies = vents (about 4 dB less low-frequency level per 1 mm vent diameter), open fitting, active occlusion reduction (about 15 dB at 300 Hz in one study) | RQ1 | CC BY-NC 3.0 | 2016 Feb 12 | angle 4 | acoustic remedies, not app DSP; the two dB figures came through the fetch summary, re-read in the text

L08. https://hearingreview.com/inside-hearing/research/clinical-study-shows-significant-benefit-voice-processing | Powers, Froehlich, Branda, Weber, "Clinical Study Shows Significant Benefit of Own Voice Processing" (Signia OVP): own voice "is detected and processed separately, while external sounds remain unaffected"; device "automatically changes gain and output when the hearing aid user is talking"; training takes about 10 s of the wearer counting; satisfaction 4.1 -> 5.7 on a 7-point scale, n=21 | RQ1, RQ8 | not seen | Posted January 26, 2018 | angle 4 | manufacturer-authored; detection algorithm not disclosed; article says three participants' occlusion complaint was not solved

L09. https://github.com/wenet-e2e/wesep | WeSep target-speaker-extraction toolkit (speaker / spatial / visual / text cues) | RQ1 | Apache-2.0 (third-party exceptions in THIRD_PARTY_NOTICES.md) | README "Last updated: 2026-09-21"; commit date not seen | angle 5 | README: "production deployment is not yet supported"; ONNX export is an unchecked roadmap item; C++ runtime "retained for reference only"; no mobile build; Python

L10. https://arxiv.org/abs/2407.01857 | SpeakerBeam-SS (Sato et al., NTT, Interspeech 2024): real-time TSE, Conv-TasNet + state-space modelling; "reduces the real-time factor by 78% from the conventional causal Conv-TasNet-based TSE" | RQ1 | CC BY-NC-ND 4.0 | 1 Jul 2024 | angle 5 | no code; extracts the target rather than removing it; no absolute latency on the abstract page

L11. https://arxiv.org/abs/2603.02724 | Paper "Single Microphone Own Voice Detection based on Simulated Transfer Functions for Hearing Aids" (Mayuravaani, Kleijn, Lensen, Sørensen): transformer classifier; 95.52% on simulated head-and-torso data, 90.02% on one-second segments, "few-shot fine-tuning using a small subset achieves 91% accuracy" on real recordings | RQ1 | arXiv non-exclusive distribution licence | Submitted 3 Mar 2026, v2 10 Sep 2026 | angle 7 | no code; one-second segments implies a slow decision; latency not seen. Only SINGLE-mic own-voice detector found, so it fits today's one-mic app

L12. https://patents.google.com/patent/US7512245 | Oticon patent "Method for detection of own voice activity in a communication device" (Rasmussen, Laugesen): cues = acoustic near field of the mouth (FIR filters; "proximity, reactive intensity"), zero-lag inter-ear cross-correlation (source in the median plane), overall level vs the wearer's usual voice level | RQ1 | patent; shown "Expired - Lifetime", adjusted expiration 2024-06-24 | priority 2003-02-25, granted 2009-03-31 | angle 10 | expiry is Google's assumption; head-worn mics. It cites WO 02/098169 as the prior amplitude-difference approach (not opened)

L13. https://patents.google.com/patent/US8477973B2/en | Starkey patent "Hearing assistance system with own voice detection" (Merks): adaptive filter between two mics (mic 1 = desired signal, mic 2 = filter input); "If the hearing aid wearer is talking, the adaptive filter models the relative transfer function between the microphones"; own voice declared when error power is much lower than mic-1 power and the largest normalised coefficient is roughly 0.5 to 0.9 | RQ1 | patent; shown active, adjusted expiration 2031-02-21 | priority 2009-04-01, granted 2013-07-02 | angle 10 | ACTIVE PATENT and the nearest described structure to "close mic as reference for a far mic". Family members seen in results but not opened: US10171922, US10715931, EP2242289

L14. https://github.com/athena-team/athena-signal | C library callable from Python: MVDR, GSC (fixed beamformer + adaptive blocking matrix + adaptive interference canceller), AEC with double-talk detection, MCRA-based noise suppression | RQ1, RQ2, RQ5 | Apache-2.0 | not seen ("15 Commits", no date) | angle 8 | supported environments listed are Linux / MacOS / Windows; no mobile build mentioned; small commit history

L15. https://github.com/HoerTech-gGmbH/openMHA | ADDITION to registered S20: page lists "bilateral adaptive differential microphones for noise suppression", "a MVDR beamformer", "Adaptive MVDR beamformer", "binaural coherence filter for feedback reduction and dereverberation". No own-voice plugin is mentioned on the page | RQ1, RQ4, RQ5 | AGPL-3.0 | "Current release: 4.18.1 (2026-06-06)" | S20, opened to check own-voice content | AGPL = reference-only for a closed app

L16. https://arxiv.org/abs/2204.00771 | Paper E3Net (Thakker, Eskimez, Yoshioka, Wang; Microsoft): real-time personalised speech enhancement with a speaker embedding; "3x faster than a baseline STFT-based model"; distilled students "2-4x faster than the teacher" | RQ1 | arXiv non-exclusive distribution licence | 2 April 2022 | angle 11 | no code; keeps the enrolled speaker; no absolute latency on the page. Sibling papers seen in results, not opened: arXiv 2009.04323 (VoiceFilter-Lite), 2110.09625 (pDCCRN)

L17. https://github.com/vb000/LookOnceToHear | Research code for "Look Once to Hear" (UW, CHI 2024): real-time enrolled-talker extraction on binaural headphones | RQ1, RQ3 | not seen (a LICENSE file exists; type not shown in the fetched text) | not seen ("10 Commits") | angle 12 | Python research code; enrols the OTHER talker, not the wearer

L18. https://arxiv.org/html/2405.06289v3 | The paper for L17 (Veluri, Itani, Chen, Yoshioka, Gollakota): "We process the input audio in chunks of 8 ms"; "can process 8 ms of audio chunks in 6.24 ms on an embedded CPU"; inference "5.47 ms on average" under ONNX Runtime; "a total end-to-end latency of 18.24 ms"; Orange Pi 5B; two mics, "one at each ear" | RQ1, RQ3 | CC BY-NC-SA 4.0 | v3 May 29, 2024 | angle 12 | binaural mics, not phone + headset; shows a causal speaker-conditioned model running in real time on an arm64 board

L19. https://pmc.ncbi.nlm.nih.gov/articles/PMC7398114 | Shankar, Küçük, Reddy, Bhat, Panahi (UT Dallas), "Influence of MVDR beamformer on a Speech Enhancement based Smartphone application for Hearing Aids", EMBC 2018: MVDR on the phone's two built-in mics (13 cm apart) ahead of a Log-MMSE gain; "The input data is acquired at 48 KHz sampling rate and a 10ms frame, with FFT size to be 512"; Google Pixel, Android 7.1 | RQ1, RQ2, RQ6 | not seen (PMC copyright notice only) | 2018 Jul | angle 14 | no end-to-end latency reported; noise estimate needs about 3 s after switching on; no code link on the page

L20. https://labs.utdallas.edu/ssprl/hearing-aid-project/userguides | UT Dallas SSPRL download page, code zips + PDF guides per module: "SE: MVDR Based Beamforming" (2018), two-mic DOA on Android (2018, 2019-2020), three-mic DOA on Android (2020-2021), acoustic feedback cancellation on Android (2018, 2019-2020), multi-channel / filter-bank / EQ compression on Android (2017, 2018). Page: "A password is NOT required to access these codes." | RQ1, RQ4, RQ5, RQ6 | not seen (no licence stated; warranty disclaimer only) | entries dated 2017 to 2020-2021 | angle 14 | NO LICENCE, so reuse cannot be assumed; the box.com zips were not opened; also of interest to SC-2 and SC-7. A sibling lab page says to email the PI for other code

L21. https://www.iks.rwth-aachen.de/publikationen/publications-detail//jeub12/ | Jeub, Herglotz, Nelke, Beaugeant, Vary, "Noise Reduction for Dual-Microphone Mobile Phones Exploiting Power Level Differences", ICASSP 2012 (NEC best paper award): a noise PSD estimator and a spectral weighting rule that both use the speech power level difference between the mics; recordings from a dual-mic mock-up phone on a dummy head | RQ1, RQ2 | not seen | 2012 (March) | angle 2 | PDF at https://www.iks.rwth-aachen.de/fileadmin/publications/jeub12.pdf was opened but its text was not readable by the fetch tool (a copy sits in the session tool-results folder); see patent L06

L22. https://patents.google.com/patent/US7853031 | Siemens / Sivantos patent "Hearing apparatus and a method for own-voice detection": compares an ear-canal mic level with external mics, ideally below 1 kHz; on detection the AGC is "frozen" or its transient time shortened | RQ1, RQ4 | patent; shown Active, adjusted expiration 2029-10-13 | priority 2005-07-11, granted 2010-12-14 | angle 13 | ACTIVE PATENT; states the mechanism behind the complaint (own voice drives the compressor down, the partner is then under-amplified)

L23. https://auditory.org/asamtgs/asa94aus/2pSP/2pSP6.html | Elko & Nguyen Pong, "A new adaptive differential microphone array" (ASA 128th meeting abstract): two omni elements form back-to-back cardioids; "By combining the weighted subtraction of these two outputs, any first-order array can be realized"; null constrained to an angular region; LMS / Newton / time-varying Wiener adaptation; real time on an AT&T DSP32C | RQ1 | not seen | 1994 Nov 28 - Dec 02 | angle 16 | abstract only; method needs two closely spaced matched mics, which a headset mic + phone mic is not. The 1995 WASPAA paper and US 5,473,701 were named in results, not opened

L24. https://www.iks.rwth-aachen.de/en/research-new/speech-audio-enhancement/natural-own-voice-by-active-occlusion-cancellation/ | RWTH IKS project page on Active Occlusion Cancellation: inner + outer mic drive the loudspeaker with a cancelling sound; "No additional hardware for ANC-ready headphones"; ported to ADI ADAU 1787; "Consumer listening test have proven a significant improvement of the own-voice perception" | RQ1 | not seen (page mentions a "Production ready Licensing Program in 2020", i.e. commercial) | demo at ISE, 11-14 Feb 2020 | angle 17 | needs an in-ear mic and a hardware-speed loop, out of reach of an Android app; no numbers on the page

L25. https://huggingface.co/datasets/Cnam-LMSSC/vibravox | Vibravox dataset: French speech recorded simultaneously on a headset microphone, forehead accelerometer, soft and rigid in-ear microphones, temple vibration pickup, throat microphone; 149 distinct speaker_id values shown in the viewer | RQ1, RQ7 | cc-by-4.0 | not seen | angle 20 | French only; the headset mic there is a reference mic on the head, not a wired-earphone inline mic; hours not shown on the page

L26. https://github.com/PICTEC/DASH | "MVDR beamforming with estimation of direction of incidence via main eigenvector of the speech covariance matrix" plus a real-time capture / processing framework and LSTM mask training; an `embedded-world` branch | RQ1, RQ2 | MIT | not seen ("221 Commits") | angle 8 | appears to be Python (python3.6 commands); not a C++ library

L27. https://vocal.com/beamforming-2/multi-mic-audio-signal-processing/nullforming-for-noise-cancellation/ | Vendor explainer on reference-based dual-mic noise cancelling: the reference must correlate with the noise and hold little wanted speech "to prevent self-cancellation of the desired speech, and divergence of adaptive filter"; when both mics hear the same speech, a beam + a null are used to make the reference (GSC analogy) | RQ1 | not seen (commercial vendor page, footer "© 2026 VOCAL Technologies INC") | not seen | angle 21 | marketing page, no code, no numbers. Useful because it states the failure mode of the headset-mic-as-reference idea in reverse: in our case the "reference" is the wearer's voice and the thing to keep is the room

L28. https://github.com/markostam/active-noise-cancellation | Graduate project: LMS, FxLMS, NLMS, FxNLMS, FuNLMS in "Matlab, VST and C" | RQ1, RQ5 | not seen | not seen ("26 Commits") | angle 22 | NO LICENCE shown; built for loudspeaker ANC, not a reference-mic speech canceller; README says FuNLMS convergence is "not gaurunteed". The GitHub topic page https://github.com/topics/nlms was also opened: 14 repos, none labelled C or C++, no licences shown

L29. https://hearingreview.com/hearing-loss/patient-care/hearing-fittings/closing-open-fitting-effective-method-optimize-speech-understanding | Froehlich & Littmann, "Closing the Open Fitting: An Effective Method to Optimize Speech Understanding": closed coupling gave "the mean SNR additional benefit ... 3 dB, and as much as 5 dB for some participants"; open-fit "average directivity index (DI) was only around 2.0 dB" vs over 4 dB closed; argues own-voice processing lets a closed fit be used | RQ1, RQ4 | not seen | March 21, 2019 | angle 13 | manufacturer-authored (Signia); n=20

L30. https://hearingreview.com/hearing-products/hearing-aids/bte/reducing-hearing-aid-delay-for-optimal-sound-quality-a-new-paradigm-in-processing | Balling, Townend, Stiefenhofer, Switalski, "Reducing Hearing Aid Delay for Optimal Sound Quality": "The typical delays for premium hearing aids are around 5 to 8 msec"; "even a delay of around 2 msec results in clear comb-filtering" in open fits; cites Stone & Moore's five-part "Tolerable Hearing Aid Delays" series and says Stone et al. 2008 "indicated that delays may need to be less than 5 or 6 msec to be acceptable"; Dillon: "delays below 10 msec are probably acceptable" | RQ3, RQ1 | not seen | April 23, 2020 | angle 18 | manufacturer-authored (Widex); own-voice results not reported separately; primary Stone & Moore papers not opened

L31. https://arxiv.org/abs/2409.18239v1 | Dementyev, Reddy, Wisdom, Chatlani, Hershey, Lyon, "Towards sub-millisecond latency real-time speech enhancement models on hearables": sample-by-sample minimum-phase FIR whose taps come from a small LSTM; "mean algorithmic latency of 0.32 ms to 1.25 ms"; "mean end-to-end latency of 3.35 ms"; 388 MIPS on a low-power DSP; 644k parameters; single mic | RQ2, RQ3 | arXiv non-exclusive distribution licence | 26 Sep 2024 (v2 7 Mar 2025) | angle 5 follow-up | no code; denoiser rather than own-voice method (belongs mostly to SC-1); the filter-predicted-by-network structure is the low-delay design to note

L32. https://patents.google.com/patent/US12531079B2/en | Meta patent "Own-voice suppression in wearables" (Donley, Tourbabin): mic array; separate covariance statistics for noise and for the user's voice; two spatial filters, a milder one on the first own-voice frames and a second giving "greater (e.g., maximal) suppression of the user's own voice"; avoids systems that "forget" the voice during pauses | RQ1 | patent; shown Active, adjusted expiration 2044-06-29 | priority 2023-03-27, granted 2026-01-20 | angles 3 and 5 | ACTIVE, recent patent on exactly this goal with a mic array; any covariance-based own-voice null needs a freedom-to-operate look

L33. https://developer.android.com/media/platform/sharing-audio-input | CORRECTION / NOTE for registered S32: the page covers apps competing with each other ("Two ordinary apps can never capture audio at the same time"; VOICE_COMMUNICATION and CAMCORDER are privacy-sensitive; `isClientSilenced()`), and does NOT say whether one app can capture from two input devices at once | RQ6 | not seen | "Last updated 2026-10-01 UTC." | angle 19 | the two-device same-app question stays open; it decides whether the headset-mic + phone-mic idea is possible at all and needs a device test or the AudioRecord / AAudio device-routing docs (SC-3)

### Opened but not reportable as leads (for the next scout)
- https://pmc.ncbi.nlm.nih.gov/articles/PMC3246289 (Yousefian & Loizou, coherence-function dual-mic enhancement): reCAPTCHA wall, not bypassed. Mirror https://ecs.utdallas.edu/loizou/cimplants/pubs/dual_mic_coherence.pdf: certificate error.
- https://acta-acustica.edpsciences.org/articles/aacus/full_html/2025/01/aacus250041/aacus250041.html and .../2024/01/aacus240048/aacus240048.html (own-voice occlusion and own-voice transfer-path modelling, open access per search results): HTTP 403.
- https://journals.sagepub.com/doi/abs/10.1177/23312165241298613 (Trends in Hearing, delay 0.5 / 5 / 10 ms vs own voice, per search snippet): HTTP 403.
- https://sonicfield.org/library/a-model-of-own-voice-perception-with-hearing-aid-usage (Stenfelt & Reinfeldt model): HTTP 410.
- https://asap.ite.tul.cz/wp-content/uploads/sites/3/2016/04/icassp2013ZK.pdf (Koldovský, Tichavský: bank of pre-measured target-cancellation filters for dual-mic phones), https://www2.spsc.tugraz.at/people/franklyn/ICASSP97/pdf/author/ic970223.pdf (Elko 1997), https://canadianaudiologist.ca/hearing-aid-delay-feature/?output=pdf: PDFs downloaded but text not readable by the fetch tool. Copies are in `C:\Users\DELL\.claude\projects\D--Ashok-olama-projects-hearing\c3a0850e-30cd-4f05-a060-6d58565a7e94\tool-results\` and can be read with a PDF text extractor.
- https://github.com/audiobucket/beamforming: 404.
- https://github.com/xiph/speexdsp (S15): opened, but the fetch showed neither licence name nor commit date, so no correction to offer.

## 4. Angles for the next round
1. The exact pair (wired inline mic + phone mic) under the domain's own words: "near-end speech cancellation", "self-voice", "sidetone cancellation", "talker's own speech removal in remote microphone / FM systems", "body-worn remote microphone own voice", and conference-system "local talker suppression".
2. Remote-microphone / streamer hearing-aid literature, where a far device streams back to the wearer. L01 is framed exactly this way; follow its reference list and who cites it.
3. Primary papers behind the trade articles: Stone & Moore "Tolerable hearing aid delays" I-V; Laugesen et al. on own-voice level and the Own Voice Qualities questionnaire; Signia OVP technical papers (Høydal).
4. Read the blocked open-access items by another route (publisher PDF, DOI resolver, arXiv mirror): Yousefian & Loizou coherence; the two Acta Acustica papers; Koldovský target-cancellation filters; the jeub12 PDF text.
5. Code hunt on GitHub by method name rather than by task: "relative transfer function estimation", "GSC blocking matrix", "dual-channel VAD level difference", "coherent-to-diffuse ratio" (the FAU CDR code was named in results, not opened), "speaker-conditioned" + "onnx" + "streaming".
6. Own-voice detection as a single-mic problem: speaker verification on-device (small d-vector / ECAPA models with an arm64 path), since enrolment-based gating of the compressor needs no second mic. sherpa-onnx (S13) speaker-ID models are an obvious first check.
7. Compressor behaviour on own voice: "own voice" + WDRC time constants, level-dependent gain rules, and whether any open hearing-aid platform (openMHA, Tympan, OSP) exposes an own-voice gain offset.
8. Hand to SC-3: can one Android app hold two input streams on different devices (wired headset mic and built-in mic) at 48 kHz in Oboe, and how far apart are their clocks. Without that, sub-category 5 is moot.
9. Patents as a map, not as code: the Starkey (L13 family), Sivantos (L22), Intel (L06) and Meta (L32) families are all shown active; role 03 should flag that a freedom-to-operate question exists before any of these methods is built.
