cmake_minimum_required(VERSION 3.22.1)

project("hark")

# Required for Android 16KB page size compatibility.
# Size: drop unreferenced functions/data (--gc-sections), fold identical code (--icf), and keep
# static-library symbols (Oboe, libc++) out of the dynamic table.
set(CMAKE_SHARED_LINKER_FLAGS
    "${CMAKE_SHARED_LINKER_FLAGS} -Wl,-z,max-page-size=16384 -Wl,--gc-sections -Wl,--icf=all -Wl,--exclude-libs,ALL")
set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -ffunction-sections -fdata-sections")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -ffunction-sections -fdata-sections")

# Oboe, vendored and linked STATICALLY (third_party/oboe, 1.10.0). With ANDROID_STL=c++_static
# this removes liboboe.so and the 1.4 MB libc++_shared.so from the APK; libhark.so is the only
# native library that uses the C++ standard library, so a static STL is safe.
add_subdirectory(${CMAKE_CURRENT_SOURCE_DIR}/third_party/oboe ${CMAKE_CURRENT_BINARY_DIR}/oboe-bin)

# Set C++ standard
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Whisper.cpp configuration
set(WHISPER_DIR ${CMAKE_CURRENT_SOURCE_DIR}/whisper)
include_directories(${WHISPER_DIR})
include_directories(${WHISPER_DIR}/ggml-cpu)

# Noise-reduction stage. audio_enhancer wraps RNNoise (vendored below).
include_directories(${CMAKE_CURRENT_SOURCE_DIR}/enhance)
set(ENHANCE_SRCS ${CMAKE_CURRENT_SOURCE_DIR}/enhance/audio_enhancer.cpp)

# --- RNNoise (BSD-3): real-time neural denoiser ---------------------------
set(RNNOISE_DIR ${CMAKE_CURRENT_SOURCE_DIR}/enhance/rnnoise)
include_directories(${RNNOISE_DIR}/include ${RNNOISE_DIR}/src)
list(APPEND ENHANCE_SRCS
    ${RNNOISE_DIR}/src/denoise.c
    ${RNNOISE_DIR}/src/rnn.c
    ${RNNOISE_DIR}/src/pitch.c
    ${RNNOISE_DIR}/src/kiss_fft.c
    ${RNNOISE_DIR}/src/celt_lpc.c
    ${RNNOISE_DIR}/src/nnet.c
    ${RNNOISE_DIR}/src/nnet_default.c
    ${RNNOISE_DIR}/src/parse_lpcnet_weights.c
    ${RNNOISE_DIR}/src/rnnoise_data.c
    ${RNNOISE_DIR}/src/rnnoise_tables.c
)
# The 75 MB model table file doesn't benefit from optimisation; -O0 keeps the
# compiler fast and low-memory. (NEON is auto-used on arm64; no x86 RTCD.)
set_source_files_properties(${RNNOISE_DIR}/src/rnnoise_data.c PROPERTIES COMPILE_OPTIONS "-O0")

# --- Optional: WebRTC APM (BSD-3) — see VENDORING.md (not vendored yet) ----

# Source files for Whisper and GGML
set(WHISPER_SRCS
    ${WHISPER_DIR}/whisper.cpp
    ${WHISPER_DIR}/ggml.c
    ${WHISPER_DIR}/ggml-alloc.c
    ${WHISPER_DIR}/ggml-backend.cpp
    ${WHISPER_DIR}/ggml-quants.c
    ${WHISPER_DIR}/ggml-threading.cpp
    ${WHISPER_DIR}/ggml.cpp
    ${WHISPER_DIR}/gguf.cpp
    ${WHISPER_DIR}/ggml-backend-reg.cpp

    # CPU Backend
    ${WHISPER_DIR}/ggml-cpu/ggml-cpu.c
    ${WHISPER_DIR}/ggml-cpu/ggml-cpu.cpp
    ${WHISPER_DIR}/ggml-cpu/ops.cpp
    ${WHISPER_DIR}/ggml-cpu/traits.cpp
    ${WHISPER_DIR}/ggml-cpu/repack.cpp
    ${WHISPER_DIR}/ggml-cpu/hbm.cpp
    ${WHISPER_DIR}/ggml-cpu/binary-ops.cpp
    ${WHISPER_DIR}/ggml-cpu/unary-ops.cpp
    ${WHISPER_DIR}/ggml-cpu/vec.cpp
    ${WHISPER_DIR}/ggml-cpu/quants.c
    ${WHISPER_DIR}/ggml-backend-dl.cpp
)

# Architecture-specific GGML-CPU sources
if(CMAKE_SYSTEM_PROCESSOR MATCHES "aarch64|armv8-a|arm")
    list(APPEND WHISPER_SRCS
        ${WHISPER_DIR}/ggml-cpu/arch/arm/cpu-feats.cpp
        ${WHISPER_DIR}/ggml-cpu/arch/arm/quants.c
        ${WHISPER_DIR}/ggml-cpu/arch/arm/repack.cpp
    )
elseif(CMAKE_SYSTEM_PROCESSOR MATCHES "x86_64|i686")
    list(APPEND WHISPER_SRCS
        ${WHISPER_DIR}/ggml-cpu/arch/x86/cpu-feats.cpp
        ${WHISPER_DIR}/ggml-cpu/arch/x86/quants.c
        ${WHISPER_DIR}/ggml-cpu/arch/x86/repack.cpp
    )
endif()

# Build the main Hark engine
add_library(hark SHARED
    hark_audio_engine.cpp
    jni_bridge.cpp
    whisper_bridge.cpp
    ${ENHANCE_SRCS}
    ${WHISPER_SRCS}
)

# RNNoise is vendored and active. (WebRTC APM still optional — see VENDORING.md.)
# DISABLE_DEBUG_FLOAT: RNNoise's own default build. Without it every large layer is ALSO kept
# as float "debug" weights, and compute_linear() prefers them: ~10 MB of extra .rodata and the
# slower float path. With it, the network runs on the int8 weights (NEON), as upstream ships.
target_compile_definitions(hark PRIVATE HARK_USE_RNNOISE DISABLE_DEBUG_FLOAT)
# Only the JNI entry points (JNIEXPORT = default visibility) need to be exported.
set_target_properties(hark PROPERTIES C_VISIBILITY_PRESET hidden CXX_VISIBILITY_PRESET hidden
                      VISIBILITY_INLINES_HIDDEN ON)
# target_compile_definitions(hark PRIVATE HARK_USE_WEBRTC_APM)
# target_link_libraries(hark webrtc_apm)

# Add NEON support for ARM or AVX support for x86
if(CMAKE_SYSTEM_PROCESSOR MATCHES "aarch64|armv8-a")
    target_compile_options(hark PRIVATE -O3 -ffast-math -fno-finite-math-only)
    target_compile_definitions(hark PRIVATE
        GGML_USE_CPU
        GGML_USE_NEON
        WHISPER_VERSION=\"1.10.0\"
        GGML_VERSION=\"0.9.8\"
        GGML_COMMIT=\"unknown\"
    )
elseif(CMAKE_SYSTEM_PROCESSOR MATCHES "x86_64")
    # For emulators, we sometimes need to be careful with AVX
    target_compile_options(hark PRIVATE -O3 -ffast-math -fno-finite-math-only)
    target_compile_definitions(hark PRIVATE
        GGML_USE_CPU
        # Disable AVX/FMA explicitly if it's crashing
        # GGML_NO_ACCEL
        WHISPER_VERSION=\"1.10.0\"
        GGML_VERSION=\"0.9.8\"
        GGML_COMMIT=\"unknown\"
    )
else()
    target_compile_definitions(hark PRIVATE
        GGML_USE_CPU
        WHISPER_VERSION=\"1.10.0\"
        GGML_VERSION=\"0.9.8\"
        GGML_COMMIT=\"unknown\"
    )
endif()

target_link_libraries(hark
    oboe
    log
    android
    m
    dl
)