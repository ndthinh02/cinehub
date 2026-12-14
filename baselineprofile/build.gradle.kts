plugins {
    id("com.android.test")
    id("androidx.baselineprofile")
}

android {
    namespace = "com.example.cinehub.baselineprofile"
    compileSdk { version = release(37) }
    targetProjectPath = ":app"
    defaultConfig {
        minSdk = 28
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

baselineProfile {
    useConnectedDevices = true
}

// These configurations install the target APK. The app packages its own runtime dependencies.
configurations.configureEach {
    if (name.endsWith("TestedApks")) isTransitive = false
}

dependencies {
    implementation("androidx.benchmark:benchmark-macro-junit4:1.5.0")
    implementation(libs.androidx.junit)
}

