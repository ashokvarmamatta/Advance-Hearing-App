# hearing-audio — research for the Advance Hearing app

What: a research operation, built from the `research-roles` library, that collects and
verifies what the app needs so a listener hears other people clearly: noise reduction,
own-voice handling, amplification, latency, microphone access, feedback control, metrics.

Why: the app's owner reported that speech from others was unclear, noisy and mixed with
their own voice.

Status (2026-10-10): the app has been audited and the defects found were fixed and
measured (`analysis/FINDINGS-audit-v1.3.0.md`). The research pipeline itself is scaffolded
and waiting for the user: six scoping questions (`CHARTER.md`) and a go-ahead for the
source scouts (`sources/SCOUT-PROMPTS.md`). Current checkpoint: `harness/STATE.md`.

Navigate: `CLAUDE.md` (rules and map) -> `harness/HARNESS.md` -> `harness/STATE.md`.
