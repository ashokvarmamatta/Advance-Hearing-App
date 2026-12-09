# ADR 0002: no HTTP client library

Date: 2026-12-09 · Status: accepted · Owner: boyar (role 10), review: fagan

## Context
The only network use is downloading a Whisper model file (one HTTPS GET of a public file,
31 to 550 MB) from Hugging Face. The app used OkHttp for that. The library's standing stack says
Ktor "only when the app is networked".

## Decision
Use `java.net.HttpURLConnection` (`data/whisper/WhisperModelManager.kt`). The download writes to
`<model>.part`, checks the byte count against `Content-Length`, then renames it into place.
Cancellation is cooperative, and progress updates are throttled to about 100 per download.

## Consequences
OkHttp and Okio are gone from the APK, and Ktor is never added. If the app later gains a real
API (auth, JSON, retries), adopt Ktor then, per the library.
