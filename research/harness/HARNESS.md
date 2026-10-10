# hearing-audio — Harness (READ THIS FIRST)

> Entry point for any session, any machine, any AI. Nothing lives in global memory:
> everything is in this folder. Read `../AGENT-CONTRACT.md` (one level up from here, in the
> concept root), this file, then `STATE.md`, then only what the next action needs.

## Purpose
Research operation for the Advance Hearing Android app: collect, verify and compare the
audio methods the app needs (see `../CHARTER.md`). The app code lives in the same git
repository, outside this folder.

## Session protocol
1. Read this file.
2. Read `STATE.md`: done / in flight / NEXT ACTION.
3. Work in small units. After EACH unit update `STATE.md`.
4. Any claim headed for a report gets its row in `../analysis/VERIFICATION.md` first; then
   run `python research/scripts/ledger_gate.py` from the repository root.
5. A failure anywhere: `../roles/M3-improver.md` now (catalog entry, role edit, CHANGELOG line).
6. Ending, or the user says "pause": stop subagents first, checkpoint, stop.

## Invariants
- `STATE.md` always ends with one exact, executable NEXT ACTION.
- Every document says which role wrote it and from which inputs.
- Facts carry [confirmed] (source) or [inferred] (reasoning).
- Audio claims are harness numbers, never listening impressions.
- No subagent batch without the user's number (see `../CLAUDE.md` rules 7-10).

## The measuring instrument
`app/src/main/cpp/tests/` in the repository: `dsp_offline_test.cpp` (the app's own enhancer
and speech chain run over a WAV), `dsp_check.py` (scene builder and measurements),
`README.md` (how to build with the NDK and run on a phone over adb).

## Files here
`STATE.md` checkpoint · `PHASES.md` phase gates · `DECISIONS.md` dated decisions ·
`CHANGELOG.md` every role edit.
