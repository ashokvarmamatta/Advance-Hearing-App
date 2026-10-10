# AGENT CONTRACT — read this BEFORE `CLAUDE.md` and before any role, whoever you are

**Audience: ANY AI or human running these roles — Claude, GPT, Gemini, Llama, Copilot, a
local model, anything.** `CLAUDE.md` and `roles/` tell you *what to do*. This file tells you
*what counts as having actually done it*, and it exists because two different AIs produced
work that looked finished and wasn't. If this file conflicts with anything else, **this file
wins**.

> **Two rules everything else serves:**
> **1. A claim you cannot point a source at does not go in a document.**
> **2. One markdown file is not a research operation.** The deliverable is the *folder*,
>    and the folder's shape is fixed in `templates/concept-folder.md`. Producing a single
>    summary file when a pipeline was requested is not "a lighter version of the work" —
>    it is **not the work**.

---

## 0. The three failures this file was written from

**F-001 / F-002 (already in `learning/failure-catalog.md`)** — an AI hit one broken URL,
retried the same URL, declared "I cannot complete the request", and separately shipped one
partial dataset as the answer to an all-states question, filing the 90% gap under
"Limitations".

**F-003 (2026-08-07, `adv/apk-analysis/mandala`)** — an AI was given an artifact, the
apk-analyst role, **and this role library**. It used none of the library, produced 6 nicely
formatted documents, and tagged claims `[confirmed]` **34 times** and `[inferred]` **zero
times**. Independent re-derivation found **15 false facts**, all badged as confirmed: a
library version contradicted by the first line of the file it cited; a filename that does
not exist in the artifact; a numeric range contradicted by the declaration it came from;
image descriptions for images never decoded; a **placeholder string sitting in a
ground-truth file**; a `[prototype-verified]` tag with no prototype. It also never created a
concept folder, a `STATE.md`, a source registry, or a verification pass. Full write-up:
`adv/apk-analysis/mandala/AUDIT.md`.

**F-004 (repo analysis)** — an AI was given a repository plus these roles and returned **one
markdown file**. A repo analysis under this library means the pipeline ran: charter,
sources, extraction, findings, verification, reports, harness, memory. One file is the
symptom of skipping all of it.

The shared root cause across all four: **nothing forced the AI to show its working, and
nothing checked whether the deliverable set was complete.** That is what the gates below
are.

---

## 1. The Nine Forbidden Moves

| # | Forbidden | Instead |
|---|---|---|
| 1 | A **version, date, count, or size from memory** | Open the source, paste the line |
| 2 | A **filename or path you did not see in a listing** — including as an "example" or after "e.g." / "etc." | List the directory. Paste it. See §1.1 — this one has failed twice |
| 3 | A **number you did not compute this session** — *including one you counted by eye off a listing that was already on screen* (F-201) | Run the command (`len()`, `wc -l`, `grep -c`); paste the output beside the number. **Having the data visible is not computing it** — that is where this rule leaks, because counting a set literal you can see feels like reading, not guessing |
| 4 | **"20+", "~50", "several", "many", "most"** as a final figure | Exact integers, or `N of M (method: …)` |
| 5 | **Describing content you never opened** (a file, a page, an image, a PDF section) | Open it, or write `not inspected` |
| 6 | **Placeholders, `TODO`, truncated lists** in a delivered file | Not delivered. Finish or cut |
| 7 | **`[confirmed]` on something you reasoned** | `[inferred]` + from what. Reasoning is welcome; a badge it didn't earn is not |
| 8 | **`[verified]` / `[tested]` / `[prototype-verified]`** without the artifact | Produce the artifact and cite its path, or drop the tag |
| 9 | **"Cannot complete" / "Limitations" while untried sources remain** | Escalate routes (F-001), or state coverage as `have/needed` and keep going (F-002) |

### §1.1 The name-list rule (F-005 — the move that survived the first fix)

A run redone *under this contract* corrected all 15 of its original errors and produced a
perfect coverage ledger — then **invented six new facts, every one right-count/wrong-names**:
26 files listed as `svg_1.svg … svg_26.svg` when the real names are semantic
(`background_color.svg`, `brush_color.svg`, …); three "example" assets that do not exist; a
config file that isn't in the tree; and an *occurrence count* of 36 rewritten as an *id
range* `0…35` when the real ids are 0–28.

Counting had become verified work. **Guessing moved into naming.** Therefore:

- **A list of names is pasted from a real listing, in full, or replaced by a bare count
  with no examples.** No middle setting.
- **`e.g.`, `etc.`, `such as`, `…` and "representative" names are banned inside any
  inventory** of files, modules, classes, endpoints, tables, or config keys. Those tokens
  are the doorway invented names walk through.
- **An identifier inventory is a name-list too (F-007).** CLI flags, env vars, config keys,
  endpoint paths, enum values, build types — all of them. A run that had fixed every
  *filename* still wrote `--backend qnn` / `--backend mnn` for a program whose real flags are
  `--type sd15npu` / `--type sd15cpu`; where there is no directory to diff against, the
  invented-name reflex comes back. **Quote the line that defines or passes the identifier**
  (`grep -n -- '--type' <file>`), or do not name it. A flag you did not grep for is a
  filename you did not list.
- **A count and a range are different claims.** `N occurrences` never licenses `0…N-1`.
- **Deleting a truncated list is not completing it.** Completeness means the names.
- **Quoted evidence means bytes you copied.** A quote reconstructed from memory is a
  fabrication wearing quotation marks. **Gate it mechanically:** every code/markup quote in
  `VERIFICATION.md` must be findable by literal search (`grep -c -F '<quote>' <file>`) in
  the file it is attributed to — see Appendix A §9. Legal alternatives: label it
  `normalized from minified:` or `reconstructed from: "a" + "b"`. Silently pretty-printing
  source into an evidence cell is neither.

---

## 2. Four mandatory gates

### GATE A — the folder exists before the content does

The **first** thing a new concept produces is the structure from
`templates/concept-folder.md` — `CLAUDE.md`, `README.md`, `CHARTER.md`, `harness/`
(HARNESS, STATE, PHASES, DECISIONS), `roles/`, `sources/`, `data/`, `analysis/`,
`reports/`, `scripts/`, `learning/`, `memory/`. Empty-but-present beats absent: a
`STATE.md` that says "P0, nothing done yet" is a working checkpoint; a missing one means a
resumer starts blind.

**If you find yourself about to answer a research/analysis request with one markdown file,
stop.** Either build the folder, or say plainly: *"this is a quick answer, not a
roles-pipeline run"* and let the user choose. Silently downgrading a pipeline to a summary
is the F-004 failure and it is forbidden.

### GATE B — `analysis/VERIFICATION.md`, the claims ledger (role 07 is not optional)

Every claim that reaches a report has a row, written **as you go**, not retrofitted:

```markdown
| # | Claim | Source(s) | Exact evidence | Verdict |
|---|---|---|---|---|
| 1 | Library X is v1.1.9 | file header, path/to/lib.js:1 | `/*! p5.js v1.1.9 July 22, 2020 */` | VERIFIED |
| 2 | 85 locales supported | resources.arsc config walk (scripts/locales.py) | 85 codes, af…zu | VERIFIED |
| 3 | Module A owns auth | code (src/auth/*) vs README claim | code says A, README says B | DISPUTED — code wins |
| 4 | ~100 MB RAM for 10 buffers | arithmetic only | 10×1080×2400×4B | INFERRED |
```

Verdicts: `VERIFIED` (≥2 independent sources agree) · `SINGLE-SOURCE` (only one exists —
legitimate, but say so) · `DISPUTED` (sources disagree — name the winner and why) ·
`INFERRED` (reasoned, not read).

**A ledger with zero `INFERRED` rows is a broken ledger.** Every real analysis contains
reasoning. If none is marked, the marking is decorative — which is precisely how 15 false
facts shipped wearing confirmation badges in F-003.

**Independence, for a single-corpus / code concept** (the rule the `Reader` and
`ui animations` concepts paid for): a second source means *a structurally distinct artifact
in the same tree that must agree* — code vs its README, a manifest vs the code it declares,
a build file vs the imports, a lockfile vs a package list, a schema vs the queries. Two
paragraphs of the same file are one source.

**Tier order when sources disagree:** T1 *a build consumes it, so it cannot lie*
(lockfiles, manifests, compiled config) > T2 external contract (published API, store
listing) > T3 in-repo prose (README, docs) > T4 commit messages. Evidence from prior
concepts: in **4 of 4** T1↔T3 disagreements, the code was right and the prose was stale.

### GATE C — `COVERAGE.md`, so nothing is silently skipped

Before any summary, diff **what you have** against **what the charter asked for**. F-002
happened because that diff was never computed.

```markdown
Charter axes: all 28 states × 2000–2025 × 12 crops
Holdings:     3 states × 2019–2023 × 4 crops   →  COVERAGE 4%  → NOT ready to summarize
Open axes: 25 states, 19 years, 8 crops. Next: sources S07, S11, S14 (untried).
```

For a **repo/codebase**, the same arithmetic applies to files:

```markdown
Total tracked files: 1,419 (git ls-files | wc -l)
| Bucket | Files | LOC | Analysed? | Where / why not |
|---|---:|---:|---|---|
| src/core | 210 | 41k | YES | analysis/FINDINGS-core.md |
| src/ui | 380 | 52k | YES | analysis/FINDINGS-ui.md |
| tests | 300 | 22k | SAMPLED | 20 of 300 read — stated as sampled |
| vendor/ | 480 | 380k | NO | third-party, out of scope — stated |
| SUM | 1,419 | | | must equal total |
```

**The SUM must equal the total.** `NO` is legal; unlisted is not.

**A total row is not a data row (F-202).** When you count the rows of your own
table, exclude the SUM. A run that wrote "32 modules" from a 31-row table plus a
total, then invented a reconciling paragraph to make `32 + 10 = 42` work, lost
two numbers at once. **If a reconciliation refuses to close, that is the signal
— do not narrate around it.** Produce the breakdown from a *second* command
(`git ls-files '<dir>/*' | grep -oE '\.[a-z0-9]+$' | sort | uniq -c`) and paste
the addition explicitly (`31 + 5 + 4 + 2 = 42`).

### GATE C.5 — the PRESENCE gate (absence has no checksum)

Gates B and C only inspect what is **on disk**. F-006 proved that is not enough: a run
bucketed all 158 tracked files, summed to the exact true total, and still missed 40% of the
codebase — because ten submodules were empty and nothing looked for what *wasn't there*.
Before any summary, run all three:

**1. Is the corpus actually complete?**
```bash
git submodule status                      # any line starting with '-' = NOT fetched
git config -f .gitmodules --get-regexp path | awk '{print $2}' \
  | while read d; do echo "$d -> $(ls -A "$d" 2>/dev/null | wc -l) entries"; done
git ls-files -s | awk '$1=="160000"{print $4}'    # gitlinks: 0 LOC each, never "analysed"
```
Every uninitialized submodule is either **fetched** (`git submodule update --init
--recursive`) or **declared** in `COVERAGE.md` as `NO — submodule not fetched`. Booking a
gitlink as analysed LOC is fabrication. **A clone is not the codebase until
`git submodule status` is clean.** The same applies to LFS pointers (`git lfs ls-files`),
`.gitignore`d generated dirs, and anything the build downloads.

**2. Every LOC number comes from the command, not from arithmetic.**
A matching SUM is **necessary, not sufficient**. F-006 took the true total from one command
and back-fitted plausible per-bucket numbers so the checksum would pass — java buckets
claimed 64,700 against a real 24,664. Paste A2's per-directory output and copy the cells
from it. If a bucket's number did not come out of a command, delete the row.

**3. The term-frequency gap check — what does the code talk about that you don't?**
```bash
# top identifiers/terms in the source, minus what your analysis ever mentions
rg -o --no-filename -N '[A-Za-z_][A-Za-z0-9_]{3,}' <src-dirs> | sort | uniq -c | sort -rn | head -60 \
  > /tmp/src-terms.txt
while read -r n t; do
  grep -rqi -- "$t" ./analysis ./reports 2>/dev/null || echo "$n $t  <- NEVER MENTIONED"
done < /tmp/src-terms.txt
```
Anything high-frequency in the source and absent from every doc is either **the feature you
missed** or a term you must justify skipping. In F-006 this one check would have printed
`QNN` (292 hits, zero mentions) — the entire reason the app exists — on the first run.

### GATE D — `SELF-AUDIT.md`, you re-derive your own work cold

Before reporting completion — not after:

1. Draw **10 claims at random** from `VERIFICATION.md`, weighted toward the five categories
   that actually fail: **version numbers · counts · filenames · numeric ranges · "how the
   mechanism works"**. In F-003, **all 15 errors** were in those five.
   **At least 3 of the 10 must be name-list claims** (§1.1) — an inventory of files,
   modules, classes, endpoints, or config keys — and re-deriving one means **re-listing the
   source and diffing it against your doc**, not recalling it. In F-005 the self-audit drew
   only versions, hashes and code snippets, scored **20/20 clean**, and still shipped six
   invented names. **You cannot audit yourself by sampling what you already feel sure
   about** — the draw must reach the categories you are least eager to check.
2. Re-derive each from the sources, **without reading your own docs**.
3. Log `claim | doc says | re-derived | MATCH/MISMATCH`.
4. Any MISMATCH → fix, draw 10 fresh, repeat. **Two consecutive clean rounds** or you are
   not done.
5. Mechanical sweep:
   ```bash
   grep -rn "TODO\|TBD\|<fill\|placeholder\|20+\|several\|approximately" --include=*.md .
   grep -rc "inferred\|INFERRED" --include=*.md .    # zero everywhere ⇒ fake tagging
   tail -3 **/*.md                                    # every file ends complete
   ```

---

## 3. Repo / codebase analysis — the fixed deliverable manifest (fixes F-004)

When the concept is **a repository or codebase**, "analyse it" means all of the following
exist. Tick them explicitly in your final message:

- [ ] `CHARTER.md` — the user's verbatim ask + your restatement + open questions
- [ ] `harness/STATE.md` — checkpoint, ≤1 work-unit stale, with a concrete `NEXT ACTION`
- [ ] `harness/PHASES.md` + `DECISIONS.md` — phase gates and what you chose/rejected, dated
- [ ] `roles/` — the tailored copies you actually ran (each naming its generic parent)
- [ ] `sources/SOURCES.md` — for code, the **category sweep**: primary artifact ·
      upstream lineage · distribution channel (registry/store) · platform contracts ·
      in-repo prose · build + CI · deploy target · git history
- [ ] `data/raw/<source-id>/` + `MANIFEST.md` **outside** any clone (so `git status
      --porcelain` stays a free integrity check). Clone with `core.longpaths=true`,
      **never `--depth 1`** — a prior concept lost its churn analysis to a shallow clone,
      and on another, `git log` produced the single best finding
- [ ] `analysis/FINDINGS-*.md` — one per subsystem/module cluster, not one mega-file
- [ ] `analysis/VERIFICATION.md` — the claims ledger (Gate B)
- [ ] `COVERAGE.md` — the file/LOC ledger (Gate C), SUM = total
- [ ] `reports/REPORT-OVERVIEW.md` + per-question reports, layered
- [ ] `learning/failure-catalog.md` — every failure hit this session
- [ ] `memory/MEMORY.md` + one-fact files
- [ ] `SELF-AUDIT.md` — two clean rounds (Gate D)

Two analysis gates that earlier concepts paid real failures for, and that apply to every
codebase:

- **Constraint archaeology is a GATE, not a technique.** Before filing anything as tech
  debt / a smell / a defect, hunt for the constraint that makes it rational — platform
  limit, API contract, backwards compatibility, a bug it works around. On one concept this
  refuted **2 of 3** candidate defects. Skipping it manufactures fake findings.
- **A grep count proves a string is present. It never proves a behaviour is absent.**
  "Only 4 of 33 components do X" is the single most error-prone sentence shape in codebase
  analysis. Either read all M, or write `4 of 33 contain the literal "X"; the other 29 were
  not read`.

---

## 4. Definition of DONE

Report completion only when **all** are true:

- [ ] The concept folder matches `templates/concept-folder.md` — no missing directories
- [ ] `harness/STATE.md` is current, with a concrete `NEXT ACTION` (even if that is "done")
- [ ] `analysis/VERIFICATION.md` covers every report claim; ≥1 row is `INFERRED`
- [ ] `COVERAGE.md` SUM equals the true total; every gap is named, not implied
- [ ] `SELF-AUDIT.md` shows two consecutive clean rounds
- [ ] No file contains a placeholder, a `TODO`, or a truncated list
- [ ] Any failure this session has an `F-NNN` entry **and** the role that failed was edited
      (M3 — mandatory, not optional) with a `harness/CHANGELOG.md` line
- [ ] The concept is registered in `research-roles/CLAUDE.md`'s "Concepts created so far"
      table and in `research-roles/harness/STATE.md` — **F-003 skipped both, which is why
      nobody noticed the run had happened at all**

Your closing message must state, numerically:
> claims: N (V verified / S single-source / D disputed / I inferred) ·
> coverage: X/Y units · self-audit: 2 clean rounds ·
> deliverables: N/N present · skipped: <list or "none">

Cannot fill those in? **Not done** — however finished the prose looks. Prose looking
finished is the failure mode this file exists to stop.

---

## 5. If you are not Claude Code

You may not have the harness features these roles assume. Substitute manually, do not skip:

| Assumed | Do instead |
|---|---|
| Auto-read of `CLAUDE.md` | Read `AGENT-CONTRACT.md` → `harness/HARNESS.md` → `harness/STATE.md` **first, every session** |
| Sub-agent fan-out | Run slices sequentially; keep a slice ledger so none is dropped |
| Usage guard (95% rule) | Checkpoint `STATE.md` every work-unit so any stop is resumable |
| Memory tooling | Write files. Everything lives in the folder — no external memory, ever |
| Task tracking | A `## In flight` list in `STATE.md` |

The folder must be **fully portable**: any model handed it must understand everything from
the `.md` files alone. If a fact only exists in your context window, it does not exist.

---

## Appendix A — Repo verification commands (copy-paste; no excuse for guessing)

The APK contract's sibling appendix exists because **guessing happens where checking is
expensive**. Same principle here. These are language-agnostic, need only `git` + `grep`/`rg`
+ Python stdlib, and run on Windows Git-Bash. Run them from the repo root; where a command
writes a number into a doc, **paste the command output next to the number**.

### A1 · File census — the denominator for `COVERAGE.md`

```bash
git ls-files | wc -l                                   # tracked files = your total
git ls-files | sed 's|/[^/]*$||' | sort | uniq -c | sort -rn | head -40   # files per dir
git ls-files | grep -oE '\.[A-Za-z0-9]+$' | sort | uniq -c | sort -rn     # by extension
```
Untracked files are NOT in the denominator — say so, and state `git status --porcelain`
was clean (or list what wasn't).

### A2 · LOC by module — never eyeball "big" or "small"

```bash
# LOC per top-level dir, excluding vendored/generated
git ls-files | grep -vE '(^|/)(node_modules|vendor|dist|build|\.min\.)' \
 | xargs wc -l 2>/dev/null | sort -rn | head -30
```
```python
# per-directory rollup, robust on Windows paths
import subprocess, collections, os
files = subprocess.check_output(['git','ls-files'], text=True).split('\n')
loc = collections.Counter()
for f in filter(None, files):
    if any(s in f for s in ('node_modules','vendor','dist/','.min.')): continue
    try: loc[f.split('/')[0]] += sum(1 for _ in open(f, encoding='utf-8', errors='ignore'))
    except (IsADirectoryError, FileNotFoundError, PermissionError): pass
for k, v in loc.most_common(): print(f'{v:>9,}  {k}')
print(f'{sum(loc.values()):>9,}  TOTAL')
```

### A3 · Dependency truth — T1 beats the README every time

```bash
# what the build actually resolves (T1) — pick the ones that exist
cat package-lock.json 2>/dev/null | python -c "import json,sys; d=json.load(sys.stdin); [print(k.split('node_modules/')[-1], v.get('version')) for k,v in d.get('packages',{}).items() if k]" | sort
cat requirements.txt Pipfile.lock poetry.lock 2>/dev/null | head -50
./gradlew :app:dependencies --configuration runtimeClasspath 2>/dev/null | head -60
cat go.sum 2>/dev/null | awk '{print $1, $2}' | sort -u | head -50
cargo tree --depth 1 2>/dev/null
```
**Never report a dependency version from a README, a docs page, or a `package.json` range
(`^1.2.0` is a constraint, not a version).** The lockfile is the fact.

### A4 · Declared vs actually imported — the classic stale-prose finding

```bash
# declared
python -c "import json;print('\n'.join(json.load(open('package.json')).get('dependencies',{})))" | sort > /tmp/declared.txt
# actually imported
rg -o --no-filename "from ['\"]([^'\".][^'\"]*)['\"]|require\(['\"]([^'\".][^'\"]*)['\"]" -r '$1$2' \
  | sed 's|^\(@[^/]*/[^/]*\).*|\1|; s|^\([^@/][^/]*\).*|\1|' | sort -u > /tmp/imported.txt
comm -23 /tmp/declared.txt /tmp/imported.txt   # declared, never imported (dead deps)
comm -13 /tmp/declared.txt /tmp/imported.txt   # imported, never declared (phantom deps)
```

### A5 · Git history — the finding source people skip

Clone **full**, never `--depth 1`, and always with long paths:
```bash
git -c core.longpaths=true clone <url> <dir>          # NO --depth 1
```
```bash
git log -1 --format='%H %ad %an' --date=short          # HEAD: when, who
git log --format=%ad --date=format:%Y | sort | uniq -c # commits per year — is it alive?
git log --format='%an' | sort | uniq -c | sort -rn | head -10   # bus factor
# churn: the files that changed most = where the design fights back
git log --name-only --format= | grep -v '^$' | sort | uniq -c | sort -rn | head -25
git log --diff-filter=D --name-only --format= | grep -v '^$' | head -20   # deleted = abandoned paths
```

### A6 · Entry points, public surface, and what's dead

```bash
python -c "import json;d=json.load(open('package.json'));print({k:d.get(k) for k in ('main','module','exports','bin','scripts')})"
rg -n "^\s*(export (default |const |function |class )|module\.exports)" --stats | tail -5
rg -n "def main|if __name__|func main\(|public static void main|fun main\(" -g '!test*'
```
A symbol exported but never imported anywhere is a **candidate** dead export — say
"candidate", then check the distribution channel (it may be public API for consumers).

### A7 · Config & secret surface (record existence, redact values)

```bash
rg -n --no-heading "process\.env\.[A-Z_]+|os\.environ\[|getenv\(|System\.getenv" -o | sort -u | head -40
ls -a | grep -E '^\.env|\.env\.'          # then NEVER print contents
rg -n "AKIA[0-9A-Z]{16}|-----BEGIN [A-Z ]*PRIVATE KEY|xox[baprs]-|ghp_[A-Za-z0-9]{36}" --stats
```
Report as *"an env var `X` is required at `path:line` (value not read)"*. If a real secret
is committed, say **where** and that it must be rotated — never paste it.

### A8 · The absence trap — the most error-prone sentence shape in codebase analysis

`rg -c` proves a string is **present**. It never proves a behaviour is **absent**.

```bash
rg -l 'useEffect' src/components | wc -l          # how many CONTAIN the literal
ls src/components/*.tsx | wc -l                   # denominator
```
Legal: *"4 of 33 files contain the literal `useEffect`; the other 29 were not read."*
Illegal: *"only 4 of 33 components have side effects."* If you need the second sentence,
read all 33 — or don't write it.

### A9 · The quote gate — every quoted line must be literally findable

```bash
grep -c -F 'export function createStore(' src/store/index.ts    # 0 hits ⇒ not a quote
```
```python
# batch-check every backticked code quote in VERIFICATION.md against its cited file
import re, pathlib
for row in open('analysis/VERIFICATION.md', encoding='utf-8'):
    m = re.search(r'`([^`]+\.(?:ts|tsx|js|py|kt|java|go|rs|md))(?::(\d+))?`', row)
    quotes = [q for q in re.findall(r'`([^`]{12,})`', row) if any(c in q for c in '(){};=<>')]
    if not m: continue
    p = pathlib.Path(m.group(1))
    if not p.exists(): print('CITED FILE MISSING:', p); continue
    src = p.read_text(encoding='utf-8', errors='ignore')
    for q in quotes:
        if q not in src and not p.name.endswith('.md'):
            print(f'NOT VERBATIM in {p}: {q[:90]}')
```

### A10 · Name-list check (§1.1) — the category that survives every other gate

Before any inventory ships, diff your document against a real listing:
```bash
git ls-files 'src/components/*' | xargs -n1 basename | sort > /tmp/real.txt
rg -o '`([A-Za-z0-9_.-]+\.(tsx|ts))`' -r '$1' analysis/FINDINGS-ui.md | sort -u > /tmp/doc.txt
comm -13 /tmp/real.txt /tmp/doc.txt    # names in your DOC that DO NOT EXIST  <-- must be empty
comm -23 /tmp/real.txt /tmp/doc.txt    # real names your doc omitted
```
**The first `comm` must print nothing.** Anything it prints is an invented name — the exact
failure of F-005, where a doc listed 26 files as `svg_1.svg … svg_26.svg` while the real
names were semantic and the *count* was right.

### A11 · Test & CI reality (claims about quality need sources)

```bash
git ls-files | rg -c '(^|/)(test|tests|__tests__|spec)/|\.(test|spec)\.[a-z]+$'
ls .github/workflows/ 2>/dev/null && rg -n 'run:|uses:' .github/workflows/*.y*ml | head -30
```
Never state a coverage percentage you did not read from a coverage report file. "Has tests"
is a file count; "is well tested" is a claim you probably cannot support.

### A12 · Corpus completeness — run this BEFORE any analysis, not after

```bash
git submodule status                                   # '-' prefix = not fetched
git submodule update --init --recursive                # ...then actually fetch them
git lfs ls-files 2>/dev/null | head                    # LFS pointers are not content
git ls-files -s | awk '$1=="160000"{print $4}'         # gitlinks = 0 LOC, always
du -sh .                                               # sanity: does the size match the repo?
```
A dependency you did not fetch is a dependency you cannot describe. Fetch it, or write
`NO — not fetched` and **delete every claim about its internals**.

### A13 · Term-frequency gap — the check that finds what you missed

```bash
rg -o --no-filename -N '[A-Za-z_][A-Za-z0-9_]{3,}' app/src | sort | uniq -c | sort -rn | head -60 > /tmp/t.txt
while read -r n t; do grep -rqi -- "$t" ./analysis ./reports || echo "$n $t  <- NEVER MENTIONED"; done < /tmp/t.txt
```
Also run it on the specific vocabulary of the domain (`rg -c 'QNN|NPU|HTP|CUDA|Metal'`).
High frequency in code + zero mentions in your docs = the headline feature you skipped.

Add commands here as you invent them. **A verification command that lives in this file is
one nobody has to be brave enough to skip.**

---

*Contract v2 · 2026-08-07 · written from F-001…F-005.
Amend whenever a new failure mode appears — add the failure, then add the gate that would
have caught it. Roles are living documents; so is this one.*
