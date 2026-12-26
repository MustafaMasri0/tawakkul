plugins {
    alias(libs.plugins.tawakkul.android.application)
    alias(libs.plugins.tawakkul.android.compose)
    alias(libs.plugins.tawakkul.hilt)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.tawakkul"

    defaultConfig {
        applicationId = "com.tawakkul.tawakkul"
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    androidResources {
        generateLocaleConfig = true
    }

    bundle {
        language {
            enableSplit = false
        }
    }

    testOptions.unitTests.isIncludeAndroidResources = true

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            isDebuggable = false
        }
    }
}

dependencies {
    implementation(projects.core.alarms)
    implementation(projects.core.audio)
    implementation(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.navigation)
    implementation(projects.feature.adhkar)
    implementation(projects.feature.calendar)
    implementation(projects.feature.contentsSearch)
    implementation(projects.feature.hub)
    implementation(projects.feature.names)
    implementation(projects.feature.onboarding)
    implementation(projects.feature.player)
    implementation(projects.feature.prayer)
    implementation(projects.feature.reader)
    implementation(projects.feature.reciters)
    implementation(projects.feature.settings)
    implementation(projects.widgets)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.work.runtime)

    testImplementation(projects.core.database)
    testImplementation(libs.junit)
    testImplementation(libs.androidx.datastore.preferences)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.media3.session)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
}
