import app.tawakkul.buildlogic.configureCodeQuality
import app.tawakkul.buildlogic.configureKotlinAndroid
import app.tawakkul.buildlogic.libs
import app.tawakkul.buildlogic.namespaceFromPath
import app.tawakkul.buildlogic.version
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            extensions.configure<LibraryExtension> {
                namespace = namespaceFromPath
                configureKotlinAndroid(this)
                testOptions.targetSdk = libs.version("targetSdk").toInt()
                lint.targetSdk = libs.version("targetSdk").toInt()
                androidResources.enable = false
            }
            configureCodeQuality()
        }
    }
}
