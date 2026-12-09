# ADR 0001: Koin, Navigation 3 and the standing package layout

Date: 2026-12-09 · Status: accepted · Owner: boyar (role 10), review: fagan

## Context
The roles library (`4-architect/10`) makes Koin, Navigation 3 and the
`core/ di/ data/ domain/ presentation/` layout the default for every project. This app was on
Hilt, Navigation Compose 2 (string routes) and a `ui/` package with one shared MainViewModel.

## Decision
- **Koin 4.2.2** replaces Hilt. The graph is in `di/AppModules.kt`; `KoinModulesTest` runs
  `verify()` over it, which replaces Hilt's compile-time graph check. KSP now runs for Room only.
- **Navigation 3 1.2.2**: `@Serializable` `HarkRoute` keys, `rememberNavBackStack`, `NavDisplay`.
  The stack is always `[Home]` or `[Home, tab]`, so a tab cannot get trapped under another one.
- **Per-screen ViewModel and sealed `XxxUiState`** in `presentation/<screen>/`, each screen split
  into a `XxxRoute` (wires the ViewModel) and a stateless screen with previews.
- **Exceptions, on purpose:**
  1. `AudioEngine` stays in `com.thivyanstudios.hark.audio`. The JNI functions in `jni_bridge.cpp`
     and `whisper_bridge.cpp` are named after that class; moving it breaks every native call.
  2. ViewModels are scoped to the Activity, not to back-stack entries
     (`lifecycle-viewmodel-navigation3` not used). With four top-level tabs that are re-entered
     constantly, entry scoping would rebuild Settings from DataStore on each visit, which the
     library's own "Preference / Settings warmth" gate forbids.

## Consequences
No annotation processing for DI (faster builds). Graph errors surface in a unit test rather than at
compile time.
