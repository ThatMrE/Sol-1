plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.thatmre.sol1"
    // Google Play requires new apps to target Android 16 (API 36).
    compileSdk = 36

    defaultConfig {
        applicationId = "com.thatmre.sol1"
        minSdk = 31
        targetSdk = 36
        // Play needs a higher versionCode for every upload, and sideloaded APKs install more cleanly
        // when it goes up too. CI's run number does that; the offset clears the old workflow's runs.
        val run = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0
        versionCode = 100 + run
        versionName = "1.1.$run"
    }

    // Every build, on any machine, is signed with this one key, so a new APK installs over the old
    // one and keeps your trackers. Android refuses an update signed with a different key, and CI
    // used to make a fresh debug key on every run. It is a debug key and its password is public:
    // it identifies builds of this repository, it is not a secret.
    signingConfigs {
        getByName("debug") {
            storeFile = rootProject.file("sol1-debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        // The Play upload key. It is never in the repository: CI writes it from repository secrets
        // into SOL1_UPLOAD_KEYSTORE and passes the passwords in the environment.
        System.getenv("SOL1_UPLOAD_KEYSTORE")?.let { path ->
            create("upload") {
                storeFile = file(path)
                storePassword = System.getenv("SOL1_UPLOAD_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("SOL1_UPLOAD_KEY_ALIAS")
                keyPassword = System.getenv("SOL1_UPLOAD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // For Google Play when the upload key is there; otherwise the shared debug key, so a
            // local release build still installs over the sideloaded APK.
            signingConfig = signingConfigs.findByName("upload") ?: signingConfigs.getByName("debug")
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
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("androidx.glance:glance-material3:1.1.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
