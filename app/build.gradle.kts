// Centralized versioning: version.txt (line 1 = version name, line 2 = version
// code, line 3 = release channel). Lines starting with "#" are ignored.
val versionFileLines = rootProject.file("version.txt").readLines()
    .map { it.substringBefore('#').trim() }
    .filter { it.isNotEmpty() }
val appVersionName = versionFileLines.getOrNull(0)
    ?: error("version.txt: missing version name")
val appVersionCode = versionFileLines.getOrNull(1)?.toIntOrNull()
    ?: error("version.txt: missing or invalid version code")

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.piboh.why1time"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.piboh.why1time"
        minSdk = 31
        targetSdk = 34
        versionCode = appVersionCode
        versionName = appVersionName
    }

    val keystorePath = System.getenv("KEYSTORE_PATH")
    val debugKeystorePath = System.getenv("DEBUG_KEYSTORE_PATH")
    signingConfigs {
        if (!debugKeystorePath.isNullOrBlank()) {
            // Stable debug key (CI secret DEBUG_KEYSTORE_BASE64) so debug APKs
            // install over each other instead of clashing on signatures.
            getByName("debug") {
                storeFile = file(debugKeystorePath)
                storePassword = System.getenv("DEBUG_STORE_PASSWORD") ?: "android"
                keyAlias = System.getenv("DEBUG_KEY_ALIAS") ?: "androiddebugkey"
                keyPassword = System.getenv("DEBUG_KEY_PASSWORD") ?: "android"
            }
        }
        if (!keystorePath.isNullOrBlank()) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("STORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS") ?: "upload"
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.savedstate.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.junit)
}
