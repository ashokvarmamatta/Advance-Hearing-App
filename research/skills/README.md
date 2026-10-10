# skills/ — techniques the roles can invoke

Adapted from **mattpocock/skills** (github.com/mattpocock/skills, MIT-licensed,
cloned at `D:\Ashok\olama\projects\agent coder\repos\skills`, reviewed
2026-07-23 — all 37 skills analysed; 5 adopted, rest rejected as
code-engineering or personal tooling). Our copies are self-contained; two
carry a "House rules" section adapting them to this system's invariants.
M1-role-generator COPIES this whole folder into every new concept folder.

## Adopted — and which role uses which
| Skill | What it gives us | Used by |
|---|---|---|
| `research/` | Delegate a question to a background agent that reads PRIMARY sources only and leaves a cited md file | 02 scout (deep source hunts) · 03 registrar (verification legwork) · 07 verifier (comparator hunts) |
| `grilling/` | One-question-at-a-time decision-tree interview; recommended answer per question; facts looked up, decisions asked | 01 intake-scoper (charter finalization) · M1 (open questions) — replaces "ask 2–3 sharp questions" with a real technique |
| `handoff/` | Compact a CONVERSATION into a handoff doc (STATE.md carries the work state; handoff carries the reasoning context) | M2 harness-keeper, on "pause" of a rich session |
| `to-questionnaire/` | Turn a decision WE can't resolve into a questionnaire md for a human who can | 03/04 when blocked on human-held access (e.g. data.gov.in API key signup, emailing a state DES office) — pairs with the "what would unblock" rule |
| `writing-great-skills/` (+GLOSSARY) | Principles for writing predictable skills/roles | M3 improver, when editing roles — keeps edits surgical and testable |

## Rejected (so nobody re-evaluates them)
- Build-chain skills (implement, tdd, to-spec, to-tickets, triage, code-review,
  prototype, diagnosing-bugs, codebase-design, improve-codebase-architecture,
  resolving-merge-conflicts, setup-*): for writing software, not researching topics.
  Our failure protocol + verifier already cover the diagnostic mindset.
- **wayfinder**: decision-ticket maps for huge work — good idea, but our
  harness (PHASES.md + STATE.md + charter open-questions) already fills this
  role more simply and without an issue-tracker dependency. Revisit only if a
  concept outgrows the phase model.
- misc/personal/writing-* (git-guardrails, shoehorn, scaffold-exercises,
  pre-commit, obsidian-vault, edit-article, writing-beats/fragments/shape,
  teach, wizard, loop-me, claude-handoff, batch-grill-me, grill-me/ask-matt
  wrappers): out of domain; grilling is adopted directly instead of via wrappers.
