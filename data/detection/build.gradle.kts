plugins {
    alias(libs.plugins.dronegcs.android.library)
}

dependencies {
    implementation(project(":domain:model"));
    implementation(project(":domain:port"))
    implementation(project(":core:video"));
    implementation(project(":core:ai"))
}