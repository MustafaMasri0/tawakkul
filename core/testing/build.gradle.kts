plugins {
    alias(libs.plugins.tawakkul.jvm.library)
}

dependencies {
    api(projects.core.model)
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
}
