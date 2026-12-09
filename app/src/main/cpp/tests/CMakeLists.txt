cmake_minimum_required(VERSION 3.22.1)

# Standalone build of the DSP unit tests (unit_tests) and the offline WAV harness
# (dsp_offline_test). Built with the NDK for the phone and run over adb by
# `gradlew runNativeUnitTests` (app/build.gradle.kts). See README.md.
project(hark_dsp_tests C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(CPP_DIR ${CMAKE_CURRENT_SOURCE_DIR}/..)
set(RNNOISE_DIR ${CPP_DIR}/enhance/rnnoise)

add_executable(dsp_offline_test
    dsp_offline_test.cpp
    ${CPP_DIR}/enhance/audio_enhancer.cpp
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
set_source_files_properties(${RNNOISE_DIR}/src/rnnoise_data.c PROPERTIES COMPILE_OPTIONS "-O0")

target_include_directories(dsp_offline_test PRIVATE
    ${CPP_DIR}/enhance ${RNNOISE_DIR}/include ${RNNOISE_DIR}/src)
target_compile_definitions(dsp_offline_test PRIVATE HARK_USE_RNNOISE DISABLE_DEBUG_FLOAT)  # same as the app
# Same optimisation flags as the app's native library.
target_compile_options(dsp_offline_test PRIVATE -O3 -ffast-math -fno-finite-math-only)
target_link_libraries(dsp_offline_test log m)

# ---- unit tests (run by gradlew runNativeUnitTests) ----
add_executable(unit_tests
    unit_tests.cpp
    ${CPP_DIR}/enhance/audio_enhancer.cpp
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
target_include_directories(unit_tests PRIVATE
    ${CPP_DIR} ${CPP_DIR}/enhance ${RNNOISE_DIR}/include ${RNNOISE_DIR}/src)
target_compile_definitions(unit_tests PRIVATE HARK_USE_RNNOISE DISABLE_DEBUG_FLOAT)  # same as the app
target_compile_options(unit_tests PRIVATE -O3 -ffast-math -fno-finite-math-only -Wall -Wextra)
target_link_libraries(unit_tests log m)
