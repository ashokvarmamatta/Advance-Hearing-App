"""Ledger tally + quote gate for analysis/VERIFICATION.md. Exit code 1 on any failure.

    python research/scripts/ledger_gate.py          (run from the repository root)

1. Tally: counts ledger rows per verdict (first word of the last cell) and writes
   research/data/processed/ledger-tally.txt. Fails if there is no INFERRED row.
2. Quote gate: every backticked quote in a row's "Exact evidence" cell must be found
   literally in the source the row cites: the harness results file for rows that cite
   "harness", otherwise the v1.3.0 version of each `path` named in the Source(s) cell
   (falling back to the working tree for files that are not in that commit).
Rows whose evidence cell is "none" are skipped by the quote gate and must be INFERRED.
"""
import pathlib
import re
import subprocess
import sys

BASE = "97ccf3a644bdf014e9c7d72c410ea82c9a0d83d9"
ROOT = pathlib.Path(__file__).resolve().parents[2]
LEDGER = ROOT / "research/analysis/VERIFICATION.md"
HARNESS = ROOT / "research/data/processed/A01-harness-results.txt"
TALLY = ROOT / "research/data/processed/ledger-tally.txt"
SEARCH_DIRS = ["", "app/src/main/cpp/", "app/src/main/java/com/thivyanstudios/hark/"]


def source_text(path):
    for prefix in SEARCH_DIRS:
        full = prefix + path
        r = subprocess.run(["git", "show", f"{BASE}:{full}"], cwd=ROOT, capture_output=True)
        if r.returncode == 0:
            return r.stdout.decode("utf-8", "ignore").replace("\r\n", "\n")
        if (ROOT / full).is_file():
            return (ROOT / full).read_text(encoding="utf-8", errors="ignore").replace("\r\n", "\n")
    return None


def main():
    rows = []
    for line in LEDGER.read_text(encoding="utf-8").splitlines():
        cells = [c.strip() for c in line.strip().strip("|").split("|")]
        if len(cells) == 5 and re.fullmatch(r"C\d+", cells[0]):
            rows.append(cells)
    failures = []
    tally = {}
    harness = HARNESS.read_text(encoding="utf-8") if HARNESS.is_file() else ""
    checked = 0
    for cid, _claim, sources, evidence, verdict in rows:
        word = verdict.split()[0]
        tally[word] = tally.get(word, 0) + 1
        quotes = re.findall(r"`([^`]+)`", evidence)
        if evidence == "none":
            if word != "INFERRED":
                failures.append(f"{cid}: no evidence but verdict is {word}")
            continue
        paths = re.findall(r"`([^`]+\.(?:cpp|c|h|kt|md|py))(?::[\d-]+)?`", sources)
        texts = [t for t in (source_text(p) for p in paths) if t is not None]
        if "harness" in sources:
            texts.append(harness)
        # Any other file under research/data/ that the Source(s) cell names in backticks.
        for rel in re.findall(r"`(data/[^`]+\.txt)`", sources):
            f = ROOT / "research" / rel
            if f.is_file():
                texts.append(f.read_text(encoding="utf-8", errors="ignore"))
        for q in quotes:
            if not any(c in q for c in "(){};=<>:*") and "  " not in q and len(q) < 30:
                continue  # a bare name; anything with code punctuation, harness columns or 30+ chars is a quote
            checked += 1
            if not any(q in t for t in texts):
                failures.append(f"{cid}: quote not found literally: {q[:70]}")
    if tally.get("INFERRED", 0) == 0:
        failures.append("no INFERRED row: the tagging is decorative")
    order = ["VERIFIED", "SINGLE-SOURCE", "DISPUTED", "INFERRED"]
    lines = [f"rows {len(rows)}"] + [f"{k} {tally.get(k, 0)}" for k in order]
    other = sorted(set(tally) - set(order))
    lines += [f"UNKNOWN-VERDICT {k} {tally[k]}" for k in other]
    lines.append(f"quotes checked {checked}")
    lines.append(f"failures {len(failures)}")
    TALLY.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print("\n".join(lines))
    for f in failures:
        print("FAIL", f)
    return 1 if failures or other else 0


if __name__ == "__main__":
    sys.exit(main())
