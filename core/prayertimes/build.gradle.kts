plugins {
    alias(libs.plugins.tawakkul.jvm.library)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(projects.core.model)
    implementation(libs.adhan)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
