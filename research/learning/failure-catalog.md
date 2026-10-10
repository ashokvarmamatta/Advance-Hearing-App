# Failure catalog — hearing-audio (M3 protocol)

Format: what happened · why · what caught it · the edit that prevents it.

## F-001 — a source patch written as a shell heredoc failed whole (2026-10-10)
- What: the script that rewired the audio engine was passed to Python through a quoted
  shell heredoc. The shell stopped with `unexpected EOF while looking for matching` a
  single quote, and nothing was applied.
- Why: the script contained apostrophes inside C++ comments; the library already warns
  about this (its rule 9b) but the library had not been read yet when the patch was written.
- Caught by: the non-zero exit code; no partial edit reached the files.
- Edit: rule 11 in this concept's `CLAUDE.md` ("Long documents are written with a
  file-write tool, never a shell heredoc"); the patch was redone as a script file.
  CHANGELOG line added.

## F-002 — a first-run PASS was not trusted until it had a negative control (2026-10-10)
- What: `scripts/ledger_gate.py` reported 0 failures on its first run.
- Why it is logged: in this library a gate that passes first time is as likely to be
  checking nothing as to be right.
- Caught by: corrupting one quote on purpose (`0.020f` to `0.025f` in row C5); the gate
  reported `FAIL C5`, and the ledger was restored.
- Edit: the negative control is written into `roles/07-verifier.md` (concept specifics).

## F-003 - the quote gate skipped every harness level line (2026-10-10)
- What: `scripts/ledger_gate.py` only checked quotes containing code punctuation. The level
  lines copied from harness output (rows C7, C17) contain none, so they were counted as
  "bare names" and never compared with the results file.
- Caught by: adding 5 quotes in rows C17 and C18 raised "quotes checked" by 2, not 5.
- Edit: quotes containing a double space (the harness column layout) are now checked too;
  the script also reads any `data/...txt` file named in the Source(s) cell. Re-run printed
  the new count. CHANGELOG line added.
- Recurred the same day: a prose quote from the CDD (row C13) was skipped for the same
  reason. The rule is now "any backticked evidence of 30 or more characters is a quote".

## F-004 - a live test on the phone speaker produced a painful feedback burst (2026-10-10)
- What: the main session started the app's stream over adb with no earphones connected.
  The app raised the media volume from the user's minimum to 12 of 15, the microphone
  stream failed to open (`Error opening input stream: ErrorInternal`), and the app fell
  back to its Kotlin engine, a raw microphone-to-output loop. The user reported a very loud
  sound and unplugged the phone. The log that would show why the input open failed was
  lost with the connection.
- Why: the risk was known before the tap (the volume raise is in `startStreaming`); the
  plan relied on setting the volume to 0 in the same shell command, which ran BEFORE the
  app raised it. A mitigation that depends on timing is not a mitigation.
- Edits (app): no automatic volume change; the Kotlin fallback engine is no longer started;
  monitor output is muted whenever the route is the phone speaker or earpiece or no output;
  the input open now steps down through five safer requests and logs each result.
- Edits (process): `roles/A1-hearing-dsp-engineer.md` gains a gate: no live stream on a
  device unless its output is muted or the user has said earphones are on; measurement runs
  record with the output muted. CHANGELOG line added.
- Still unknown: the cause of `ErrorInternal`. Suspect, not shown: pinning the built-in
  microphone by device id, which this session made the default.
