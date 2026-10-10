---
name: build-environment
description: Toolchain facts observed on this machine on 2026-10-10
---
- The only Android Studio JBR found was `C:\Users\DELL\AppData\Local\Programs\Android Studio 2\jbr`
  and `java -version` there printed `openjdk version "25.0.4"`; `gradle/gradle-daemon-jvm.properties`
  asks for a JetBrains 21 daemon toolchain.
- NDK `29.0.14206865` and CMake `3.22.1` are installed under the Android SDK.
- There is no host C/C++ compiler on the PC, so the harness is built for arm64 with the
  NDK and run on the phone over adb in `/data/local/tmp`.
- `docs/learning/HANDOFF.md` in the app repo names `Android Studio 4` and JDK 21; that was
  not what was on disk this session.
