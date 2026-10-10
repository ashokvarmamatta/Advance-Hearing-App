# DECISIONS — hearing-audio

| ID | Date | Decision | Why | Rejected |
|---|---|---|---|---|
| D-001 | 2026-10-10 | The concept folder lives inside the app repository at `research/`, not at `projects\<slug>` | The user's standing instruction is that generated files go in the current project folder; earlier concepts set the same precedent | A sibling folder `projects\hearing-audio` |
| D-002 | 2026-10-10 | Audit and fix the app BEFORE running the discovery pipeline | The user asked for that order ("before after auditing if u know or found issues fix them too") | Research first, change code later |
| D-003 | 2026-10-10 | Audio claims are made only from an offline harness that runs the app's real DSP code on the phone | An AI cannot listen; the previous sessions tuned by description and shipped a comb filter and thresholds 20 dB too high | Tuning from the earlier research notes |
| D-004 | 2026-10-10 | Two specialist roles were added (A1 hearing DSP engineer, A2 noise reduction engineer) | The user asked for a professional sound engineer and a noise-cancellation engineer to do the audit | Using generic role 06 alone |
| D-005 | 2026-10-10 | Source leads recalled from memory are registered only as `lead`, with no version, date or licence | Contract forbidden moves 1 and 2 | Filling registry fields from memory |
| D-006 | 2026-10-10 | No scout subagents were launched in the founding session | Library rules: usage guard first, then the user names how many | Launching the 7 scouts unasked |
| D-007 | 2026-10-10 | `research/data/raw/` is git-ignored; hashes live in MANIFEST.md | Raw audio and future clones do not belong in the app's history | Committing raw data |
| D-008 | 2026-10-10 | The app's shipped-code licence constraint is taken as "permissive only" until Q-05 is answered | `docs/ROADMAP.md` states it (ledger C16) | Assuming GPL is acceptable |
