plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.pocketdevstudio.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.pocketdevstudio.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "1.0.0"
    }

    // Release signing is supplied by CI secrets, never committed:
    //   PDS_KEYSTORE_PATH / PDS_KEYSTORE_PASSWORD / PDS_KEY_ALIAS / PDS_KEY_PASSWORD
    // When absent (local builds, forks) the release variant stays unsigned.
    val keystorePath = System.getenv("PDS_KEYSTORE_PATH")
    signingConfigs {
        if (!keystorePath.isNullOrBlank()) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("PDS_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("PDS_KEY_ALIAS")
                keyPassword = System.getenv("PDS_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (!keystorePath.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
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

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.documentfile)
    // PTY + terminal rendering (Apache-2.0), see docs/adr/0005
    implementation(libs.termux.terminal.emulator)
    implementation(libs.termux.terminal.view)
    // In-process Git (EPL-2.0), see docs/adr/0008
    implementation(libs.jgit)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
