plugins {
    alias(libs.plugins.tawakkul.android.library)
    alias(libs.plugins.tawakkul.hilt)
}

android {
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    api(projects.core.model)
    api(projects.core.navigation)
    implementation(projects.core.database)
    implementation(projects.core.datastore)
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
}
