plugins {
    alias(libs.plugins.dronegcs.android.library)
    alias(libs.plugins.kotlin.android)
}

dependencies {
    implementation(project(":domain:model"));
    implementation(project(":domain:port"))
    implementation(project(":core:video"))
}