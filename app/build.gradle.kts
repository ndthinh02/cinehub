plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    id("androidx.baselineprofile")
}

composeCompiler {
    reportsDestination = layout.buildDirectory.dir("compose-reports")
    metricsDestination = layout.buildDirectory.dir("compose-metrics")
}

baselineProfile {
    saveInSrc = true
    automaticGenerationDuringBuild = false
    filter { include("com.example.cinehub.**") }
}

val kkphimMetadata = providers.gradleProperty("cinehub.kkphim.metadataApproved").map(String::toBoolean)
val kkphimImages = providers.gradleProperty("cinehub.kkphim.imagesApproved").map(String::toBoolean)
val kkphimPlayback = providers.gradleProperty("cinehub.kkphim.playbackEnabled").map(String::toBoolean)

android {
    namespace = "com.example.cinehub"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.cinehub"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "KKPHIM_METADATA_APPROVED", kkphimMetadata.orElse(false).get().toString())
        buildConfigField("boolean", "KKPHIM_IMAGES_APPROVED", kkphimImages.orElse(false).get().toString())
        buildConfigField("boolean", "KKPHIM_PLAYBACK_ENABLED", "false")
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "KKPHIM_METADATA_APPROVED", kkphimMetadata.orElse(true).get().toString())
            buildConfigField("boolean", "KKPHIM_IMAGES_APPROVED", kkphimImages.orElse(true).get().toString())
            buildConfigField("boolean", "KKPHIM_PLAYBACK_ENABLED", kkphimPlayback.orElse(true).get().toString())
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    baselineProfile(project(":baselineprofile"))
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.coil.okhttp)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.hls)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.cast)
    implementation(libs.androidx.mediarouter)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
