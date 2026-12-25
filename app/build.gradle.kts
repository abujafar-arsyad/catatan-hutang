import java.util.Properties

plugins { id("com.android.application") }

/* Kunci rilis dibaca dari `keystore.properties` (tidak ikut di-commit).
 * Bila tidak ada, APK release dibangun tanpa tanda tangan. */
val kunciRilis = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { f ->
    Properties().apply { f.inputStream().use { load(it) } }
}

android {
    namespace = "id.catatanhutang.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "id.catatanhutang.app"
        minSdk = 26          // Android 8.0
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }
    signingConfigs {
        if (kunciRilis != null) create("rilis") {
            storeFile = file(kunciRilis.getProperty("storeFile"))
            storePassword = kunciRilis.getProperty("storePassword")
            keyAlias = kunciRilis.getProperty("keyAlias")
            keyPassword = kunciRilis.getProperty("keyPassword")
        }
    }
    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("rilis")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies { implementation("androidx.core:core:1.17.0") }
