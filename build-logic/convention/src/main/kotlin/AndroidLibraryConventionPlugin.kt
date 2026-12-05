// data:video·detection·storage, core:video·ai·ui·testing
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("com.android.library")          // AGP 9 는 Kotlin 내장 — kotlin-android 를 적용하지 않는다
        pluginManager.apply("org.jetbrains.kotlin.android")
        extensions.configure(LibraryExtension::class.java) {
            namespace = modulePackage
            compileSdk = 36
            defaultConfig {
                minSdk = 26
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"   // §4.7 에 없던 줄 — androidTest 용
            }
            compileOptions {
                sourceCompatibility = org.gradle.api.JavaVersion.VERSION_17
                targetCompatibility = org.gradle.api.JavaVersion.VERSION_17
            }
            testOptions { unitTests.isReturnDefaultValues = true }
        }
        extensions.configure(KotlinAndroidProjectExtension::class.java) {
            compilerOptions {
                jvmTarget.set(JvmTarget.JVM_17)
            }
        }
        dependencies.add("implementation", libs.findLibrary("kotlinx-coroutines-android").get())
        dependencies.add("testImplementation", libs.findLibrary("junit").get())
        dependencies.add("testImplementation", libs.findLibrary("kotlinx-coroutines-test").get())
        dependencies.add("androidTestImplementation", libs.findLibrary("junit").get())            // 아래 두 줄도 §4.7 보강
        dependencies.add("androidTestImplementation", libs.findLibrary("androidx-test-runner").get())
    }
}