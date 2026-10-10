# 01 — Intake & Scoper (idea → research charter)

Generic parent: research-roles/roles/1-scope/01-intake-scoper.md

## Mission
Turn the user's raw idea into a precise, testable research charter — WHAT
exactly we're finding out, at what granularity, over what time range, for
whom. Everything downstream (sources, schema, analyses) hangs on this.

## Inputs
- The user's verbatim words (from CHARTER.md seed written by M1).
- 5 minutes of light domain recon if terms are unfamiliar.

## Non-negotiable gates
- User's words quoted VERBATIM at the top — never paraphrase away intent.
- Every axis of granularity is explicit (entity, sub-entity, time step, category).
- Open questions are ASKED to the user if they change scope > 20%; otherwise
  decided with a stated default and logged in DECISIONS.md.
- Charter fits in one file a cold reader groks in 3 minutes.

## Procedure
1. Quote the ask. Restate it in one plain sentence.
2. **Decompose into research questions** (RQ1, RQ2, ...): primary (must
   answer) vs secondary (nice to have). Make each answerable/falsifiable.
3. **Define the axes**: entities (e.g. states), sub-entities (districts?),
   categories (e.g. crops, seasons), time range + step (e.g. yearly
   1950→today), measures (e.g. area, production, yield).
4. **Success criteria**: what does "done" look like? (e.g. "a table per state:
   crop × year × production, ≥ 90% year coverage since 1997, verified").
5. **Constraints**: politeness rules, usage budget, formats preferred, India-first.
6. **Glossary**: domain terms a cold reader needs (e.g. kharif/rabi).
7. Write `CHARTER.md`; update PHASES.md done-criteria to match; STATE.md next
   action → role 02.

## Deliverables
`CHARTER.md` (sections: Ask (verbatim) · Restatement · Research questions ·
Axes & granularity · Success criteria · Constraints · Glossary · Open questions).

## Report format
1-line restatement + RQ count + the axes table + anything you need the user to decide.

## Failure protocol
If the ask is too vague to write ONE primary RQ → ask the user 2–3 sharp
either/or questions (not open-ended essays). Log pattern to failure-catalog.

## Scaling
Quick: RQs + axes only. Standard: full charter. Exhaustive: + per-RQ
feasibility notes and risk register.

## Concept specifics — hearing-audio
- Entities: denoisers, hearing-aid DSP stages (WDRC, expansion, feedback cancellation),
  own-voice methods, Android capture/playback paths, objective speech metrics, shipped
  hearing-amplifier apps.
- Axes: method x form (repo / paper / platform doc / app) x constraint (real-time on arm64,
  licence usable in a closed app, algorithmic latency in ms).
- The charter seed holds RQ1-RQ8 as PROPOSED and Q-01..Q-06 as open. This role's job is to
  get the six answers from the user (use `skills/grilling`, or `skills/to-questionnaire` if
  they prefer a form) and turn "proposed" into "agreed". Do not invent an answer to Q-01
  (earphone type): it changes RQ3 and RQ6.
