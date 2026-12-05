plugins { alias(libs.plugins.dronegcs.android.library)
    alias(libs.plugins.kotlin.android)
}

dependencies {
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.core.ktx)
}
android {
    kotlinOptions {
        jvmTarget = "17"
    }
}
