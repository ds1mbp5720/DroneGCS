// 테스트 도구 — 쓰는 모듈은 testImplementation 으로만 (§4.2 restricted)
plugins {
    alias(libs.plugins.dronegcs.android.library)
}

dependencies {
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
    api(platform(libs.compose.bom))
    api(libs.compose.ui.test.junit4)
}