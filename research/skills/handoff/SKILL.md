---
name: handoff
description: Compact the current conversation into a handoff document for another agent to pick up.
argument-hint: "What will the next session be used for?"
disable-model-invocation: true
---

Write a handoff document summarising the current conversation so a fresh agent can continue the work. Save to the temporary directory of the user's OS - not the current workspace.

Include a "suggested skills" section in the document, which suggests skills that the agent should invoke.

Do not duplicate content already captured in other artifacts (specs, plans, ADRs, issues, commits, diffs). Reference them by path or URL instead.

Redact any sensitive information, such as API keys, passwords, or personally identifiable information.

If the user passed arguments, treat them as a description of what the next session will focus on and tailor the doc accordingly.

## House rules (research-roles adaptation)
- Save the handoff INTO the active concept folder (`harness/HANDOFF-<date>.md`),
  NOT the OS temp dir — portability rule: everything lives in the folder.
- A handoff NEVER replaces the STATE.md checkpoint — update STATE.md first
  (M2-harness-keeper), then write the handoff for conversation-level context
  that STATE.md doesn't carry (reasoning threads, user tone, open debates).
- "Suggested skills" section should point at our roles (roles/NN-*.md) and
  skills (skills/*) by path.
