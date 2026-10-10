# ROLES — hearing-audio (concept copies)

`../AGENT-CONTRACT.md` is read before this file. Every role here is a copy of a generic
role (first lines name the parent) plus a `## Concept specifics — hearing-audio` section.

| # | File | Role | Answers |
|---|---|---|---|
| M2 | `M2-harness-keeper.md` | Harness Keeper | pause / resume / checkpoints |
| M3 | `M3-improver.md` | Improver | failure -> lesson -> role edit -> CHANGELOG |
| M4 | `M4-register-keeper.md` | Register Keeper | how answers are shaped for the reader |
| 01 | `01-intake-scoper.md` | Intake & Scoper | what exactly is researched; asks Q-01..Q-06 |
| 02 | `02-source-scout.md` | Source Scout | where to get it (7 scout categories) |
| 03 | `03-source-registrar.md` | Source Registrar | which sources, tiered, licence recorded |
| 04 | `04-acquisition-engineer.md` | Acquisition Engineer | full clones, papers, harness runs |
| 05 | `05-extractor-normalizer.md` | Extractor | `methods.csv` schema |
| 06 | `06-analyst.md` | Analyst | per-RQ comparison |
| 07 | `07-verifier.md` | Verifier | ledger + `scripts/ledger_gate.py` |
| 08 | `08-curator.md` | Curator | indexes |
| 09 | `09-synthesizer.md` | Synthesizer | layered reports |
| 10 | `10-explainer.md` | Explainer | plain words, README vs reality |
| A1 | `A1-hearing-dsp-engineer.md` | Hearing DSP Engineer | the signal chain: gain, compression, limiting, delay |
| A2 | `A2-noise-reduction-engineer.md` | Noise Reduction Engineer | denoiser, gate, echo / feedback, own voice |

Invoke: "Act as `roles/02-source-scout.md` on `D:\Ashok\olama\projects\hearing\research`,
charter is `CHARTER.md`, deliverable is `sources/SCOUT-ROUND-1-<category>.md`."

Order for this concept: 01 (ask the six questions) -> 02 (scouts, with the user's number)
-> 03 -> user sign-off on the registry -> 04 -> 05 -> A2 + A1 + 06 -> 07 -> 08 -> 09.
