// JVM 모듈
plugins {
    alias(libs.plugins.dronegcs.jvm.library)
}

dependencies {
    implementation(project(":domain:model"));
    implementation(project(":domain:port"));
    implementation(project(":domain:port-ui"))
    implementation(project(":core:mavlink"))
    testImplementation(testFixtures(project(":domain:port")))
    testImplementation(libs.mavlink.connection.udp)            // 캡처 파일 재생(BufferedMavConnection) — 테스트만
}