    // Top-level build file where you can add configuration options common to all sub-projects/modules.

    buildscript {
        dependencies {
            classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.10")
        }
    }

    plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false

    // ЛР5: Kotlin Symbol Processing для Room.
    alias(libs.plugins.ksp) apply false

    id("com.google.gms.google-services") version "4.5.0" apply false
}