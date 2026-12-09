@file:Suppress("UnstableApiUsage")

import java.util.Properties
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import org.gradle.process.ExecOperations
import com.android.build.api.dsl.ApplicationExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.ksp)
}

// Read version properties
val versionPropertiesFile = file("version.properties")
if (!versionPropertiesFile.exists()) {
    throw GradleException("version.properties not found in ${versionPropertiesFile.absolutePath}")
}
val versionProperties = Properties()
versionPropertiesFile.inputStream().use {
    versionProperties.load(it)
}

val appVersionCode = versionProperties.getProperty("APP_VERSION_CODE", "1").toInt()
val appVersionName: String = versionProperties.getProperty("APP_VERSION_NAME", "0.1.0")

configure<ApplicationExtension> {
    namespace = "com.thivyanstudios.hark"
    compileSdk {
        version = release(37) { minorApiLevel = 2 } // current Android 17 minor (37.2)
    }
    // Pin to the installed side-by-side NDK (needed for the CMake/native build).
    ndkVersion = "29.0.14206865"

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    defaultConfig {
        // New, distinct app identity. The Kotlin/JNI source package stays
        // com.thivyanstudios.hark (see `namespace` above) so the native JNI
        // bindings (Java_com_thivyanstudios_hark_*) remain valid; only the
        // installable applicationId changes.
        applicationId = "com.thivyanstudios.advancehearing"
        minSdk = 28
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName

        // Default status for debug builds
        buildConfigField("String", "BUILD_STATUS", "\"Release-Candidate\"")
        
        externalNativeBuild {
            cmake {
                arguments("-DANDROID_STL=c++_static")  // Oboe is built from source into libhark.so
            }
        }

        // Ship arm64 only: it's the target device, avoids building the large RNNoise
        // model for x86 emulator ABIs, and keeps the APK/native build size down.
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // For builds from the MAIN branch
            buildConfigField("String", "BUILD_STATUS", "\"Stable-Release\"")
        }
        create("beta") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            // For builds from the BETA branch
            buildConfigField("String", "BUILD_STATUS", "\"Pre-Release\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    // The app ships English only: drop library translations (material3, core, ...) from
    // resources.arsc.
    androidResources {
        localeFilters += listOf("en")
    }

    buildFeatures {
        viewBinding = false
        compose = true
        buildConfig = true
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    // Installs the Baseline Profile at install time (sideloads too), so startup code is
    // precompiled instead of interpreted on first launches. Profile from :baselineprofile.
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))

    // Compose UI. No AppCompat / com.google.android.material: the window theme is a platform
    // theme and every screen is Compose (see res/values/themes.xml).
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    // R8 keeps only the ~33 icons actually referenced; the rest never reach the APK.
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Navigation 3 (roles/4-architect/10 standing architecture)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.kotlinx.serialization.core) // @Serializable NavKeys for rememberNavBackStack

    // DI: Koin (no annotation processor; replaces Hilt)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    // Storage
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Model download uses java.net.HttpURLConnection: one GET of a public file does not
    // justify an HTTP client library (OkHttp removed).

    testImplementation(libs.junit)
    testImplementation(libs.turbine)
    testImplementation(libs.mockito.kotlin)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(platform(libs.koin.bom))
    testImplementation(libs.koin.test.junit4)

    debugImplementation(libs.androidx.ui.tooling)
}

// ---------------------------------------------------------------------------------------------
// Native DSP unit tests (cpp/tests/unit_tests.cpp). There is no host C++ compiler on the build
// machine, so the tests are built with the NDK for arm64 and run on a phone over adb:
//
//     gradlew runNativeUnitTests -Pdevice=<adb serial>      (or set ANDROID_SERIAL)
//
// Nothing is installed: the binary goes to /data/local/tmp and is removed afterwards.
// The task fails if any test fails ("UNIT_TESTS n passed, m failed").
// ---------------------------------------------------------------------------------------------
abstract class RunNativeUnitTests @Inject constructor(
    private val execOps: ExecOperations,
) : DefaultTask() {
    @get:InputFile abstract val binary: RegularFileProperty
    @get:Input abstract val adbPath: Property<String>
    @get:Input @get:Optional abstract val serial: Property<String>

    @TaskAction
    fun runTests() {
        val device = serial.orNull
            ?: throw GradleException("Name the device: -Pdevice=<adb serial> (see `adb devices`).")
        val remote = "/data/local/tmp/hark_unit_tests"
        fun adb(vararg a: String): Pair<Int, String> {
            val buf = ByteArrayOutputStream()
            val r = execOps.exec {
                commandLine(adbPath.get(), "-s", device, *a)
                standardOutput = buf; errorOutput = buf; isIgnoreExitValue = true
            }
            return r.exitValue to buf.toString()
        }
        val (pushCode, pushOut) = adb("push", binary.get().asFile.path, remote)
        if (pushCode != 0) throw GradleException("adb push failed (is $device connected?):\n$pushOut")
        val (code, text) = try {
            adb("shell", "chmod 755 $remote && $remote")
        } finally {
            adb("shell", "rm -f $remote")
        }
        logger.lifecycle(text.trim())
        if (code != 0 || !text.contains(" 0 failed")) throw GradleException("Native unit tests failed (exit $code).")
    }
}

val nativeTestsDir = layout.buildDirectory.dir("native-tests")
val nativeSdkDir = androidComponents.sdkComponents.sdkDirectory
val nativeCmakeBin = nativeSdkDir.map { it.dir("cmake/3.22.1/bin") }

val configureNativeUnitTests = tasks.register<Exec>("configureNativeUnitTests") {
    group = "verification"
    description = "Configures the C++ DSP unit-test build (NDK, arm64)."
    val ndkVer = android.ndkVersion
    val sdk = nativeSdkDir.get().asFile
    val cmakeBin = nativeCmakeBin.get().asFile
    executable = File(cmakeBin, "cmake").path
    args("-S", file("src/main/cpp/tests").path, "-B", nativeTestsDir.get().asFile.path,
        "-G", "Ninja", "-DCMAKE_MAKE_PROGRAM=${File(cmakeBin, "ninja").path}",
        "-DCMAKE_TOOLCHAIN_FILE=${File(sdk, "ndk/$ndkVer/build/cmake/android.toolchain.cmake").path}",
        "-DANDROID_ABI=arm64-v8a", "-DANDROID_PLATFORM=android-28", "-DANDROID_STL=c++_static",
        "-DCMAKE_BUILD_TYPE=Release")
    inputs.file("src/main/cpp/tests/CMakeLists.txt")
    outputs.file(nativeTestsDir.map { it.file("build.ninja") })
}

val buildNativeUnitTests = tasks.register<Exec>("buildNativeUnitTests") {
    group = "verification"
    description = "Builds the C++ DSP unit tests with the NDK (arm64)."
    dependsOn(configureNativeUnitTests)
    executable = File(nativeCmakeBin.get().asFile, "cmake").path
    args("--build", nativeTestsDir.get().asFile.path, "--target", "unit_tests")
    inputs.dir("src/main/cpp/tests"); inputs.dir("src/main/cpp/dsp"); inputs.dir("src/main/cpp/enhance")
    outputs.file(nativeTestsDir.map { it.file("unit_tests") })
}

tasks.register<RunNativeUnitTests>("runNativeUnitTests") {
    group = "verification"
    description = "Runs the C++ DSP unit tests on a connected phone (-Pdevice=<serial> or ANDROID_SERIAL)."
    dependsOn(buildNativeUnitTests)
    binary.set(nativeTestsDir.map { it.file("unit_tests") })
    adbPath.set(androidComponents.sdkComponents.adb.map { it.asFile.path })
    serial.set(providers.gradleProperty("device").orElse(providers.environmentVariable("ANDROID_SERIAL")))
}
