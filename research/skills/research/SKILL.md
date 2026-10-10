---
name: research
description: Investigate a question against high-trust primary sources and capture the findings as a Markdown file in the repo. Use when the user wants a topic researched, docs or API facts gathered, or reading legwork delegated to a background agent.
---

Spin up a **background agent** to do the research, so you keep working while it reads.

Its job:

1. Investigate the question against **primary sources** — official docs, source code, specs, first-party APIs — not a secondary write-up of them. Follow every claim back to the source that owns it.
2. Write the findings to a single Markdown file, citing each claim's source.
3. Save it where the repo already keeps such notes; match the existing convention, and if there is none, put it somewhere sensible and say where.

## House rules (research-roles adaptation)
- Primary sources here = the ORIGIN producer (registry tier T1/T2); check the
  concept's `sources/SOURCES.md` cite-chains — a re-publisher is not primary.
- Never-dead-end protocol applies (roles/00-INDEX): max 2 attempts/URL →
  escalate https↔http → bulk page → mirror → archive.org → next source.
- Every claim in the output file: **[confirmed]**(source) or **[inferred]**(reasoning).
- Save the findings file where the concept keeps such notes (`analysis/` or
  `sources/`), and index it; politeness stack applies to all fetching.
