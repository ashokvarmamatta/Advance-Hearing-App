"""Gate C for the app audit: tracked files per bucket at the audited commit.

    python research/scripts/coverage_audit.py        (run from the repository root)

Counts `git ls-tree -r --name-only <commit>`, puts every path in exactly one bucket, checks
that the buckets sum to the total, writes research/data/processed/coverage-audit.txt and
replaces the @@COVERAGE_TABLE@@ marker (or the previous table) in research/COVERAGE.md.
Exit code 1 if the sum does not match.
"""
import pathlib
import subprocess
import sys

BASE = "97ccf3a644bdf014e9c7d72c410ea82c9a0d83d9"
ROOT = pathlib.Path(__file__).resolve().parents[2]
BUCKETS = [
    ("app/src/main/cpp/whisper/", "vendored whisper.cpp / ggml", "NO", "third-party; transcription is out of scope"),
    ("app/src/main/cpp/enhance/rnnoise/", "vendored RNNoise", "SAMPLED", "`src/denoise.c` lines 326-505 read for the delay; rest not read"),
    ("app/src/main/cpp/", "own native code", "SAMPLED", "engine .cpp/.h, enhancer .cpp/.h, `jni_bridge.cpp`, `CMakeLists.txt` read in full; `whisper_bridge.cpp`, `VENDORING.md` not read; `wav_recorder.h` first 40 lines"),
    ("app/src/main/java/", "own Kotlin code", "SAMPLED", "audio, service, preferences and main view-model read; UI screens not read line by line"),
    ("app/src/main/res/", "resources", "NO", "icons, strings, themes; not part of the audio path"),
    ("app/src/test/", "unit tests", "NO", "checked only for dependence on changed defaults (grep)"),
    ("docs/", "in-repo prose", "SAMPLED", "ROADMAP, BUILD, HANDOFF, BUGS and audio-research-session2 read; `docs/research/` not read"),
    ("", "build files and everything else", "SAMPLED", "`app/build.gradle.kts`, manifest, `CMakeLists.txt`, README read"),
]


def main():
    files = subprocess.run(["git", "ls-tree", "-r", "--name-only", BASE], cwd=ROOT,
                           capture_output=True, text=True, check=True).stdout.split("\n")
    files = [f for f in files if f]
    counts = [0] * len(BUCKETS)
    for f in files:
        for i, (prefix, *_rest) in enumerate(BUCKETS):
            if f.startswith(prefix):
                counts[i] += 1
                break
    lines = ["| Bucket | Path prefix | Files | Analysed? | Where / why not |", "|---|---|---:|---|---|"]
    for (prefix, name, state, note), n in zip(BUCKETS, counts):
        lines.append(f"| {name} | `{prefix or '(rest)'}` | {n} | {state} | {note} |")
    total = sum(counts)
    lines.append(f"| SUM | | {total} | | must equal {len(files)} |")
    table = "\n".join(lines)
    out = ROOT / "research/data/processed/coverage-audit.txt"
    out.write_text(f"commit {BASE}\ntracked files {len(files)}\n{table}\n", encoding="utf-8")
    cov = ROOT / "research/COVERAGE.md"
    text = cov.read_text(encoding="utf-8")
    if "@@COVERAGE_TABLE@@" in text:
        text = text.replace("@@COVERAGE_TABLE@@", table)
    else:
        a = text.index("| Bucket | Path prefix |")
        b = text.index("\n\n", a)
        text = text[:a] + table + text[b:]
    cov.write_text(text, encoding="utf-8", newline="\n")
    print(table)
    print("tracked", len(files), "sum", total, "OK" if total == len(files) else "MISMATCH")
    return 0 if total == len(files) else 1


if __name__ == "__main__":
    sys.exit(main())
