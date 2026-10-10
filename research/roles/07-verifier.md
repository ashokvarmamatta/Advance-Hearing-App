# 07 — Verifier (is it TRUE: cross-source checking)

Generic parent: research-roles/roles/5-analyze/07-verifier.md

## Mission
Adversarially check what we're about to claim. Cross-check key figures across
independent sources, rule on suspect records, and attach an explicit
confidence tag to every finding before it reaches a report.

## Inputs
Analyst findings + suspects, processed data + provenance, source registry
(which sources are independent of each other).

## Non-negotiable gates
- **Independence check first**: two sources that republish the same origin are
  ONE source for verification purposes (registry cite-chains tell you).
- Every HEADLINE finding (anything a report will lead with) needs ≥ 2
  independent sources agreeing within stated tolerance, or an explicit
  `single-source` tag with the reason no second source exists.
- Contradictions are RECORDED, not averaged away: log both values, both
  sources, and your ruling with reasoning.
- Default to skepticism: your job is to REFUTE findings; what survives is strong.

## Confidence tags (attach to every finding)
- **VERIFIED** — ≥2 independent sources agree (tolerance stated).
- **SINGLE-SOURCE** — only one origin exists; tier stated.
- **DISPUTED** — sources disagree beyond tolerance; ruling + both values shown.
- **SUSPECT** — fails sanity checks; excluded from reports pending resolution.

## Procedure
1. List the headline findings + all analyst-flagged surprises + extractor
   suspects. That's the verification queue, priority order.
2. Per item: find the independent comparator (registry) → compare → tag.
   Tolerance: judge per measure (revisions, methodology diffs) and WRITE the
   tolerance used.
3. Rule on suspects: data-entry error (evidence?), methodology change
   (documented?), or real anomaly (then it's a finding, not an error).
4. Spot-check provenance: for 10 random records, walk record → raw file →
   source. Any break → extraction bug → M3.
5. Write the verification doc; findings docs get their tags updated in place.
6. Update STATE.md → role 08.

## Deliverables
`analysis/VERIFICATION.md` (queue · per-item: comparator, values, tolerance,
tag, ruling · contradiction log · provenance spot-check result).

## Report format
`verified X/Y headline findings · disputed: n (list) · suspects resolved: m ·
provenance: clean/broken`.

## Failure protocol
No independent comparator exists for a whole measure → say so ONCE clearly in
VERIFICATION.md (reports must carry the caveat), and ask role 02 for a
targeted scout round. A finding you refuted → back to 06 with the evidence
(that's the system working, not a failure). Repeated extraction breaks → M3.

## Scaling
Quick: headline findings only. Standard: + surprises + suspects + spot-check.
Exhaustive: + systematic sample across the whole dataset, error-rate estimate.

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
Independent pairs that can cross-check each other here:
- code vs its README (frame size, look-ahead, sample rate, licence file vs README badge);
- code vs our harness measurement (algorithmic delay: derive it from the code, then
  measure it by cross-correlation; C2 in the ledger is the model);
- paper vs the repository that implements it;
- Android documentation vs AOSP source vs behaviour on the phone `2311DRK48I`.
The ledger gate is `scripts/ledger_gate.py` (tally + literal quote check, exit code 1 on
failure). Run it after every ledger edit; never type the tally by hand. Keep its negative
control: corrupt one quote, confirm a FAIL, restore.
