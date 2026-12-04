// feature 4개 (Compose + Hilt ViewModel)
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project

class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("dronegcs.android.library")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        pluginManager.apply("com.google.devtools.ksp")
        pluginManager.apply("com.google.dagger.hilt.android")
        extensions.configure(LibraryExtension::class.java) { buildFeatures { compose = true } }

        val bom = libs.findLibrary("compose-bom").get()
        dependencies.add("implementation", dependencies.platform(bom))
        listOf("compose-ui", "compose-material3", "compose-ui-tooling-preview",
            "androidx-lifecycle-runtime-compose", "androidx-lifecycle-viewmodel-compose",
            "androidx-hilt-lifecycle-viewmodel-compose", "hilt-android")
            .forEach { dependencies.add("implementation", libs.findLibrary(it).get()) }
        dependencies.add("ksp", libs.findLibrary("hilt-compiler").get())
        dependencies.add("debugImplementation", libs.findLibrary("compose-ui-tooling").get())

        fun mod(path: String) = dependencies.project(mapOf("path" to path))
        dependencies.add("implementation", mod(":domain:model"))
        dependencies.add("implementation", mod(":domain:port-ui"))
        dependencies.add("implementation", mod(":core:ui"))
        dependencies.add("testImplementation", mod(":core:testing"))
        dependencies.add("testImplementation", dependencies.testFixtures(mod(":domain:port-ui")))
    }
}