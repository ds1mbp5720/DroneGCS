// domain 7개, data:vehicle, core:mavlink, core:rtp
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        pluginManager.apply("java-test-fixtures")           // 다른 모듈이 쓰는 Fake 를 testFixtures 에 둔다 (§4.5)
        // toolchain 대신 대상만 17 — 설치된 JDK(Android Studio JBR 21 등)로 빌드, JDK 17 내려받기 불필요
        extensions.configure(JavaPluginExtension::class.java) {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
        extensions.configure(KotlinJvmProjectExtension::class.java) {
            compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
            explicitApi()                                     // 공개 범위 강제 (§4.5)
            sourceSets.named("main") {
                kotlin.srcDir("src/main/java")
            }
        }
        dependencies.add("implementation", libs.findLibrary("kotlinx-coroutines-core").get())
        dependencies.add("testFixturesImplementation", libs.findLibrary("kotlinx-coroutines-core").get())   // Fake 의 StateFlow — testFixtures 는 main 의 implementation 을 못 본다
        dependencies.add("testImplementation", libs.findLibrary("junit").get())
        dependencies.add("testImplementation", libs.findLibrary("kotlinx-coroutines-test").get())
        dependencies.add("testImplementation", libs.findLibrary("turbine").get())
        dependencies.add("testImplementation", libs.findLibrary("okio").get())
    }
}