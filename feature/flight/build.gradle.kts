// 공통 의존은 convention 이 넣는다
plugins {
    alias(libs.plugins.dronegcs.android.feature)
}

dependencies {
    implementation(project(":core:video"))
}        // VideoFrame 표시용 (§4.2)