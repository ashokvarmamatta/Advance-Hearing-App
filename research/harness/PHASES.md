# PHASES — hearing-audio

| Phase | Name | Done when | Status 2026-10-10 |
|---|---|---|---|
| P0 | Charter | RQs agreed with the user, Q-01..Q-06 answered or explicitly deferred | SEED written; questions not yet asked |
| P1 | Discover | every category in `roles/02-source-scout.md` has a round file saying found / none + why; registry signed off by the user | 17 leads seeded from memory; 7 scout prompts ready, 0 sent |
| P2 | Acquire | each selected source in `data/raw/<id>/` with MANIFEST; clones full, submodules and LFS checked | A01 (own harness run) only |
| P3 | Extract | `data/processed/methods.csv` with latency split and its evidence per row | not started |
| P4 | Verify | every report claim has a ledger row; `scripts/ledger_gate.py` exits 0 | 16 rows for the audit; gate passes |
| P5 | Analyse | per-RQ comparison; each proposed method run through the harness | audit of the existing app done (`analysis/FINDINGS-audit-v1.3.0.md`) |
| P6 | Deliver | layered reports; COVERAGE sums; SELF-AUDIT two clean rounds | not started |
| P7 | Build-fit | chosen methods implemented in the app and measured on the phone | not started |

Phase A (pre-research, requested by the user): audit the app and fix known defects. Done
this session except for the on-device listening check, which only the user can do.
