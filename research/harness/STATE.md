# STATE — hearing-audio
> Resume = read harness/HARNESS.md -> this file -> do NEXT ACTION.

**Last updated:** 2026-10-10 14:10 IST (founding session, paused by the user: "commit and
push, will do remaining later")
**Phase:** P1 discover (2 of 7 scouts returned) + Phase A app audit and fixes. Paused.

## Done
- Gate A scaffold; roles 01-10, M2-M4 tailored; A1 and A2 added (`roles/00-INDEX.md`).
- Offline audit of v1.3.0: `analysis/FINDINGS-audit-v1.3.0.md` (comb filter in the
  denoiser mix, level thresholds above conversational speech, and six smaller defects).
- Live runs on the phone: `analysis/FINDINGS-live-test-2026-10-10.md`. Main result: with
  noise suppression on, the denoiser used 87.4 % of real time in the audio callback and
  half the audio was lost (ledger C22-C24).
- Ledger `analysis/VERIFICATION.md`; tally in `data/processed/ledger-tally.txt` (never typed
  by hand); gate `scripts/ledger_gate.py`.
- App changes on branch `fix/audio-audit-v1.4.0` (v1.4.0, code 7): delay-matched denoiser
  mix; speech chain in `app/src/main/cpp/dsp/speech_chain.h` (speech-driven gate, WDRC,
  own-voice ducker, instant-attack limiter); denoiser on a worker thread; input-open retry
  ladder; stream health stats; no volume changes; no fallback engine; output muted on the
  phone speaker / earpiece; "My own voice reduction" slider; corrected defaults; repaired
  `SettingsViewModelTest`. Build: assembleDebug OK, unit tests 8 of 8 (2 suites x 4).
- Harness and evidence: A01, A03 (offline), A02 (audio policy dump), A05 (room recording),
  A06 (twelve live runs), S31 (Android 16 CDD). `data/raw/` is git-ignored; MANIFEST.md in
  each folder carries hashes; small text results are copied to `data/processed/`.
- Charter: Q-01 answered (wired earphones; own-voice cancelling first).
- Scout batch 1 saved: `sources/SCOUT-ROUND-1-SC4-own-voice.md` (33 leads),
  `sources/SCOUT-ROUND-1-SC3-android-audio.md` (40 leads). Leads only.
- Concept registered in `research-roles/CLAUDE.md` and `research-roles/harness/STATE.md`.

## In flight
- Nothing is running.

## Not done / open — read this before trusting the app
- **The worker-thread denoiser has never run on the phone** (ledger C28). The phone was
  unplugged before the check. The build installed on the phone is an OLDER one from this
  session: output muting and no-volume-change are in it, the worker thread is not, so with
  noise suppression on it still loses half the audio.
- Why the app pinned input device id 23 (C25) is not found. Until it is, "phone microphone
  only" may fail to open once a headset is plugged in; the retry ladder then falls back to
  automatic routing, which would pick the headset microphone.
- Nobody has listened to v1.4.0. No test with wired earphones has been done.
- Thresholds in `speech_chain.h` were set on a synthetic scene with -58 dBFS noise; the
  office measured -42 dBFS RMS (C27, half-length recording).
- `sources/SCOUT-PROMPTS.md` does not yet hold the two extra paragraphs the sent prompts
  carried, and its Results section is empty. Role 03 has registered no scout lead.
- Q-02..Q-06 in `CHARTER.md`; SC-1, SC-2, SC-5, SC-6, SC-7 unsent.
- SELF-AUDIT.md does not exist; Gate D not attempted; no report written.
- `docs/learning/HANDOFF.md` still describes v1.3.0 (`README.md` was rewritten for v1.4.0 on 2026-10-15, see `readme-kit/`).
- Bench switches `debug.hark.inperf`, `debug.hark.inpreset`, `debug.hark.bypass` are in
  the engine; they do nothing unless set with `adb shell setprop`. Remove before a release.

## NEXT ACTION
1. Phone connected, user's go-ahead, output muted (no earphones) or earphones confirmed:
   install `app/build/outputs/apk/debug/app-debug.apk`, run a 7 s stream, read the
   `Stream stats` log line. Pass = inFrames near 48000/s, late callbacks 0,
   `denoiserMissedFrames` small. Then run the harness with `async=1` (tests/README.md) and
   check dry/wet lag is 0 at latency 1920.
2. Find where input device id 23 comes from: log id / type / address of every input device
   in `AudioEngine.builtInMicId()` and the stored `inputDeviceId` preference.
3. Then the user's own listening test with wired earphones, and role 03 on the scout files.
