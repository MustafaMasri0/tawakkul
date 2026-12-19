package com.tawakkul.buildlogic

import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jlleitschuh.gradle.ktlint.KtlintExtension

internal fun Project.configureCodeQuality() {
    pluginManager.apply("org.jlleitschuh.gradle.ktlint")
    pluginManager.apply("dev.detekt")
    extensions.configure<KtlintExtension> {
        version.set(libs.version("ktlint"))
        android.set(true)
    }
    extensions.configure<DetektExtension> {
        buildUponDefaultConfig.set(true)
        parallel.set(true)
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    }
    dependencies {
        add("ktlintRuleset", libs.library("compose-rules-ktlint"))
        add("detektPlugins", libs.library("compose-rules-detekt"))
    }
}
