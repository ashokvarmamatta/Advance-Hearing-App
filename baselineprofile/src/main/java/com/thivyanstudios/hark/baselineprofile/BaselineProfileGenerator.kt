package com.thivyanstudios.hark.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates the app's Baseline Profile (and startup profile).
 *
 *   gradlew :app:generateReleaseBaselineProfile        (phone connected over adb, API 28+)
 *
 * Output: app/src/release/generated/baselineProfiles/baseline-prof.txt and startup-prof.txt.
 * "BUILD SUCCESSFUL" alone is not proof: check that file exists with many rules, and that
 * assets/dexopt/baseline.prof is inside the release APK (roles/6-test/20).
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(packageName = PACKAGE, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        waitForHome()
        scrollHome()
        visitSettings()
    }
}
