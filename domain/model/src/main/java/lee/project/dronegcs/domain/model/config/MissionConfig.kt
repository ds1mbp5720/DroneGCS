package lee.project.dronegcs.domain.model.config

/** 임무 설정 (§13.1 임무 설정 화면). 읽는 쪽은 늘 SafetyLimits.clamp 를 거친 값을 받는다 (§5). */
public data class MissionConfig(
    val targetClass: String = "person",                     // 대상 클래스 (§8 후처리 필터)
    val minScore: Float = 0.5f,                             // 점수 임계값의 단일 출처 (§5·§8·§10)
    val targetHeight: Float = 0.25f,                        // 목표 bbox 높이 비율 (§11, 사람 0.25)
    val maxFwdMs: Float = SafetyLimits.MAX_FWD_MS,          // 속도 제한 (§10)
    val maxRightMs: Float = SafetyLimits.MAX_RIGHT_MS,
    val maxDownMs: Float = SafetyLimits.MAX_DOWN_MS,
    val maxYawRate: Float = SafetyLimits.MAX_YAW_RATE,
    val minAltM: Float = SafetyLimits.MIN_ALT_M,            // 고도 제한 (§10)
    val maxAltM: Float = SafetyLimits.MAX_ALT_M,
    val maxHomeDistM: Float = SafetyLimits.MAX_HOME_DIST_M, // 홈 거리 제한 (§10)
    val alertSound: Boolean = true,                         // 경고음 (§13.9 — 진동은 끌 수 없다)
)