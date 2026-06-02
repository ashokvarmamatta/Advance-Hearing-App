# Academic Papers — Annotated Bibliography

For a smartphone hearing-assistance app: capture mic → suppress noise → amplify/clarify speech → play to headphones with minimal latency.

## 1. Smartphone / Mobile Hearing Aid & PSAP research
- **Feasibility of a Smartphone-Based Hearing Aid App (multicenter RCT, 2023)** — https://pmc.ncbi.nlm.nih.gov/articles/PMC10578122/ — first RCT of an Android hearing-aid app vs conventional aid on users' own phones; validates the category, flags hardware-dependent performance.
- **Smartphone-bundled earphones as PSAPs (iScience 2022)** — https://www.sciencedirect.com/science/article/pii/S2589004222017084 · https://pmc.ncbi.nlm.nih.gov/articles/PMC9801236/ — AirPods Pro met 4/5 PSAP standards, matched hearing aids in quiet but **not in noise**. Noise is the hard problem.
- **MRC usability of smartphone-connected listening devices (2019)** — https://pmc.ncbi.nlm.nih.gov/articles/PMC6437711/ — "app + wireless earphones" scored **lowest** on usability (Mdn 40) vs made-for-smartphone aids (72.6). UX/pairing friction is a real risk.
- **Hearing aid vs PSAP vs wearable AR device (2021)** — https://pmc.ncbi.nlm.nih.gov/articles/PMC8373828/ — positions PSAPs relative to medical aids; pick target users (mild–moderate loss).
- **PSAP vs basic hearing aid for speech intelligibility, mild-moderate SNHL (2020)** — https://pmc.ncbi.nlm.nih.gov/articles/PMC7141988/ — a good PSAP can rival a basic aid; concept is clinically defensible.

## 2. Real-time single-channel speech enhancement
- **RNNoise — Hybrid DSP/DL real-time full-band SE (Valin, 2017/18)** — https://arxiv.org/abs/1709.08243 · code https://github.com/xiph/rnnoise · demo https://jmvalin.ca/demo/rnnoise/ — tiny RNN estimates band gains + DSP pitch filter; real-time 48 kHz on low-power CPU. The canonical tiny baseline.
- **DTLN — Dual-signal transformation LSTM (Westhausen, Interspeech 2020)** — https://arxiv.org/pdf/2005.07551 — <1M params, true frame-in/out real-time. Great small low-latency reference.
- **Supervised speech separation: an overview (Wang & Chen, IEEE TASLP 2018)** — https://ieeexplore.ieee.org/document/8369155/ · https://arxiv.org/abs/1708.07524 — the definitive DNN SE survey (training targets, masks vs mapping). Best orientation doc.
- **TasNet — time-domain real-time separation (Luo & Mesgarani 2017)** — https://arxiv.org/abs/1711.00541 — waveform-domain, motivated by low-power hearables (no spectrogram latency).
- **Conv-TasNet (2019)** — https://arxiv.org/abs/1809.07454 — causal variant reaches strong separation at ≤2 ms latency. Key causal low-latency reference.
- **DBNet — dual spectrum+waveform branch (2021)** — https://arxiv.org/pdf/2105.02436 — top-8 INTERSPEECH 2021 DNS real-time track.

## 3. Low-complexity / on-device DNN enhancement (phone feasibility)
- **DeepFilterNet (ICASSP 2022)** — https://arxiv.org/abs/2110.05588 · code https://github.com/Rikorose/DeepFilterNet — two-stage ERB gains + deep filtering, separable convs, 48 kHz full-band. Leading practical on-device target.
- **DeepFilterNet2/3 — perceptually motivated real-time (2023)** — https://arxiv.org/pdf/2305.08227 — DF3 ≈2.3M params, low processing time. Current SOTA for "real-time on modest HW."
- **Ultra-low-complexity DL noise suppression (2023)** — https://arxiv.org/abs/2312.08132 — channelwise reorientation + modified power-law compression; fits a phone CPU/DSP.
- **Towards efficient models for real-time DNS (2021)** — https://arxiv.org/pdf/2101.09249 — how to shrink DNS (params/MACs/memory) while keeping quality.
- **Compact DNNs for real-time SE on resource-limited devices (Speech Comm 2023)** — https://www.sciencedirect.com/science/article/abs/pii/S0167639323001425 — compact-architecture comparison for low-power devices.
- **Reverse attention lightweight SE for edge (2025)** — https://arxiv.org/pdf/2509.16705 — current-gen edge option.
- **Real-time SE for dual-microphone phones (Tan et al., IEEE TASLP 2021)** — https://ieeexplore.ieee.org/document/9437806/ · https://pmc.ncbi.nlm.nih.gov/articles/PMC8224499/ — dual-channel complex spectral mapping + pruning. Relevant if we use the phone's two mics.
- **PLDNet — handheld dual-mic SE (2024)** — https://arxiv.org/pdf/2406.03899 — DSP phase-level-difference cues + tiny attention U-Net, >90% compute cut. Template for an ultra-light hybrid dual-mic enhancer.

## 4. Wide Dynamic Range Compression (WDRC) & fitting
- **NAL-NL2 prescription procedure (Keidser, Dillon et al., 2011)** — https://www.mdpi.com/2039-4349/1/1/e24 · PDF https://www.researchgate.net/publication/269756561 — the reference WDRC gain-prescription formula (intelligibility + loudness models → freq/level-dependent gain). Implement this to turn an audiogram into per-band gain/compression.
- **What's new about NAL-NL2** — https://hearingreview.com/practice-building/practice-management/whats-new-about-nal-nl2 — engineering explainer (more low/high gain, less mid).
- **Siemens Expert Series: NAL-NL2 vs DSL** — https://www.audiologyonline.com/articles/siemens-expert-series-nal-nl2-11355 — choosing prescription rationale & compression ratios.
- **Fitting Formula (Starkey Inspire help)** — https://www.starkeyhearingtechnologies.com/inspirehelp/aah/Fitting/Fitting_Formula.htm — expected gain shapes/compression behavior.

## 5. Intelligibility metrics (STOI/ESTOI/PESQ) & enhancement
- **STOI (Taal et al., IEEE TASLP 2011)** — https://ieeexplore.ieee.org/document/5495701/ · PDF https://sps.ewi.tudelft.nl/pubs/Taal2011_1.pdf — standard objective intelligibility metric (training/eval target).
- **ESTOI (Jensen & Taal, 2016)** — impl https://lightning.ai/docs/torchmetrics/stable/audio/short_time_objective_intelligibility.html — handles modulated/fluctuating noise (most real environments).
- **Evaluation of intrusive intelligibility metrics** — https://arxiv.org/pdf/1708.06027 — benchmarks STOI/ESTOI vs subjective data; failure modes.
- **Deficiency of intelligibility metrics as proxies (2023)** — https://www.sciencedirect.com/science/article/pii/S016763932300050X — don't over-optimize a metric.
- **Non-intrusive quality/intelligibility (CNN-LSTM, Andersen 2020)** — https://pubs.aip.org/asa/jasa/article/148/5/3348/631860/ — reference-free monitoring (live apps have no clean reference). *(PESQ = ITU-T P.862; DNS community prefers non-intrusive DNSMOS.)*
- **Near-end listening enhancement (Sauert & Vary, ICASSP 2006)** — https://ieeexplore.ieee.org/document/1660065/ — when noise hits the ear directly, pre-shape the clean speech to boost intelligibility.
- **SSDRC (Zorilă & Stylianou, Interspeech 2017)** — https://www.isca-archive.org/interspeech_2017/zorila17_interspeech.html — spectral shaping + DRC; cheap, well-established clarity booster. Shippable.
- **End-to-end neural near-end modification (IEEE TASLP 2021)** — https://ieeexplore.ieee.org/document/9611022/ — learned clarity-enhancement.
- **Multi-metric GAN for near-end intelligibility** — https://arxiv.org/pdf/2104.08499 — joint perceptual/intelligibility optimization.

## 6. Low-latency constraints for live hearing
- **Tolerable hearing-aid delays V: open-canal (Stone & Moore, 2008)** — https://pubmed.ncbi.nlm.nih.gov/18469715/ — scientific basis for single-digit-ms latency (comb-filter/own-voice).
- **Hearing-aid delay in open-fit, preferred quality (Hoffmann, JASA EL 2022)** — https://pubs.aip.org/asa/jel/article/2/10/104803/2845260/ — modern preferred-delay limits.
- **Coloration-pitch discrimination, open-fit delay (Int J Audiol 2022)** — https://www.tandfonline.com/doi/full/10.1080/14992027.2022.2049380 — even ~2 ms delay → audible coloration with leakage → informs open vs closed earphone choice.
- **Individual prefs for processing delay (2024)** — https://pmc.ncbi.nlm.nih.gov/articles/PMC11638989/ — own-voice disturbance: none@2 ms, slight@4 ms, worse@10 ms.
- **Milliseconds Matter (HearingAcademy)** — https://hearingacademy.org/articles/hearing-aid-latency/ — budget: <5–8 ms transparent; 10–20 ms coloration; >20–30 ms echo.
- **Acceptable processing delay in digital hearing aids (Hearing Review)** — https://hearingreview.com/practice-building/practice-management/acceptable-processing-delay-in-digital-hearing-aids — typical DSP delay 5–8 ms, <10 ms accepted.

## Cross-cutting / benchmarks & hearing-aid DNN
- **INTERSPEECH 2021 DNS Challenge (Reddy et al.)** — https://arxiv.org/abs/2101.01902 — standard real-time DNS benchmark, datasets (760+ hrs, 118k+ RIRs), **DNSMOS** + ITU-T P.835. Go-to for training data + eval protocol.
- **Restoring intelligibility for HA users with deep learning (Healy et al., Sci Reports 2023)** — https://www.nature.com/articles/s41598-023-29871-8 · https://arxiv.org/pdf/2206.11567 — large intelligibility gains from DNN enhancement; causal real-time variants retain benefit. Evidence DNN NR genuinely helps target users.
- **Real-time multichannel deep SE in hearing aids — GCFSnet (Westhausen, 2024)** — https://arxiv.org/html/2405.01967v1 — low-latency, small-footprint recurrent net for HAs; monaural vs binaural trade-offs. Closest published analog.
- **Effects of low-latency DL noise reduction on intelligibility, NH/HI/CI (Frontiers 2025)** — https://www.frontiersin.org/journals/audiology-and-otology/articles/10.3389/fauot.2025.1746635/full — ties low latency + DNN NR together across listener types.
- **Objective eval of a DNN NR algorithm under diverse fittings (2025)** — https://pmc.ncbi.nlm.nih.gov/articles/PMC12647563/ — robustness when combining NR + WDRC.

## Design takeaways
- **Latency is the binding constraint** → aim <5–8 ms; favor causal/frame-by-frame models; rules out standard Bluetooth for "live."
- **Pipeline:** denoise → speech clarification/NELE → WDRC per audiogram (NAL-NL2). Validate with **STOI/ESTOI + DNSMOS**.
- **Model choice for a phone:** start RNNoise; step up to DTLN/DeepFilterNet3; consider dual-mic (Tan, PLDNet).
- **Manage expectations:** phone solutions match aids in quiet, struggle in noise, rank low on usability → noise robustness + UX are the differentiators.
