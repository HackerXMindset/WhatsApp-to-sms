plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "dev.nokiabridge"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.nokiabridge"
        minSdk = 26
        targetSdk = 34
        versionCode = 11
        versionName = "0.11"
    }
    // One fixed key (bridge.keystore in the repo) so every build installs over the last one.
    signingConfigs {
        create("bridge") {
            storeFile = rootProject.file("bridge.keystore")
            storeType = "pkcs12"
            storePassword = "bridge-sign-key"
            keyAlias = "bridge"
            keyPassword = "bridge-sign-key"
        }
    }
    buildTypes {
        debug { signingConfig = signingConfigs.getByName("bridge") }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("bridge")
        }
    }
    lint { checkReleaseBuilds = false }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.core:core-ktx:1.15.0")
    testImplementation("junit:junit:4.13.2")
}
