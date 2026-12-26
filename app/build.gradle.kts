import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing is optional: without the properties file the release APK stays unsigned.
val signing: Properties? = providers.gradleProperty("LIBREDIAL_KEYSTORE_PROPERTIES").orNull?.let(::file)?.takeIf { it.isFile }
    ?.let { f -> Properties().apply { f.inputStream().use { load(it) }; setProperty("dir", f.parent) } }

android {
    namespace = "com.librebuds.libredial"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.librebuds.libredial"
        minSdk = 33
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
    }
    signingConfigs {
        signing?.let { p ->
            create("release") {
                storeFile = File(p.getProperty("dir")).resolve(p.getProperty("RELEASE_STORE_FILE"))
                storePassword = p.getProperty("RELEASE_STORE_PASSWORD")
                keyAlias = p.getProperty("RELEASE_KEY_ALIAS")
                keyPassword = p.getProperty("RELEASE_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }
    dependenciesInfo { includeInApk = false }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.05.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
