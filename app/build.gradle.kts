plugins {
    alias(libs.plugins.dronegcs.android.application)
    alias(libs.plugins.module.graph.assert)
}

dependencies {
    listOf(":feature:flight", ":feature:connection",":feature:diagnostics",
        ":domain:model", ":domain:port", ":domain:port-ui",
        ":data:vehicle", ":data:video", ":data:detection",
        ":core:video", ":core:ui").forEach { implementation(project(it)) }
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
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