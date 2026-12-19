package com.tawakkul.buildlogic

import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

fun VersionCatalog.version(alias: String): String = findVersion(alias).get().requiredVersion

fun VersionCatalog.library(alias: String) = findLibrary(alias).get()

val JAVA_VERSION: JavaVersion = JavaVersion.VERSION_17

const val JVM_TOOLCHAIN = 21

val Project.namespaceFromPath: String
    get() = "com.tawakkul." + path.removePrefix(":").replace(':', '.').replace("-", "")
