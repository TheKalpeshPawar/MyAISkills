import org.gradle.api.Plugin
import org.gradle.api.Project

/** A feature module with Compose, navigation routes and Koin view models. */
class CmpFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("myaiskills.cmp.library")
        pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

        dependencies.add("commonMainImplementation", project(":core:designsystem"))
        dependencies.add("commonMainImplementation", project(":core:ui"))
        listOf(
            "navigation-compose",
            "lifecycle-viewmodel",
            "lifecycle-runtime-compose",
            "kotlinx-serialization-core",
            "koin-compose",
            "koin-compose-viewmodel",
        ).forEach { addLibrary("commonMainImplementation", it) }
    }
}
