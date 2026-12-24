plugins {
    alias(libs.plugins.tawakkul.android.feature)
}

dependencies {
    implementation(projects.core.audio)
    implementation(projects.core.data)
}
