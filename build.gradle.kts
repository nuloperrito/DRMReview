// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
}

subprojects {
    // Target Android Application modules
    plugins.withId("com.android.application") {
        configure<com.android.build.api.dsl.ApplicationExtension> {
            buildTypes.findByName("release")?.apply {
                isDefault = true
                // Optional: Attach debug signing config to avoid build failure during manual execution
                signingConfig = signingConfigs.findByName("debug")
            }
        }
    }

    // Target Android Library modules
    plugins.withId("com.android.library") {
        configure<com.android.build.api.dsl.LibraryExtension> {
            buildTypes.findByName("release")?.apply {
                isDefault = true
            }
        }
    }
}