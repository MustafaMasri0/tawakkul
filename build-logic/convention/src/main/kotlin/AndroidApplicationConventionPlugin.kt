import com.tawakkul.buildlogic.configureCodeQuality
import com.tawakkul.buildlogic.configureKotlinAndroid
import com.tawakkul.buildlogic.libs
import com.tawakkul.buildlogic.version
import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            extensions.configure<ApplicationExtension> {
                configureKotlinAndroid(this)
                defaultConfig.targetSdk = libs.version("targetSdk").toInt()
            }
            configureCodeQuality()
        }
    }
}
