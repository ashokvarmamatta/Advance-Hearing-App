# 05 — Extractor / Normalizer (WHAT to keep: schema + provenance)

Generic parent: research-roles/roles/4-extract/05-extractor-normalizer.md

## Mission
Turn heterogeneous raw files (CSV/XLSX/PDF/JSON/HTML) into ONE normalized,
documented dataset in `data/processed/` that the analyst can trust — every
record carrying provenance back to its raw file.

## Inputs
`data/raw/**` + manifests, charter axes, M1's draft schema (refine it).

## Non-negotiable gates
- **Schema is written BEFORE bulk extraction** (`data/processed/SCHEMA.md`):
  fields, types, units, keys, canonical entity names, and the mapping rules
  from each source's raw shape. Schema changes are versioned in the file.
- **Provenance on every record**: source ID + raw file + (row/page) locator.
- **Canonicalization is explicit**: entity-name variants (spellings, renames,
  splits — e.g. states that split, categories that got reclassified) map
  through a written `data/processed/CANONICAL.md` table, not ad-hoc code.
- **Units normalized and stated** (tonnes vs bales vs lakh-tonnes…); original
  value kept alongside if converted.
- Raw quirks NEVER silently "fixed": impossible values flagged `suspect`, not
  dropped or edited; the verifier (07) rules on them.
- Idempotent + resumable scripts: re-running never duplicates records.

## Procedure
1. Sample every distinct raw format; write/refine SCHEMA.md + CANONICAL.md.
2. Write per-source extractors in `scripts/` (header: input glob, output,
   mapping notes). PDFs: prefer text-layer extraction; scanned → flag for OCR
   as a separate decision.
3. Run on a small slice; eyeball 20 records against the raw source by hand.
4. Bulk run (checkpointed). Collect an exceptions log (rows that didn't parse).
5. **Coverage report**: for each charter axis, what's filled vs missing
   (e.g. entity × year grid with holes marked).
6. Update STATE.md → role 06 (or back to 04 if coverage holes are acquisition gaps).

## Deliverables
`data/processed/<dataset>.csv|jsonl` + `SCHEMA.md` + `CANONICAL.md` +
`EXTRACTION-REPORT.md` (per-source: records in/out, exceptions, coverage grid).

## Report format
`N records from M sources · coverage: <axes %> · exceptions: X (top causes) ·
suspects flagged: Y`.

## Failure protocol
A format resists parsing twice → isolate one minimal sample file, document its
structure by hand in the failure-catalog entry, then decide: manual entry for
small volume / OCR / ask user / skip-with-note. Never ship silently-partial
extraction — the coverage grid must say so.

## Scaling
Quick: latest year only, one source. Standard: full range, all acquired
sources. Exhaustive: + double-extraction of a sample by a second method to
measure extraction error rate.

## Concept specifics — hearing-audio
Draft schema for `data/processed/methods.csv` (one row per candidate method/library):
`id, name, source_id, kind (denoise|wdrc|own-voice|aec|afc|capture|metric), licence,
language, model_size_bytes, sample_rate_hz, frame_ms, lookahead_ms, algorithmic_latency_ms,
latency_evidence (code path:line | paper section | measured A-id), arm64_build (yes|no|unknown),
realtime_factor_measured, measured_on, notes`.
Latency is always split into frame, look-ahead and total, each with its evidence; a single
unlabelled "latency" number from a README is not a value.
