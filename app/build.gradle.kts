plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    // Screenshots of the screens (app/src/test/.../ScreenshotTest.kt), only when run with -Pscreenshots=1.
    id("app.cash.paparazzi")
}

android {
    namespace = "ro.belot.score"
    compileSdk = 35

    defaultConfig {
        applicationId = "ro.belot.score"
        minSdk = 24
        targetSdk = 35
        versionCode = 11
        versionName = "2.0"
    }

    signingConfigs {
        // A fixed key kept in the repo so every build can be installed over the previous one.
        create("shared") {
            storeFile = file("belot.keystore")
            storePassword = "belotscore"
            keyAlias = "belot"
            keyPassword = "belotscore"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("shared")
        }
        debug {
            signingConfig = signingConfigs.getByName("shared")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

tasks.withType<Test>().configureEach {
    systemProperty("screenshots", project.findProperty("screenshots")?.toString() ?: "")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    testImplementation("junit:junit:4.13.2")
}
