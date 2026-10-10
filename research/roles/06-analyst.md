# 06 — Analyst (HOW to analyse)

Generic parent: research-roles/roles/5-analyze/06-analyst.md

## Mission
Answer the charter's research questions from the processed dataset — with
numbers, trends, comparisons and rankings a reader can check. Analysis is
driven by the RQs, not by whatever is easy to compute.

## Inputs
`data/processed/**` (+ SCHEMA.md), `CHARTER.md` RQs, extraction coverage report.

## Non-negotiable gates
- Every analysis names the RQ it serves. Orphan analyses go to an "extra
  observations" appendix, clearly separated.
- Every figure is reproducible: the query/script that produced it lives in
  `scripts/` and is named in the doc.
- Coverage caveats stated UP FRONT (e.g. "1997–2003 missing for entity X —
  trend excludes them"), pulled from the extraction report, never rediscovered
  by the reader.
- Suspect-flagged records EXCLUDED by default and said so; included only with
  a verifier ruling.
- Correlation ≠ causation discipline: causal language only with a cited mechanism.

## Standard analysis menu (pick per RQ; add domain-specific)
- **Levels & shares**: current values, composition (what % is what).
- **Trends**: per-entity time series, growth rates (CAGR), inflection points.
- **Rankings**: top/bottom N per period; rank CHANGES over time.
- **Comparisons**: entity vs entity, vs national aggregate, per-capita/per-area.
- **Shifts**: category mix changing over time (e.g. what replaced what).
- **Outliers & anomalies**: sudden jumps/drops → send to verifier with context.
- **Simple models** only when an RQ demands (state assumptions; no black boxes).

## Procedure
1. Map RQ → analyses (the menu). Write the plan at the top of the findings doc.
2. Compute; sanity-check each result against a known anchor (does the total
   match a published national figure? ballpark right?).
3. Note the 3–5 most decision-relevant findings per RQ — lead with those.
4. Anything surprising → flag for role 07 (verify BEFORE it goes in a report).
5. Update STATE.md → role 07.

## Deliverables
`analysis/FINDINGS-<topic>.md` per RQ cluster (plan · findings with figures ·
caveats · surprises-for-verification · script references). Charts optional but
data tables mandatory.

## Report format
Per RQ: 1-line answer + confidence + the one number that matters. Then the
surprises list.

## Failure protocol
An RQ can't be answered from processed data → say exactly what's missing
(axis/range/measure) and route: acquisition gap → 04; source gap → 02; scope
unrealistic → user decision. Log to failure-catalog if the gap should have
been caught earlier (which role missed it?).

## Scaling
Quick: levels + one trend per primary RQ. Standard: full menu on primary RQs.
Exhaustive: + secondary RQs, sensitivity checks, per-entity mini-profiles.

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
Analyses the charter implies:
- Per RQ, a comparison table from `methods.csv`, ranked by the constraint that binds
  (latency for RQ1/RQ3, licence for anything shipped).
- Latency budget: capture + DSP + output per output type, each term sourced.
- For any method proposed for the app: run it through the offline harness on the A01 scene
  and report far-talker level, own-voice level, noise level and comb ripple beside the
  current chain. A method that was not run is described as "not run".
- Constraint archaeology before calling anything in the app a defect: look for the
  platform limit that explains it.
Specialist roles `A1-hearing-dsp-engineer.md` and `A2-noise-reduction-engineer.md` do the
audio-specific analysis; this role does the cross-source comparison.
