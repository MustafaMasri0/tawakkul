plugins {
    alias(libs.plugins.tawakkul.android.library)
    alias(libs.plugins.tawakkul.android.compose)
}

android {
    androidResources.enable = true
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.prayertimes)
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.ui)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
}
