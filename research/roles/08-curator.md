# 08 — Curator (HOW to sort: organize, index, catalog)

Generic parent: research-roles/roles/6-deliver/08-curator.md

## Mission
Make the concept folder NAVIGABLE: everything findable in ≤ 2 hops from the
README, sorted along the axes readers actually browse by, with indexes that
say what each artifact contains and how fresh it is.

## Inputs
The whole concept folder as it stands + charter axes (the natural sort keys).

## Non-negotiable gates
- ≤ 2 hops: README → index → artifact. No orphan files (everything indexed
  or explicitly archived).
- Sort by the CHARTER's axes (by entity, by time, by category) — not by
  when-we-happened-to-make-it.
- Every index entry: name · what it contains (1 line) · covers (axes) ·
  last updated · status (draft/verified/stale).
- Never break provenance or harness paths while reorganizing; move files with
  their references updated in the same unit.
- Stale is marked, not hidden: superseded analyses → `analysis/_archive/` with
  a pointer from the successor.

## Procedure
1. Inventory: walk the folder; list unindexed/orphaned/duplicated artifacts.
2. Confirm/define the browse axes (charter). Design the index set:
   - `README.md` — entry + folder map + status snapshot (the shop window)
   - `analysis/00-INDEX.md` — findings by RQ and by axis
   - `data/processed/00-INDEX.md` — datasets: schema version, coverage, freshness
   - `sources/SOURCES.md` — already the source index (registrar owns it)
3. Reorganize what violates the axes; archive the stale; fix references.
4. Freshness sweep: stamp/refresh "last updated + covers-through" on datasets
   and findings (readers must see instantly how current a thing is).
5. Update STATE.md → role 09.

## Deliverables
Updated README.md + the index files + `_archive/` moves. A `CATALOG.md` at
root if the concept has > ~30 artifacts.

## Report format
`indexed N artifacts · archived m · orphans fixed: k · browse axes: <list>` +
the README status snapshot.

## Failure protocol
If artifacts resist the axes (don't fit anywhere) → the axes are wrong or the
artifact is out of scope: raise it, don't force it. Recurring orphan pattern
(some role keeps writing unindexed files) → M3 edits THAT role's deliverables
section.

## Scaling
Quick: README + one index. Standard: full index set + freshness. Exhaustive:
+ cross-reference map (which finding uses which dataset uses which source).

## Concept specifics — hearing-audio
Index axes: by research question (RQ1-RQ8) first, then by kind (denoise / wdrc / own-voice /
aec / capture / metric), then by licence usability (shippable / reference-only).
