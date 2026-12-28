import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType

private val Project.libs
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun Project.catalogVersion(name: String): String = libs.findVersion(name).get().requiredVersion

internal fun Project.catalogLibrary(name: String): Provider<MinimalExternalModuleDependency> = libs.findLibrary(name).get()
