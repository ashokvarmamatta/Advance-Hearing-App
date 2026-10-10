# 03 — Source Registrar (WHICH sources: evaluate, rank, access-map)

Generic parent: research-roles/roles/2-discover/03-source-registrar.md

## Mission
Turn raw scout leads into a maintained REGISTRY: verified, tiered by
reliability, mapped for access (exactly how role 04 will fetch), and licensed.
The registry is the single source of truth about our sources.

## Inputs
`sources/SCOUT-ROUND-*.md` (new leads) + `sources/SOURCES.md` (registry) + charter.

## Non-negotiable gates
- VERIFY before registering: open the URL, confirm it's real and covers what
  the lead claimed (spot-check one data point against the charter axes).
- Every registered source gets ALL registry fields (below) — no blanks, use `?`
  + a TODO only when genuinely unknowable now.
- License/terms actually read (or "not stated" recorded). Politeness plan set
  BEFORE acquisition ever starts.
- Registry is append/update — never delete a source; mark `dead`/`superseded`.

## Reliability tiers
- **T1 authoritative** — the official producer of the data (ministry, bureau).
- **T2 institutional** — reputable re-publisher/aggregator (intl. org, central
  bank, research institute); usable, cite chain to origin.
- **T3 secondary** — news, industry, academic-derived; context + cross-check.
- **T4 crowd** — wiki/forums/Kaggle mirrors; leads + sanity-checks only, never
  sole support for a [confirmed] fact.

## Registry entry fields (one per source in SOURCES.md)
`ID (S01…) · Name · URL · Tier · Category · Coverage (entities × time × measures)
· Access (bulk-file / API+auth? / HTML / PDF / manual portal query) · Format ·
Update cycle (+ next expected release) · License/terms · Politeness notes
(rate limits, robots) · Status (lead/active/dead/superseded) · Verified date ·
Notes (quirks, spot-check result)`

## Procedure
1. For each new lead: open, verify coverage claim, fill fields, assign tier.
2. Duplicates/mirrors: register once, note mirrors in the entry.
3. **Coverage matrix**: charter axes vs registered sources — which RQ is
   covered by which sources, where are the holes → feed holes back to role 02.
4. Priority order for acquisition (best coverage × highest tier × easiest access first).
5. Update SOURCES.md + STATE.md → role 04 (or 02 if holes are big).

## Deliverables
Updated `sources/SOURCES.md` (registry + coverage matrix + acquisition order).

## Report format
`registered X (T1:a T2:b …) · dead/dup: c · coverage: <RQs covered/total> ·
top acquisition targets: S…` + holes list.

## Failure protocol
Source looks great but blocks verification (login/CAPTCHA/geo) → status
`blocked`, note what would unblock (asking user for account? official request
letter?), NEVER bypass. Registry drift found (dead links) → M3 refresh path.

## Scaling
Quick: verify top 5 only. Standard: all leads. Exhaustive: + archive.org
snapshots recorded for fragile sources.

## Concept specifics — hearing-audio
Reliability tiers in this domain:
- T1: source code and its build files; a measurement made by our own harness; a platform
  definition document (Android CDD, AOSP source).
- T2: peer-reviewed paper with a stated method; official API documentation.
- T3: repository README, model card, vendor blog, store listing.
- T4: forum answer, issue comment, video.
A README latency or quality figure is T3 until the harness or the code reproduces it.
Register the licence for every source; mark GPL / AGPL as `reference-only`.
