plugins {
    alias(libs.plugins.tawakkul.android.library)
}

dependencies {
    api(projects.core.model)
    api(projects.core.alarms)
    api(projects.core.audio)
    api(projects.core.data)
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
}
