import androidx.room.gradle.RoomExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** Adds Room with the bundled SQLite driver to a Kotlin Multiplatform module. */
class RoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.google.devtools.ksp")
        pluginManager.apply("androidx.room")

        extensions.configure<RoomExtension> {
            schemaDirectory("$projectDir/schemas")
        }

        addLibrary("commonMainApi", "androidx-room-runtime")
        addLibrary("commonMainImplementation", "androidx-sqlite-bundled")
        addLibrary("kspJvm", "androidx-room-compiler")
    }
}
