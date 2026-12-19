plugins {
    alias(libs.plugins.tawakkul.jvm.library)
}

dependencies {
    api(projects.core.model)
    testImplementation(libs.junit)
}
