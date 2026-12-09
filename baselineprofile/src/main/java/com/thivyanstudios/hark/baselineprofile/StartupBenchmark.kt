package com.thivyanstudios.hark.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Cold, warm and hot start, each with and without the Baseline Profile: the None-vs-Partial pair is
 * the proof the profile helps (roles/6-test/20). 10 iterations each; read the median.
 *
 *   gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest
 *       -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=Macrobenchmark
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test fun coldNoProfile() = start(StartupMode.COLD, CompilationMode.None())
    @Test fun coldWithProfile() = start(StartupMode.COLD, CompilationMode.Partial(BaselineProfileMode.Require))
    @Test fun warmNoProfile() = start(StartupMode.WARM, CompilationMode.None())
    @Test fun warmWithProfile() = start(StartupMode.WARM, CompilationMode.Partial(BaselineProfileMode.Require))
    @Test fun hotWithProfile() = start(StartupMode.HOT, CompilationMode.Partial(BaselineProfileMode.Require))

    private fun start(mode: StartupMode, compilation: CompilationMode) = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = compilation,
        startupMode = mode,
        iterations = 10,
        setupBlock = { pressHome() },
    ) {
        startActivityAndWait()
        waitForHome()
    }
}
