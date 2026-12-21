import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

/** The version catalog of the main build. */
internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

/** Adds a library from the version catalog to a configuration. */
internal fun Project.addLibrary(configuration: String, alias: String) {
    dependencies.add(configuration, libs.findLibrary(alias).get())
}
