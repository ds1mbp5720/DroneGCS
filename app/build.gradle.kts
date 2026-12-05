plugins {
    alias(libs.plugins.dronegcs.android.application)
    alias(libs.plugins.module.graph.assert)
    alias(libs.plugins.kotlin.android)
}
dependencies {
    implementation(libs.androidx.core.ktx)
}
android {
    kotlinOptions {
        jvmTarget = "17"
    }
}

moduleGraphAssert {
    maxHeight = 4
    allowed = arrayOf(
        ":app -> .*",
        ":feature:.* -> :domain:(model|port-ui)", ":feature:.* -> :core:(ui|video)",
        ":domain:mission -> :domain:.*",
        ":domain:(authority|safety|tracking) -> :domain:(model|port)",
        ":domain:port.* -> :domain:model",
        ":data:.* -> :domain:(model|port|port-ui)", ":data:.* -> :core:.*",
    )
    restricted = arrayOf(
        ":feature:.* -X> :feature:.*", ":data:.* -X> :data:.*", ":core:.* -X> :core:.*",
        ":core:.* -X> :domain:.*", ":(domain|data|core|feature):.* -X> :core:testing",
    )
}