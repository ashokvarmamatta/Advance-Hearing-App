# FINDINGS — first live runs on the phone (2026-10-10)

Written by: roles `A1-hearing-dsp-engineer` and `A2-noise-reduction-engineer`.
Inputs: the app running on the phone `2311DRK48I` over adb with no earphones attached;
`data/raw/A05-live-office-muted/` (a 31 s recording session, output muted) and
`data/raw/A06-input-config-matrix/` (twelve 7 s runs, output muted). Ledger rows C22-C27.

## L1. The noise-removal model is too slow for the audio thread: half the audio was lost [C22, C23, C24]
With noise suppression on, the audio callback spent 87.4 % of real time working, its
slowest single call took 23.06 ms, and 337 of 900 callbacks took longer than the audio
they carried. The engine received 23,693 input frames per second instead of 48,000 and
the output underran 254 times in 7 s. A recording session that lasted 31 s (log
timestamps 13:52:32 to 13:53:04) produced 15.73 s of audio.

With the denoiser bypassed and everything else unchanged: 2.5 % of real time, slowest
callback 0.65 ms, 45,127 input frames per second, 1 output underrun.

So the chopped, noisy sound is not a tuning problem. Whenever noise suppression is on,
about half of every second of sound never reaches the ear, and the gaps are filled with
silence. The same model took about 17 % of real time in the offline harness on the same
phone (11.8 s of audio in 2.01 s), so the model is not too heavy for the phone; it is too
heavy for the thread and core the audio callback runs on.

None of the eight microphone configurations tried (performance mode x input preset)
changed this [C24]: the loss follows the denoiser, not the capture path.

Change made: the denoiser now runs on its own worker thread, pinned to the fastest cores;
the audio callback only moves samples. If the worker is late, that stretch is played
un-denoised instead of being dropped. Cost: the noise-suppression path is 1920 samples
(40 ms) long instead of 1439.
**Status: built, unit tests pass, NOT yet run on the phone** — the phone was unplugged
before the check could run. Until it is measured this is a change, not a fix.

## L2. The microphone stream refused a pinned device id [C25]
Opening the input with device id 23 failed twice with `ErrorInternal`; the same request
with no device id succeeded and reported device 17. Port 17 is the bottom built-in
microphone in the phone's audio policy dump. Port 23 there is `Echo Ref In` [inferred:
that the id the app pinned is that port; the app did not log where 23 came from].
In v1.4.0 as first installed this failure sent the app to its Kotlin fallback engine.

Change made: the input open steps down through five requests and logs each; the fallback
engine is no longer started. Not yet fixed: why the app chose 23. Suspect: this session's
new default "phone microphone only" combined with `builtInMicId()` picking the first
built-in-type device.

## L3. The app could hurt the user [C26]
The first live run was started by the main session with the phone loudspeaker as output.
`startStreaming` raised the media volume from 0 to 12 of 15, L2 sent the app to the raw
fallback loop, and the user reported a painful burst. See `learning/failure-catalog.md`
F-004.

Changes made, all verified in the later runs by the volume reading 0 before and after and
the log line `No earphones connected: sound output is muted to prevent feedback.`:
the app never changes the volume; output is muted on the phone speaker, the earpiece, or
when either is pinned by hand; no fallback engine.

## L4. What the room recording shows [C27]
Raw microphone, office, nobody addressing the phone: RMS -42.0 dBFS, 20 ms frame levels
between -44.1 (10th percentile) and -38.4 dBFS (99th). Processed output RMS -34.4 dBFS.
Because of L1 these files contain only half the audio, so they are evidence for levels,
not for sound quality. The background level in this office is about 16 dB above the
-58 dBFS noise used in the synthetic scene; the thresholds in `speech_chain.h` have not
been re-checked against a room this loud.

## Not established
- Whether the worker-thread denoiser keeps up on this phone (misses per second).
- Whether a pinned built-in microphone can be opened at all on this phone, which matters
  as soon as a headset is plugged in.
- Anything about how the result sounds. Nobody has listened to v1.4.0.
