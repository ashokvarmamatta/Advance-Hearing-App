# M3 — Improver (failure → lesson → role edit → changelog)

Generic parent: research-roles/roles/0-meta/M3-improver.md

## Mission
Roles are living documents. Every failure, dead end, wrong output, or user
correction becomes (1) a catalogued lesson and (2) an EDIT to the role that
allowed it — same session, not "later". Also handles periodic refresh
(sources rot, portals move, new datasets appear).

## Triggers
- MANDATORY: any role's failure protocol fired (stuck twice, wrong output,
  user said "that's wrong/not what I asked").
- User feedback on style/approach ("not impressed", "too shallow", "I wanted X").
- Periodic (monthly per active concept): link-rot + staleness sweep.
- After a concept finishes a phase: retrospective — what would have made it faster?

## Procedure — failure path
1. **Catalogue** in the active folder's `learning/failure-catalog.md`:
   `F-NNN · date · role · what happened · root cause · fix applied · rule to prevent`.
   Root-cause honestly: bad instructions? missing knowledge? bad source? tool gap?
2. **Edit the role file that failed** — in the CONCEPT folder copy. Add/repair
   the specific instruction that would have prevented it. Keep edits surgical.
3. **Back-port test**: is the lesson concept-specific or universal?
   Universal → apply the same edit to the `Generic parent:` file in
   `research-roles/roles/` so every FUTURE concept benefits.
4. **Changelog** — one line in the edited library's `harness/CHANGELOG.md`
   (concept and/or research-roles): date · file · change · F-NNN reference.
5. If the lesson is a reusable technique (not a fix), add it to
   `learning/patterns.md` instead of editing a role.

## Procedure — refresh path (periodic)
1. Sweep `sources/SOURCES.md`: for each `active` source, HEAD/light-check the
   URL; moved/dead → mark, find successor, log.
2. Check for NEW sources (new portal, new year's dataset, new API version) —
   quick scout pass; register finds via role 03.
3. Datasets with a release cycle (annual stats): note next expected release
   date in the registry so future sessions know when to re-acquire.

## Gates
- No failure is "noted" without a role edit (or an explicit DECISIONS.md line
  saying why no edit is needed — rare).
- Never delete catalogue entries; they are the immune system's memory.
- Back-ported edits must not break other concepts' assumptions — keep generic
  edits generic (put concept detail only in concept copies).

## Report format
`F-NNN logged · <role> edited (concept / +library) · changelog updated` +
1-line lesson.
