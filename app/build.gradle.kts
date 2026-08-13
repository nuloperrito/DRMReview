import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// change to `rootProject.file("keystore.properties")` if you want to place the keystore file
// and its configuration under the project root directory
val keystorePropertiesFile = file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        load(FileInputStream(keystorePropertiesFile))
    }
}

// Helper functions to read properties with env fallback
fun getSigningProperty(key: String, envKey: String): String? {
    return keystoreProperties.getProperty(key) ?: System.getenv(envKey)
}

android {
    namespace = "com.example.drmreview"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.drmreview"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        create("release") {
            val storeFilePath = getSigningProperty("STORE_FILE", "KEYSTORE_FILE")
            val storePasswordProp = getSigningProperty("STORE_PASSWORD", "KEYSTORE_PASSWORD")
            val keyAliasProp = getSigningProperty("KEY_ALIAS", "KEY_ALIAS")
            val keyPasswordProp = getSigningProperty("KEY_PASSWORD", "KEY_PASSWORD")

            // Only configure signing if all required fields are present. Use `rootProject.file()`
            // if your keystore is placed under projects directory
            if (!storeFilePath.isNullOrEmpty() && file(storeFilePath).exists()) {
                storeFile = file(storeFilePath)
                storePassword = storePasswordProp
                keyAlias = keyAliasProp
                keyPassword = keyPasswordProp
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // Assign signingConfig only when storeFile is properly configured
            val releaseSigning = signingConfigs.getByName("release")
            if (releaseSigning.storeFile != null) {
                signingConfig = releaseSigning
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
}