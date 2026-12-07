import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("plugin.compose")
}

android {
    namespace = "org.quranreviewer.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "org.quranreviewer.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        // Where the app downloads the speech model on first launch. Filled by the
        // "Publish speech model" workflow.
        buildConfigField(
            "String",
            "MODEL_BASE_URL",
            "\"https://github.com/mmorsli/quran_memorization_reviewer/releases/download/model-v1\"",
        )
    }

    // Release signing comes from environment variables so no key is ever committed.
    val keystore = System.getenv("RELEASE_KEYSTORE_PATH")
    signingConfigs {
        if (keystore != null) {
            create("release") {
                storeFile = file(keystore)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystore != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        generateLocaleConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

// The Quran text is downloaded from Tanzil by tools/fetch_quran_text.sh, not committed.
val checkQuranText by tasks.registering {
    val text = file("src/main/assets/quran-uthmani.txt")
    doLast {
        if (!text.exists()) {
            throw GradleException("Missing ${text.path}. Run tools/fetch_quran_text.sh first.")
        }
    }
}
tasks.named("preBuild") { dependsOn(checkQuranText) }

dependencies {
    implementation(project(":speech"))
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.22.0")

    implementation(platform("androidx.compose:compose-bom:2025.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation("androidx.navigation:navigation-compose:2.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
