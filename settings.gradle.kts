pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
    }
}

rootProject.name = "quran-memorization-reviewer"

// Pure Kotlin modules: no Android dependencies, so they build and test on any computer.
include(":matcher") // compares a recitation with the expected text
include(":speech") // audio features and speech model runner

// The Android app. Set SKIP_ANDROID=1 to work on the pure Kotlin modules without the
// Android SDK installed.
val skipAndroid = System.getenv("SKIP_ANDROID") == "1"
if (!skipAndroid) include(":app")
