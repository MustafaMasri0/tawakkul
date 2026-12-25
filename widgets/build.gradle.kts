plugins {
    alias(libs.plugins.tawakkul.android.library)
    alias(libs.plugins.tawakkul.android.compose)
    alias(libs.plugins.tawakkul.hilt)
    alias(libs.plugins.roborazzi)
}

android {
    androidResources.enable = true
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(projects.core.alarms)
    implementation(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.model)
    implementation(projects.core.prayertimes)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.glance.appwidget)

    testImplementation(projects.core.testing)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.roborazzi)
}
