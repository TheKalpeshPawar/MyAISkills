import org.gradle.api.Plugin
import org.gradle.api.Project

/** A Kotlin Multiplatform module with Compose and shared resources. */
class CmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("myaiskills.kmp.library")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        pluginManager.apply("org.jetbrains.compose")

        listOf(
            "compose-runtime",
            "compose-foundation",
            "compose-ui",
            "compose-material3",
            "compose-resources",
            "compose-ui-tooling-preview",
        ).forEach { addLibrary("commonMainImplementation", it) }
    }
}
