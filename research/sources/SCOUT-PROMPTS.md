# SCOUT PROMPTS - the exact subagent tasks prepared for round 1 (2026-10-10)

> Saved so any session, or any other AI, can run, refresh or extend this batch. One
> subagent per category; each returns ONE deliverable as its final reply, which the main
> session saves to the target file. Role: `roles/02-source-scout.md`. Shared rules:
> `sources/SCOUT-BRIEF.md`.

**Status: 7 prompts ready, 2 sent (SC-3, SC-4) on 2026-10-10.** The user said "ya send 2
scouts" and narrowed the focus to wired earphones and cancelling the wearer's own voice;
SC-3 and SC-4 were extended with one wired-headset paragraph each before sending (the
text below is what was sent). SC-1, SC-2, SC-5, SC-6, SC-7 are unsent.

## How to launch (any session)
1. Usage guard (`claude -p "/usage" --output-format text`); stop at >= 95 %.
2. Ask the user how many to send (total ready / proposed / usage %); wait for the number.
3. Record the batch and target filenames in `harness/STATE.md` "In flight" BEFORE launching.
4. Spawn one general-purpose agent per prompt below, text verbatim.
5. When a reply arrives, save it to its target file before doing anything else.
6. Resume after a stop = recover the CHECKPOINT blocks from the subagent transcript, save
   them, then re-run that prompt with "these leads are already found: <list>; add only new".

## Common preamble (prepended to every prompt)
> Read `D:\Ashok\olama\projects\hearing\research\sources\SCOUT-BRIEF.md` and
> `D:\Ashok\olama\projects\hearing\research\CHARTER.md` first and follow them exactly. Do
> not write any file. Emit `CHECKPOINT <n> - <HH:MM>` blocks every 3-5 leads; your final
> reply is the whole deliverable.

## Prompts (verbatim, one per target file)

### SC-1 real-time denoisers -> `sources/SCOUT-ROUND-1-SC1-denoisers.md`
Category: real-time speech denoising / speech enhancement CODE that could run on an arm64
Android phone inside an audio callback. Find repositories and model releases: recurrent
and convolutional denoisers, hybrid DSP+neural ones, and non-neural baselines (spectral
subtraction, Wiener, MMSE). For each lead also copy from the page, if shown: frame size,
look-ahead or stated latency, sample rate, model size, and whether a C/C++, ONNX or TFLite
inference path exists. Include forks or ports of RNNoise that change its delay or model.

### SC-2 hearing-aid DSP platforms -> `sources/SCOUT-ROUND-1-SC2-hearing-aid-dsp.md`
Category: open hearing-aid signal processing. Find software platforms and libraries that
implement wide dynamic range compression (single and multiband), prescription rules
(NAL-NL2, DSL and open alternatives), low-level expansion, and adaptive feedback
cancellation, plus university or NIH-funded open hearing-aid projects. Copy the licence
exactly as the repository states it.

### SC-3 Android platform contracts -> `sources/SCOUT-ROUND-1-SC3-android-audio.md`
Category: official Android and Oboe documentation and source. Find: the Android
Compatibility Definition section on audio recording (the exact text on capture level /
sensitivity for each audio source or input preset), Oboe and AAudio pages on low latency,
full-duplex streams, input presets, the UNPROCESSED source, ways to read more than one
built-in microphone (channel index masks, MicrophoneInfo), and Bluetooth LE Audio /
hearing-aid (ASHA) latency documentation. The listener uses WIRED earphones or a wired headset (3.5 mm or USB-C), not Bluetooth. A wired headset's inline microphone hangs near the wearer's mouth and the phone's own microphone points at the room, so that pair is a candidate two-microphone setup: look specifically for whether Android lets one app capture the wired-headset microphone and the built-in microphone AT THE SAME TIME (two AudioRecord or AAudio input streams on different devices, concurrent capture rules, setPreferredDevice / setDeviceId), and the documented latency of wired and USB audio output. For the CDD, quote the sentence about the level
a 1 kHz tone at 90 dB SPL must produce, with the URL and section number.

### SC-4 own voice and multiple microphones -> `sources/SCOUT-ROUND-1-SC4-own-voice.md`
Category: methods that tell the wearer's own voice from other talkers, or favour a talker
in front: own-voice detection in hearing aids, two-microphone power-level-difference,
differential and MVDR beamforming on phones, target-speaker extraction / personalised
speech enhancement that can REMOVE an enrolled voice. Papers and code both count. For
papers give the open-access URL if one exists. The listener uses WIRED earphones or a wired headset (3.5 mm or USB-C), not Bluetooth. A wired headset's inline microphone hangs near the wearer's mouth and the phone's own microphone points at the room, so that pair is a candidate two-microphone setup: look specifically for methods that use a close microphone as a reference to cancel or duck the wearer's own voice in the signal of a second, farther microphone (adaptive noise cancelling with a reference, own-voice detection from inter-microphone level difference, coherence-based gating), and anything on how hearing aids reduce the occlusion or own-voice loudness complaint.

### SC-5 papers, metrics, corpora -> `sources/SCOUT-ROUND-1-SC5-papers-metrics.md`
Category: (a) studies of how much processing delay a hearing-aid wearer tolerates on their
own voice, for open and closed fittings; (b) objective speech measures usable offline:
STOI / ESTOI, PESQ, DNSMOS, HASPI / HASQI, with code if available; (c) freely usable
speech and noise recordings for testing (babble, traffic, kitchen, TV). Prefer open-access
sources and give the licence of each corpus as shown.

### SC-6 shipped apps -> `sources/SCOUT-ROUND-1-SC6-apps.md`
Category: hearing-amplifier and conversation-boost apps and OS features on Android and
iOS. From official store listings and vendor help pages only, record: what the app says it
does, which earphones it supports, anything it states about latency, own voice, noise
reduction or two microphones, and whether source code is public. No APK downloads.

### SC-7 echo, feedback, howl -> `sources/SCOUT-ROUND-1-SC7-echo-feedback.md`
Category: code and papers for acoustic echo cancellation and adaptive feedback
cancellation / howling suppression usable when a microphone and a loudspeaker or earphone
are centimetres apart: NLMS and frequency-domain adaptive filters, frequency shifting,
notch-based howl detection, neural AEC with a stated low delay.

## Delta prompts used (if any)
None yet.

## Results (for the record)
None yet.
