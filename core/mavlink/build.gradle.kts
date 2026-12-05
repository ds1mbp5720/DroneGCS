// PX4 v1.18.0 XML 로 메시지 생성 (생성 코드·XML 을 함께 커밋, §4.5)
plugins {
    alias(libs.plugins.dronegcs.jvm.library)
    alias(libs.plugins.mavlink.generator)
}

dependencies {
    api(libs.mavlink.api)
    implementation(libs.mavlink.serialization)
    implementation(libs.mavlink.connection.udp)                // UdpServerMavConnection(14550, dialect) — 첫 패킷 출발지로 회신
}

tasks.generateMavlink {
    // PX4-Autopilot v1.18.0 의 src/modules/mavlink/mavlink/message_definitions/v1.0/ 에서 복사해 둔다
    // 순서: 의존 받는 dialect 를 먼저 (minimal → standard → common)
    include(file("mavlink-xml/minimal.xml"))
    include(file("mavlink-xml/standard.xml"))
    include(file("mavlink-xml/common.xml"))                      // CURRENT_MODE(436)·AVAILABLE_MODES 포함 여부를 생성 뒤 확인
    generatedSourcesDir = file("src/generated/kotlin")         // 생성기는 이 폴더를 통째로 지우고 다시 만든다 — 손으로 쓴 src/main 과 분리
}

kotlin { sourceSets.main { kotlin.srcDir("src/generated/kotlin") } }