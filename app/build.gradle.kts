plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.medatlas.qbank"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.medatlas.qbank"
        minSdk = 26
        targetSdk = 34
        versionCode = 5
        versionName = "4.0.0"
    }

    signingConfigs {
        create("medatlas") {
            storeFile = file("medatlas-signing.p12")
            storePassword = System.getenv("MEDATLAS_STORE_PASS") ?: "medatlas2026"
            keyAlias = "medatlas"
            keyPassword = System.getenv("MEDATLAS_KEY_PASS") ?: "medatlas2026"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("medatlas")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("medatlas")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.0")
    implementation("androidx.webkit:webkit:1.11.0")
}
