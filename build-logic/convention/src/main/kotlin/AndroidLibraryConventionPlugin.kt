import com.tawakkul.buildlogic.configureCodeQuality
import com.tawakkul.buildlogic.configureKotlinAndroid
import com.tawakkul.buildlogic.libs
import com.tawakkul.buildlogic.namespaceFromPath
import com.tawakkul.buildlogic.version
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
