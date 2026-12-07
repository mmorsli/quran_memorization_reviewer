buildscript {
    repositories {
        google()
        mavenCentral()
    }
    // The Android Gradle Plugin sits on the root classpath (shared with the Kotlin
    // plugins) only when the app module is part of the build.
    if (System.getenv("SKIP_ANDROID") != "1") {
        dependencies {
            classpath("com.android.tools.build:gradle:8.11.1")
        }
    }
}

plugins {
    kotlin("jvm") version "2.1.0" apply false
    kotlin("android") version "2.1.0" apply false
    kotlin("plugin.compose") version "2.1.0" apply false
}
