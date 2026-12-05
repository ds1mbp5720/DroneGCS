plugins {
    alias(libs.plugins.dronegcs.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    buildFeatures { compose = true }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui); implementation(libs.compose.material3);
    implementation(libs.compose.ui.tooling.preview)
}