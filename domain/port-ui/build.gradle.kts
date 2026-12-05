plugins {
    alias(libs.plugins.dronegcs.jvm.library)
}

dependencies {
    api(project(":domain:model"))
}