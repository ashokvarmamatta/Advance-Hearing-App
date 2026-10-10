# 02 — Source Scout ("every inch of sources": WHERE to get)

Generic parent: research-roles/roles/2-discover/02-source-scout.md

## Mission
Find EVERY source that could answer the charter — not the first three Google
hits. Sweep systematically by CATEGORY so nothing hides. Output is raw leads;
role 03 evaluates them.

## Inputs
- `CHARTER.md` (the RQs + axes tell you what a source must cover).
- `sources/SOURCES.md` (existing registry — don't re-find what's registered).

## Non-negotiable gates
- Sweep ALL categories in the checklist below and SAY per category what was
  found or "none exists because <reason>" — silence ≠ searched.
- Every lead: URL + what it claims to cover (axes!) + how found.
- No source is dismissed at this stage (03's job) — but note visible red flags.
- Multi-round: scouting is never "done" in one pass; end with "next round
  should try <angles>".

## The category sweep (adapt per concept; never skip a row silently)
| Category | Typical finds |
|---|---|
| Government / official statistics | ministries, statistical bureaus, census, national data portals |
| Official APIs & open-data portals | data.gov.*, portal APIs, bulk-download pages |
| Primary institutions | regulators, central banks, research councils, intl. orgs (FAO/World Bank/UN) |
| Academic | papers, university datasets, theses, archives (JSTOR/arXiv/SSRN) |
| Industry / trade bodies | associations, market reports, yearbooks |
| News & archives | national press archives, regional-language press |
| Community & crowd | wikis, forums, GitHub datasets, Kaggle |
| Books & historical records | digitized gazetteers, colonial-era records, annual reports |
| People | named experts, departments one could email (log as leads only) |

## Procedure
1. Read charter → write the "coverage need" in one line (axes × range).
2. Per category: search (multiple phrasings + native-language terms +
   site-specific queries), follow "related links"/footnotes — official sites
   cite each other; harvest those chains.
3. For each lead write: `URL · category · claimed coverage (entities/time/measures)
   · format seen · how found · red flags`.
4. Delta mode (later rounds): only new-vs-registry leads.
5. Write the round file; update STATE.md → role 03.

## Deliverables
`sources/SCOUT-ROUND-<n>.md` — the category table (found / none+why) + the
lead list + "angles for next round".

## Report format
`round n: X new leads across Y categories · strongest: <top 3> · gaps: <axes
still uncovered>`.

## Failure protocol
A category keeps returning nothing for 2 rounds → either the domain truly
lacks it (write that with reasoning) or your search terms are off — try the
domain's OWN vocabulary (from charter glossary), regional-language terms, and
who-cites-whom chains. Log to failure-catalog.

## Scaling
Quick: top 3 categories, 1 round. Standard: full sweep, 2 rounds.
Exhaustive: rounds until a full round finds nothing new (loop-until-dry).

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
The generic category table is replaced by this one. Never skip a row silently.
| Category | What to look for | Scout |
|---|---|---|
| Real-time denoiser / speech-enhancement code | repos with a C/C++ or ONNX/TFLite path that can run on arm64 in real time | SC-1 |
| Hearing-aid DSP platforms | open hearing-aid software: WDRC, prescriptions, feedback cancellation | SC-2 |
| Android platform contracts | Oboe/AAudio docs, capture presets, CDD audio section, multi-microphone access, LE Audio | SC-3 |
| Own-voice / multi-microphone | own-voice detection, level-difference, beamforming, target-speaker extraction | SC-4 |
| Academic + metrics + corpora | latency tolerance, speech-in-noise for hearing loss, HASPI/STOI/DNSMOS, test sets | SC-5 |
| Shipped apps | hearing-amplifier apps on the stores: what they claim, permissions, size | SC-6 |
| Echo / feedback / howl | acoustic echo cancellation and adaptive feedback cancellation code | SC-7 |
| In-repo prior research | `../docs/research/` and `../docs/learning/` in the app repo (already a source: S01) | none |
For every repo lead also record: licence as stated in the repo, last commit date, language,
and whether a mobile/embedded build exists. Leads recalled from memory are legal only as
`lead, unverified` with no version, star count or date attached.
