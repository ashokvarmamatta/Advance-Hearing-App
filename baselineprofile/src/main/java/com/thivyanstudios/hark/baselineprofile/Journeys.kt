package com.thivyanstudios.hark.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until

const val PACKAGE = "com.thivyanstudios.advancehearing"
private const val WAIT_MS = 5_000L

/*
 * User journeys shared by the profile generator and the benchmarks.
 *
 * None of them presses the Start button: starting a session turns on the microphone and plays
 * sound, which must never happen on the phone without the owner saying so. The audio path is
 * native code (libhark.so) and gains nothing from a Baseline Profile anyway; these journeys cover
 * the Kotlin/Compose code a profile does speed up: startup, Home, Settings.
 */

/** Waits for Home (its bottom-bar "Stream" label) after a launch. */
fun MacrobenchmarkScope.waitForHome() {
    device.wait(Until.hasObject(By.text("Stream")), WAIT_MS)
}

/** Scrolls Home's controls down and back up. */
fun MacrobenchmarkScope.scrollHome() {
    val list = device.findObject(By.scrollable(true)) ?: return
    list.setGestureMargin(device.displayWidth / 5)
    list.fling(Direction.DOWN)
    device.waitForIdle()
    list.fling(Direction.UP)
    device.waitForIdle()
}

/** Opens Settings, scrolls through it, and comes back to Home. */
fun MacrobenchmarkScope.visitSettings() {
    device.findObject(By.text("Settings"))?.click() ?: return
    device.wait(Until.hasObject(By.text("SETTINGS")), WAIT_MS)
    device.findObject(By.scrollable(true))?.let { list ->
        list.setGestureMargin(device.displayWidth / 5)
        list.fling(Direction.DOWN)
        device.waitForIdle()
        list.fling(Direction.UP)
        device.waitForIdle()
    }
    device.findObject(By.text("Stream"))?.click()
    waitForHome()
}
