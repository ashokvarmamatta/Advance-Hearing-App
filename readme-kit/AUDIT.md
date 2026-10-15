# AUDIT (role 06, 2026-10-15)

## verify_readme.py
```
links/images: 22 total, 15 local, 126 KB of images
code blocks: 5 tagged and checked, 0 drifted, 0 unreadable excerpt(s), 2 untagged (add a // File.ext)
PASS — 0 failure(s), 0 warning(s)
```
With `--online`: 1 warning, `https://github.com/ashokvarmamatta/Advance-Hearing-App/releases` unreachable
anonymously (the repo is private). Checked with `gh release view v1.3.0`: the release exists with
`AdvanceHearing-v1.3.0.apk`, 93,297,832 bytes. The two untagged blocks are the signal-flow diagram and the
build commands.

## Claim pass
| Claim | Evidence | Verdict |
|---|---|---|
| Android 9+, arm64 only | `app/build.gradle.kts` minSdk 28, `abiFilters += listOf("arm64-v8a")` | fact |
| Slider ranges and defaults | `Constants.kt` (boost 0..24, default 12), `HomeScreen.kt` (mic -20..50), `AudioStreamingService.kt` (`extraLoudness * 6f`), `speech_chain.h` constants | fact |
| Permissions list | `AndroidManifest.xml` uses-permission lines (10) | fact |
| Only network use is the model download | `OkHttpClient` appears only in `WhisperModelManager.kt` (grep) | fact, within the Kotlin code |
| 87.4 % / 23,693 vs 2.5 % / 45,127 frames/s | `research/data/processed/A06-denoiser-bypass.txt` | fact (measured) |
| 15.3 → 0.7 dB ripple; -60.6 → -41.1 dBFS; 34.1 → 11.6 dB; peak -1.01 dBFS | `research/data/processed/A01-harness-results.txt` | fact (offline harness, synthetic scene) |
| own voice 0.6 dB / 6.2 dB | `research/data/processed/A03-harness-results.txt` | fact (offline harness) |
| Worker thread keeps up on a phone | none | NOT claimed — README says not yet measured |
| RNNoise three 384-unit GRU layers | `rnnoise/src/rnnoise_data.h` GRU1/2/3_OUT_SIZE 384 | fact |
| 724,231-line weight table | `repo_facts.py` biggest-files list | fact |
| Model sizes 31 / 77 / 77 / 550 MB | `WhisperModelManager.kt` `sizeBytes` | fact |
| Line counts in Structure | `wc -l` on each file, 2026-10-15 | fact |
| BSD 3-Clause, HARK by Thivyan Pillay | `LICENSE` | fact (old README said MIT: corrected) |
| "MVVM", "Clean Architecture" | not written; README states Compose + Hilt + Room + DataStore, all present per `repo_facts.py` | — |

## Surprises routed to the user
- whisper.cpp / ggml is vendored without its licence file; the README says so.
- `main` (the default branch) is at v1.1.0; this README lives on `fix/audio-audit-v1.4.0`.
- The latest release (v1.3.0) predates every v1.4.0 fix; the README says so rather than linking it as current.
