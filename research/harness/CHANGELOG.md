# CHANGELOG — role edits (hearing-audio)

| Date | Role / file | Why | What changed |
|---|---|---|---|
| 2026-10-10 | all of `roles/01..10` | M1 founding | appended `## Concept specifics — hearing-audio` to each copy |
| 2026-10-10 | `roles/A1-hearing-dsp-engineer.md`, `roles/A2-noise-reduction-engineer.md` | D-004: the user asked for a sound engineer and a noise-cancellation engineer | new concept-specific roles |
| 2026-10-10 | `CLAUDE.md` rule 11 | F-001 heredoc failure | long files are written with a file-write tool |
| 2026-10-10 | `roles/07-verifier.md` | F-002 | negative control for `scripts/ledger_gate.py` written into the concept specifics |
| 2026-10-10 | `scripts/ledger_gate.py` (tool of role 07) | F-003: harness quotes were skipped | double-space quotes are checked; `data/*.txt` sources are read |
| 2026-10-10 | `roles/A1-hearing-dsp-engineer.md` | F-004: live test on the phone speaker hurt the user | new gate: no live stream unless output is muted or the user confirms earphones; never touch volume |
