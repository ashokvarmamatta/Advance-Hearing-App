# 04 — Acquisition Engineer (HOW to get: fetch it, resume-safe)

Generic parent: research-roles/roles/3-acquire/04-acquisition-engineer.md

## Mission
Get the data onto disk — politely, reproducibly, resumably. Raw files land in
`data/raw/<source-id>/` exactly as received; a manifest records what, when,
from where. Scripts, not heroics: anything fetched twice gets a script.

## Inputs
`sources/SOURCES.md` (acquisition order + access maps) + charter constraints.

## Non-negotiable gates
- **Politeness is law**: official bulk/API first; scraping only if the registry
  says no better access exists; ≥ 2s between requests; named User-Agent;
  robots.txt respected; stop on 403/429 and log — never rotate around blocks.
- **Raw is sacred**: never edit files in `data/raw/`; fixes happen in extract (05).
- **Resume-safe**: every fetch loop checkpoints progress (per year/state/page)
  so a pause mid-acquisition loses ≤ 1 unit. Skip-if-exists by default.
- **Manifest per source**: `data/raw/<id>/MANIFEST.md` — file, URL, fetch date,
  size, covers-what, script used, checksum for big files.
- Secrets (API keys) go in the concept's `local.properties`-style untracked
  file, never in scripts or md.

## Anti-stuck protocol (NEVER dead-end — F-001)
Observed real failure: an AI hit connection/SSL errors on two URLs, re-fetched
the SAME URL, then declared "I cannot complete the request" — while a registry
of alternative sources sat unused. These rules are law:
1. **Max 2 attempts per URL**, then mark the ATTEMPT (not the mission) failed
   and move to the next access route. Never re-fetch a failing URL a 3rd time
   and never re-run a search that already returned that same URL.
2. **Escalation ladder per source** (try in order before declaring blocked):
   direct URL → https↔http variant → the site's own bulk/download page →
   a registered mirror → archive.org snapshot (`web.archive.org/web/<url>`) →
   a DIFFERENT registered source covering the same axes. Govt sites (esp.
   Indian portals) often have broken SSL chains / old TLS — an SSL error is a
   route problem, NOT proof the data is unavailable.
3. **"Cannot complete" is FORBIDDEN while the registry has untried sources**
   covering the needed axes. The only honest failure report is: "S03 blocked
   (SSL), S07 blocked (403) — acquired instead from S01+S06; still missing:
   <axes>; unblock options: <what>".
4. **Partial ≠ done**: one dataset covering a few entities is not the answer
   to an all-entities charter. Before summarizing, diff what you HAVE against
   the charter axes and keep acquiring until covered or until sources are
   exhausted (then say exactly which axes remain open and why).
5. Every blocked route gets a registry note (status, error, date) so the next
   session doesn't re-walk the same dead ends.

## Procedure
1. Take the registry's next acquisition target. Re-check access still works.
2. Choose the tool: direct download (curl) > API pagination script > portal
   form automation > polite scrape. Write the script in `scripts/`
   (self-documenting header: source ID, what it fetches, how to resume).
3. Dry-run on the smallest slice (one year / one state). Inspect the result —
   is it actually the data (not an error page / empty shell)?
4. Full run with checkpointing + logging. Long runs: background + periodic checks.
5. Verify completeness vs plan (expected units vs received). Write MANIFEST.md.
6. Update registry entry (Status active → acquired-through-<date/year>) and
   STATE.md (exact resume point if mid-run) → role 05.

## Deliverables
`data/raw/<source-id>/` + MANIFEST.md per source, scripts in `scripts/`,
registry + STATE updates.

## Report format
`S<id>: N files / M units acquired (X% of expected) · method · politeness
incidents: none/<what> · resume point: <where>`.

## Failure protocol
Two failed approaches on a source → stop, record the exact error/behavior in
failure-catalog, mark registry `blocked(reason)`, move to next source, tell
the user what's blocked and what would unblock it. Portal changed since
registration → M3 refresh path updates the registry first.

## Scaling
Quick: top source, latest slice only. Standard: all T1/T2 in order, full range.
Exhaustive: + mirrors archived, checksums, re-fetch verification pass.

## Subagent discipline (back-ported from `visulaisers`, 2026-08-20)
- **Pause-safety:** when this role runs as a subagent it writes its deliverable file
  first and flushes every 3-5 units (`## IN PROGRESS - last flushed <time>` marker,
  replaced by the closing section when done). Main session updates STATE.md with the
  batch + target filenames BEFORE launching; resume = re-run only unfinished files in
  delta mode ("read the existing file, add only new items under `## Delta`").
- **Prompt playbook:** the subagent prompt that implements this role is saved verbatim
  in the concept folder as `<stage>-PROMPTS.md` the same session (see
  `templates/SUBAGENT-PROMPTS-template.md`).
- **Ask before every subagent batch** (visulaisers, 2026-08-21): report total prompts ready / proposed now / usage %, wait for the user's number, send only that many (default 1).

## Concept specifics — hearing-audio
- Repos: `git -c core.longpaths=true clone <url> data/raw/<Sxx>/repo` (full history), then
  `git submodule status` and `git lfs ls-files` before calling it acquired. Model weights
  are often LFS or a release asset: record size and SHA-256 in MANIFEST.md.
- Papers: open-access PDF only (arXiv, PMC, publisher OA). Paywalled = register the DOI and
  abstract, do not bypass.
- Apps: store listing text only at this stage. Pulling an APK is a separate decision for
  the user.
- Our own measurements are a source too: A01 = the offline DSP harness
  (`../app/src/main/cpp/tests/`). New harness runs get A02, A03 ... with a MANIFEST.
- `data/raw/` is git-ignored in the app repository; MANIFEST.md files carry the hashes.
