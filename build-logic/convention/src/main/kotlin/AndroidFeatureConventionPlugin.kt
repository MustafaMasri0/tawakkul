import com.tawakkul.buildlogic.libs
import com.tawakkul.buildlogic.library
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("tawakkul.android.library")
            pluginManager.apply("tawakkul.android.compose")
            pluginManager.apply("tawakkul.hilt")
            extensions.configure<LibraryExtension> {
                androidResources.enable = true
            }
            dependencies {
                add("implementation", project(":core:designsystem"))
                add("implementation", project(":core:navigation"))
                add("implementation", project(":core:model"))
                add("implementation", libs.library("androidx-compose-material3"))
                add("implementation", libs.library("androidx-hilt-lifecycle-viewmodel-compose"))
                add("implementation", libs.library("androidx-lifecycle-runtime-compose"))
                add("implementation", libs.library("androidx-lifecycle-viewmodel-compose"))
                add("implementation", libs.library("androidx-navigation3-runtime"))
                add("testImplementation", project(":core:testing"))
            }
        }
    }
}
