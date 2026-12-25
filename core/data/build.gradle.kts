plugins {
    alias(libs.plugins.tawakkul.android.library)
    alias(libs.plugins.tawakkul.hilt)
}

android {
    testOptions.unitTests.isIncludeAndroidResources = true
    sourceSets.getByName("main").assets.directories.add("../../data")
}

dependencies {
    api(projects.core.model)
    api(projects.core.navigation)
    api(projects.core.prayertimes)
    implementation(projects.core.database)
    implementation(projects.core.datastore)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.work.runtime)
    api(libs.kotlinx.coroutines.core)

    testImplementation(projects.core.testing)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.kotlinx.coroutines.test)
}
