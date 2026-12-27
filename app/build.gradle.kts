import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Hidden build constants. Supplied by GitHub Actions secrets at build time
// (WORKER_URL and APP_HEADER). Never hardcode them here.
fun secret(name: String): String {
    val raw = (project.findProperty(name) as String?)
        ?: System.getenv(name)
        ?: ""
    // Escape so the value is always a valid Java string literal in BuildConfig.
    return raw.replace("\\", "\\\\").replace("\"", "\\\"")
}

// Optional release signing values, supplied by GitHub Actions secrets.
val ksFile: String = (project.findProperty("KEYSTORE_FILE") as String?) ?: System.getenv("KEYSTORE_FILE") ?: ""
val ksStorePass: String = (project.findProperty("KEYSTORE_PASSWORD") as String?) ?: System.getenv("KEYSTORE_PASSWORD") ?: ""
val ksAlias: String = (project.findProperty("KEY_ALIAS") as String?) ?: System.getenv("KEY_ALIAS") ?: ""
val ksKeyPass: String = (project.findProperty("KEY_PASSWORD") as String?) ?: System.getenv("KEY_PASSWORD") ?: ""

android {
    namespace = "com.adedokunjudah1.mystyle"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.adedokunjudah1.mystyle"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        // Hidden values baked in at build time.
        buildConfigField("String", "WORKER_URL", "\"${secret("WORKER_URL")}\"")
        buildConfigField("String", "APP_HEADER", "\"${secret("APP_HEADER")}\"")

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (ksFile.isNotBlank() && ksStorePass.isNotBlank() && ksAlias.isNotBlank()) {
            create("release") {
                storeFile = file(ksFile)
                storePassword = ksStorePass
                keyAlias = ksAlias
                keyPassword = if (ksKeyPass.isBlank()) ksStorePass else ksKeyPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
        debug {
            // Debug builds are never delivered. They still get the same hidden constants.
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
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")

    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
