// :app
import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("com.android.application")
        pluginManager.apply("org.jetbrains.kotlin.android")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        pluginManager.apply("com.google.devtools.ksp")
        pluginManager.apply("com.google.dagger.hilt.android")
        extensions.configure(ApplicationExtension::class.java) {
            namespace = BASE_PACKAGE
            compileSdk = 36
            defaultConfig {
                applicationId = BASE_PACKAGE
                minSdk = 26;
                targetSdk = 36
                versionCode = 1;
                versionName = "0.1.0"
            }
            buildFeatures { compose = true }
            compileOptions {
                sourceCompatibility = org.gradle.api.JavaVersion.VERSION_17
                targetCompatibility = org.gradle.api.JavaVersion.VERSION_17
            }
        }
        extensions.configure(KotlinAndroidProjectExtension::class.java) {
            compilerOptions {
                jvmTarget.set(JvmTarget.JVM_17)
            }
        }
        dependencies.add(
            "implementation",
            dependencies.platform(libs.findLibrary("compose-bom").get())
        )
        listOf(
            "compose-ui",
            "compose-material3",
            "androidx-activity-compose",
            "androidx-navigation-compose",
            "androidx-lifecycle-process",
            "hilt-android"
        )
            .forEach { dependencies.add("implementation", libs.findLibrary(it).get()) }
        dependencies.add("ksp", libs.findLibrary("hilt-compiler").get())
    }
}