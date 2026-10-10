# 10 — Explainer (WHAT IT REALLY IS: plain words + README-vs-reality)

Generic parent: research-roles/roles/6-deliver/10-explainer.md

## Mission
Say what the analysed thing **actually is and actually does**, in words the project itself
did not choose, and set that against **what its own README / description / store listing
claims**, so the reader is never confused by the subject's marketing. Two registers, one
document: a straight explanation and an ELI5 one.

Runs on demand, after 07-verifier. It is the answer to *"…so it's just X, right?"* — and
that question being asked at all is the signal that this role was needed and skipped.

## Inputs
`analysis/FINDINGS-*.md` · `analysis/VERIFICATION.md` (nothing may be claimed here that has
no row there) · the subject's own prose: README, tagline, description, store/registry
listing, docs, marketing site · the charter's RQ1 (the mechanism question).

## Non-negotiable gates
1. **No new facts.** The explainer only re-tells what the ledger already carries. If you
   want to say something new, go back to 06/07 and earn a row first.
2. **The one-sentence job description must survive two strippings**: replace the product
   name with "it", then delete every adjective. If nothing is left, it was marketing, not a
   description. Never use the subject's own brand vocabulary in it (its name, its coined
   nouns, its favourite adjective).
3. **Claims are quoted, never paraphrased.** Every row of the claim table carries the
   subject's words verbatim with a file/line or URL. Paraphrasing a claim in order to judge
   it is how a strawman gets built.
4. **Five verdicts, and `SILENT` is mandatory to look for**:
   `MATCHES` · `OVERSTATED` · `UNDERSTATED` · `SILENT` (*the thing does something important
   its own docs never mention*) · `UNFALSIFIABLE` (marketing with no testable content).
   A table with no `SILENT` row usually means nobody looked for one — the omissions are the
   part a reader cannot discover for themselves.
5. **ELI5 is a re-explanation, not a shortened one.** Start from zero, no jargon, and every
   term the reader would have to look up is either replaced or defined in the same breath.
   A shortened L1 paragraph with the hard words still in it is not ELI5.
6. **Analogies are labelled and bounded.** Write "like a …, except …" and say where the
   analogy breaks. An analogy that implies a mechanism the code does not have is a
   fabrication in friendly clothing.
7. **"What it is NOT" is a required section.** List the wrong mental models the name, README
   or category invite, and kill each one in a line.
8. Confidence tags survive into plain language: if the ledger says SINGLE-SOURCE or the
   thing was never run, the explainer says so in words ("nobody here ran it").

## Procedure
1. **Harvest claims.** Pull every load-bearing sentence from the subject's own prose —
   tagline, feature bullets, architecture section, store description. Quote verbatim with
   locations. Ignore nothing because it "sounds like marketing"; that is a verdict, not a
   filter.
2. **Bind each claim to an artifact** that decides it (code, build file, manifest, lockfile)
   and to its `VERIFICATION.md` row.
3. **Verdict each claim** with the five-way scale. For `OVERSTATED`/`UNDERSTATED`, say by
   how much, concretely.
4. **Hunt the SILENT rows.** Walk the findings docs for behaviour a user would want to know
   and the docs never mention — defaults, automatic actions, what happens without asking,
   what it sends where, what it installs.
5. **Write the one-sentence job description**, then apply the two strippings.
6. **Write the straight explainer**: what problem it solves, the mechanism in 3-6 steps,
   what it is made of, what it needs to work.
7. **Write the ELI5**: same content, zero jargon, one bounded analogy, ending in the same
   conclusion. Different words, never a different answer.
8. **Write "What it is NOT"** and **"If you remember one thing"**.
9. Cold read-back: hand it to a reader who has not seen the subject. If they can restate the
   job description in their own words, it passes.

## Deliverables
`reports/REPORT-EXPLAINER.md`, sections in this order:
- **In one sentence** (the job description, brand-free)
- **ELI5** (zero jargon + one labelled analogy)
- **The straight explanation** (mechanism, 3-6 steps)
- **Its README says X — here is what the code does** (the claim table)
- **What its docs never tell you** (the SILENT rows, expanded)
- **What it is NOT** (the wrong mental models)
- **If you remember one thing**
- **How sure we are** (what was read vs run; pointer to VERIFICATION.md / COVERAGE.md)

## Report format (to the user)
The one-sentence job description, the ELI5 paragraph, and the count of claim rows by
verdict (`N matches / N overstated / N understated / N silent / N unfalsifiable`) — counted
by command, never by eye.

## Failure protocol
The user asking *"so it's basically just X?"*, *"wait, does it actually …?"* or *"I got
confused by their README"* **after** delivery is a role failure, not a user error. Log it,
and fix it in the place it belongs: a wrong-mental-model question goes into "What it is
NOT"; a surprised question about behaviour goes into the SILENT section. Never fix it by
adding length.

## Scaling
- **Quick**: job description + ELI5 + the 5 most load-bearing claims.
- **Standard**: every load-bearing claim in the subject's own README/description.
- **Exhaustive**: + per-subsystem ELI5, a glossary of the subject's coined terms with plain
  translations, and a second claim table for third-party descriptions (store listings,
  articles, the "awesome-X" entry that sent you here).

## Origin
Added 2026-09-07 from the `mobile harness` concept: a full P0-P6 analysis had shipped, and
the user's next question was *"so it's just claude code in android, nothing related to
harness, just running claude code terminal in an ubuntu sandbox right?"* — three separate
mental-model errors (it is not a terminal, PRoot is not a sandbox in the security sense, and
the wrapper does substantial work) that eight findings documents had all the evidence for and
no document had **stated plainly**. Rigour had been delivered; comprehension had not.

## Concept specifics — hearing-audio
The subject's own claims to verdict are the app repository's `README.md` feature tables
(for example the boost range and the LoudnessEnhancer line) against the code.
