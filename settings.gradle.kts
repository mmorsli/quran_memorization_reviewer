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

// Pure Kotlin recitation-matching engine. No Android dependencies, so it can be
// tested on any computer. The Android app module will be added on top of it.
include(":matcher")
