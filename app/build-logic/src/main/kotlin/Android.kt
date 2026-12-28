import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project

internal fun Project.configureAndroid(android: CommonExtension) {
    val java = JavaVersion.toVersion(catalogVersion("jvmTarget"))
    android.apply {
        compileSdk = catalogVersion("compileSdk").toInt()
        defaultConfig.minSdk = catalogVersion("minSdk").toInt()
        compileOptions.sourceCompatibility = java
        compileOptions.targetCompatibility = java
        lint.apply {
            warningsAsErrors = true
            error += listOf("MissingTranslation", "ExtraTranslation")
            // Version checks need network and fail builds when a new release appears.
            disable += listOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
        }
    }
}
