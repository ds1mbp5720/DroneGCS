plugins { `kotlin-dsl` }

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("jvmLibrary") {
            id = "dronegcs.jvm.library"; implementationClass = "JvmLibraryConventionPlugin"
        }
        register("androidLibrary") {
            id = "dronegcs.android.library"; implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("androidFeature") {
            id = "dronegcs.android.feature"; implementationClass = "AndroidFeatureConventionPlugin"
        }
        register("androidApplication") {
            id = "dronegcs.android.application"; implementationClass =
            "AndroidApplicationConventionPlugin"
        }
    }
}