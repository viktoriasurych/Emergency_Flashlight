plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)


    alias(libs.plugins.ksp)

    id("com.google.gms.google-services")



}

android {
    namespace = "com.example.emergency_flashlight"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.emergency_flashlight"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // ЛР3:
    // Firebase
    implementation(
        platform("com.google.firebase:firebase-bom:35.1.0")
    )

    // Realtime Database
    implementation(
        "com.google.firebase:firebase-database"
    )

    // ЛР5:
    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // ЛР5: бібліотека для LineChart
    implementation(
        "com.github.PhilJay.MPAndroidChart:MPChartLib:v4.0.1"
    )

    // ЛР6: TensorFlow Lite
    implementation(
        "org.tensorflow:tensorflow-lite:+"
    )


    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}