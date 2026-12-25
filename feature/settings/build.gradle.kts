plugins {
    alias(libs.plugins.tawakkul.android.feature)
}

android {
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(projects.core.alarms)
    implementation(projects.core.audio)
    implementation(projects.core.data)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
