import com.android.build.api.dsl.TestExtension

// Macrobenchmark + Baseline Profile generator for :app (roles/6-test/20, roles/4-architect/11).
// Everything here runs ON A DEVICE; nothing runs in a normal build.
plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.baselineprofile)
}

configure<TestExtension> {
    namespace = "com.thivyanstudios.hark.baselineprofile"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        minSdk = 28
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    targetProjectPath = ":app"
}

// Generate on the phone connected over adb (no Gradle-managed emulator).
baselineProfile {
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.junit)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}
