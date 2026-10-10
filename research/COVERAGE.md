# COVERAGE — hearing-audio (Gate C)

## Research coverage against the charter
Charter axes: RQ1-RQ8. Holdings on 2026-10-10: 0 of 8 research questions answered from
external sources. 17 unverified leads registered, 0 opened, 0 acquired. NOT ready to
summarise; no report has been written.

## Audit coverage of the app's own code (the only analysis done so far)
Denominator: tracked files at commit `97ccf3a644bdf014e9c7d72c410ea82c9a0d83d9`
printed 293 (`git ls-tree -r --name-only <commit> | wc -l`). Buckets below come from `scripts/coverage_audit.py`; its output is pasted in
`data/processed/coverage-audit.txt` and the table is copied from it.

| Bucket | Path prefix | Files | Analysed? | Where / why not |
|---|---|---:|---|---|
| vendored whisper.cpp / ggml | `app/src/main/cpp/whisper/` | 78 | NO | third-party; transcription is out of scope |
| vendored RNNoise | `app/src/main/cpp/enhance/rnnoise/` | 32 | SAMPLED | `src/denoise.c` lines 326-505 read for the delay; rest not read |
| own native code | `app/src/main/cpp/` | 9 | SAMPLED | engine .cpp/.h, enhancer .cpp/.h, `jni_bridge.cpp`, `CMakeLists.txt` read in full; `whisper_bridge.cpp`, `VENDORING.md` not read; `wav_recorder.h` first 40 lines |
| own Kotlin code | `app/src/main/java/` | 50 | SAMPLED | audio, service, preferences and main view-model read; UI screens not read line by line |
| resources | `app/src/main/res/` | 83 | NO | icons, strings, themes; not part of the audio path |
| unit tests | `app/src/test/` | 2 | NO | checked only for dependence on changed defaults (grep) |
| in-repo prose | `docs/` | 12 | SAMPLED | ROADMAP, BUILD, HANDOFF, BUGS and audio-research-session2 read; `docs/research/` not read |
| build files and everything else | `(rest)` | 27 | SAMPLED | `app/build.gradle.kts`, manifest, `CMakeLists.txt`, README read |
| SUM | | 293 | | must equal 293 |

Read in full for the audit: the two engine files, the enhancer wrapper, `jni_bridge.cpp`,
`AudioEngine.kt`, `AudioStreamingService.kt`, `MainViewModel.kt`, `UserPreferences.kt`,
`AndroidManifest.xml`, `app/build.gradle.kts`, and lines 326-505 of the vendored
`denoise.c`. Everything else in the "own code" buckets was listed but not read line by
line, and nothing is claimed about it.
