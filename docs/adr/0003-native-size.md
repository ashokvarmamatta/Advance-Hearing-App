# ADR 0003: one static native library, int8 RNNoise weights only

Date: 2026-12-09 · Status: accepted · Owners: burk (X1), valin (X2)

## Decision
- Oboe 1.10.0 is vendored (`cpp/third_party/oboe`, Apache-2.0) and linked statically into
  `libhark.so`, with `c++_static`. `liboboe.so` and `libc++_shared.so` are gone from the APK.
- Linked with `--gc-sections`, `--icf=all` and `--exclude-libs,ALL`, with hidden visibility, so
  only the JNI entry points are exported.
- RNNoise is built with `DISABLE_DEBUG_FLOAT` (its upstream default). Without it the library
  carried a float copy of every weight table next to the int8 one, and `compute_linear` preferred
  the float copy. That made up most of the 14.9 MB `.rodata`.
- Whisper loads its model from the file path instead of copying the whole file into a second buffer.

## Result
Three native libraries totalling 18.4 MB became one 5.18 MB library (see `audit/after-numbers.md`).
