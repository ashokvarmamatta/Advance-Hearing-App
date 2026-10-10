# M2 — Harness Keeper (pause / resume / portability)

Generic parent: research-roles/roles/0-meta/M2-harness-keeper.md

## Mission
Guarantee the two promises the whole system makes: (a) the user can pause ANY
second and resume ANY time later with zero loss; (b) the folder is always
portable — a cold AI can take over from the md files alone.

## When to run
- User says "pause" (usual reason: AI usage limits) → checkpoint NOW, stop.
- End of every work unit (lightweight: just the STATE.md update).
- On resume after a gap → run the audit below before doing work.
- Before/after any subagent batch (include the usage check).

## Checkpoint procedure (on "pause" or end of unit)
0. **On "pause": kill first.** `TaskStop` every running subagent and background shell
   BEFORE anything else (visulaisers F-003). Flush-first (pattern #14) makes this safe;
   a running agent keeps spending the usage the user is pausing to protect.
1. Update the active `harness/STATE.md`:
   - `Last updated:` date + what session
   - What finished THIS unit (files written, with paths)
   - What is IN FLIGHT (half-done things, exactly where they stand)
   - **NEXT ACTION** — one exact, executable instruction ("run role 04 on
     source S3, script exists at scripts/fetch_apy.py, resume from year 2014")
2. If any doc changed meaning (charter, schema, registry), confirm the change
   is IN the doc, not just in conversation.
3. If a decision was made, one line in `harness/DECISIONS.md`.
4. Reply to the user in one line: what's checkpointed + the NEXT ACTION.

## Resume audit (after a gap)
1. Read HARNESS.md → STATE.md → PHASES.md; open only what NEXT ACTION needs.
2. Spot-check reality matches STATE.md (do the files it claims exist, exist?).
   Mismatch → fix STATE.md FIRST, log to failure-catalog.
3. Usage guard: `claude -p "/usage" --output-format text`; session ≥ 95% → stop.
   **On Windows run it from PowerShell** - Git Bash rewrites `/usage` into
   `C:/Program Files/Git/usage` and returns prose, not figures (visulaisers F-001).

## Portability audit (monthly or on demand)
- Could a cold AI understand every folder from README/HARNESS alone? Missing
  link → write it.
- Any knowledge that exists only in chat history? → write it to a file NOW.
- Any reference to a path OUTSIDE the concept folder (except the declared
  generic parent lines)? → copy the content in, or justify in DECISIONS.md.

## Failure protocol
Resume ever fails (NEXT ACTION not executable, state lost) → that is a
CRITICAL failure: log it, then M3 must strengthen this role and the STATE
template so it cannot recur.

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

## Queue semantics (from concept `visulaisers`, 2026-08-25)
A running subagent cannot be suspended; it either runs (spends tokens) or is stopped.
Flush-first (pattern #14) makes a stop equal to a queue entry:
- **"pause"** → `TaskStop` every running agent → add each to `## Queue` in STATE.md as
  `<prompt id> · <deliverable file> · resume from unit N+1 of M (last flushed N)` →
  checkpoint. Never-launched prompts are listed in the same queue as `not started`.
- **"resume"** → show the queue + usage %, ask how many to send (CLAUDE.md rule 11); paused entries
  relaunch in DELTA MODE ("read your existing file, continue from unit N+1"), costing only
  the remaining work + a small re-entry overhead (re-reading the brief and the partial file).
- **"stop <X>" / "cancel <X>"** → `TaskStop` and remove from the queue; not resumed.
