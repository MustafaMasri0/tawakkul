plugins {
    alias(libs.plugins.tawakkul.jvm.library)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(libs.kotlinx.serialization.core)
    testImplementation(libs.junit)
}
