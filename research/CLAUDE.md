# hearing-audio — research concept for the Advance Hearing app

> READ FIRST, any model: `AGENT-CONTRACT.md` (in this folder), then
> `harness/HARNESS.md`, then `harness/STATE.md`, then do the NEXT ACTION.
> If the contract conflicts with anything here, the contract wins.

## Concept in one line
Find and verify everything the Advance Hearing Android app needs so that a listener hears
OTHER people clearly through earphones: noise reduction, own-voice handling, amplification
(WDRC), latency, microphone access, feedback/echo control, and how to measure all of it.

The subject app is the repository this folder sits in (`../app/`). This folder is the
research operation; the app code is edited separately and every app change that came out of
a finding is listed in `analysis/FINDINGS-audit-v1.3.0.md`.

## Triggers
- "pause" -> stop subagents first, then checkpoint `harness/STATE.md` (done / in flight /
  NEXT ACTION) per `roles/M2-harness-keeper.md`.
- "resume" / "continue" -> `harness/HARNESS.md` -> `harness/STATE.md` -> NEXT ACTION.
- "run <role>" -> act as `roles/<file>` with the inputs named in that role.
- "improve roles" or ANY failure -> `roles/M3-improver.md`: entry in
  `learning/failure-catalog.md`, edit the role that failed, line in `harness/CHANGELOG.md`.
- "explain it simply" -> `roles/10-explainer.md` (needs role 07 done).

## Hard rules
1. Everything lives in this folder. No global memory. A fact that exists only in a context
   window does not exist.
2. Pause/resume any second: small units, `harness/STATE.md` never more than one unit stale.
3. Evidence tags on every fact: **[confirmed]** (named source) or **[inferred]** (from what).
   Every claim that reaches a report has a row in `analysis/VERIFICATION.md`.
4. Numbers come from a command or a measurement run this session, pasted beside the number.
   Audio claims come from the harness (`../app/src/main/cpp/tests/`), not from listening
   impressions an AI cannot have.
5. Politeness: official APIs / git clone / bulk files first; scraping is last, throttled
   >= 2 s, robots.txt respected. No login-wall or CAPTCHA bypass.
6. Raw data is sacred: `data/raw/<source-id>/` is never edited; each has a `MANIFEST.md`.
   Clones are full (never `--depth 1`) with `core.longpaths=true`.
7. Usage guard: before any subagent batch check plan usage
   (`claude -p "/usage" --output-format text`); at >= 95 % of the 5-hour window, stop.
8. Ask before every subagent batch: say how many prompts are ready, how many are proposed
   now and the usage figure, then wait. Default when the user says "go" with no number = 1.
9. Subagents cannot write report files (the Write tool refuses them). They emit
   `CHECKPOINT <n> - <HH:MM>` text blocks every 3-5 findings and their final reply is the
   whole deliverable; the main session saves that reply to its target file before doing
   anything else. Never tell a subagent to write its deliverable to disk.
10. Every subagent prompt is saved verbatim in this folder the session it is used
    (`sources/SCOUT-PROMPTS.md`, `<stage>-PROMPTS.md`).
11. Long documents are written with a file-write tool, never a shell heredoc (F-001).
12. Licences matter here: the app ships closed, so GPL / AGPL code is reference-only.
    Record the licence of every source at registration.

## Folder map
| Path | What |
|---|---|
| `AGENT-CONTRACT.md` | The gates every role is measured against (copied from the library) |
| `CHARTER.md` | The user's ask, the research questions, open questions |
| `harness/` | HARNESS (entry), STATE (checkpoint), PHASES, DECISIONS, CHANGELOG |
| `roles/` | Tailored copies of roles 01-10 and M2-M4, each naming its generic parent |
| `sources/` | SOURCES.md registry, SCOUT-BRIEF.md, SCOUT-PROMPTS.md, scout round files |
| `data/raw/` | As-received artefacts, one folder per source id, each with MANIFEST.md |
| `data/processed/` | Normalised tables and harness result files |
| `analysis/` | FINDINGS-*.md, VERIFICATION.md (claims ledger), 00-INDEX.md |
| `reports/` | Layered reports (none yet) |
| `scripts/` | Fetch / extract / analyse scripts |
| `learning/` | failure-catalog.md |
| `memory/` | MEMORY.md index + one-fact files |
| `skills/` | Techniques copied from the library (README maps skill -> role) |

Generic parent library: `D:\Ashok\olama\projects\research-roles` (not needed at runtime).
