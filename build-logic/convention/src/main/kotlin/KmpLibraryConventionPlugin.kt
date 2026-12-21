import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** A Kotlin Multiplatform module with the desktop JVM target and unit tests. */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")

        val javaVersion = libs.findVersion("jvmTarget").get().requiredVersion
        extensions.configure<KotlinMultiplatformExtension> {
            compilerOptions {
                freeCompilerArgs.add("-Xexpect-actual-classes")
            }
            jvm {
                compilerOptions {
                    jvmTarget.set(JvmTarget.fromTarget(javaVersion))
                    freeCompilerArgs.add("-Xjdk-release=$javaVersion")
                }
            }
        }
        tasks.withType<JavaCompile>().configureEach {
            options.release.set(javaVersion.toInt())
        }

        addLibrary("commonTestImplementation", "kotlin-test")
        addLibrary("commonTestImplementation", "assertk")
    }
}
