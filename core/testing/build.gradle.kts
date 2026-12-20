plugins {
    alias(libs.plugins.tawakkul.android.library)
}

dependencies {
    api(projects.core.model)
    api(projects.core.quran)
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
}
