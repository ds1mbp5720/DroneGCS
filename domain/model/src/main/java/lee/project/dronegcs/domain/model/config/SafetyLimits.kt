package lee.project.dronegcs.domain.model.config

/** 상한의 단일 출처. MissionConfig 는 이 범위 안에서만 좁힐 수 있다 (§5·§10). */
public object SafetyLimits {
    public const val MAX_FWD_MS: Float = 2.0f
    public const val MAX_RIGHT_MS: Float = 1.0f
    public const val MAX_DOWN_MS: Float = 0.5f
    public const val MAX_YAW_RATE: Float = 0.785f       // rad/s = 45°/s
    public const val MIN_ALT_M: Float = 2f
    public const val MAX_ALT_M: Float = 30f
    public const val MAX_HOME_DIST_M: Float = 100f
    public const val MIN_BATTERY_PCT: Int = 25
    public const val MIN_RTF: Float = 0.6f              // §10 시뮬레이터 RTF 저하
    public const val TELEMETRY_STALE_MS: Long = 500L    // §10 텔레메트리 오래됨 (속도 0 단계)

    /** 저장된 원값을 읽을 때 적용한다 (§5 ConfigStore). NaN 은 기본값으로. */
    public fun clamp(config: MissionConfig): MissionConfig {
        val d = MissionConfig()
        val minAlt = config.minAltM.within(MIN_ALT_M, MAX_ALT_M, d.minAltM)
        return config.copy(
            minScore = config.minScore.within(0f, 1f, d.minScore),
            targetHeight = config.targetHeight.within(0f, 1f, d.targetHeight),
            maxFwdMs = config.maxFwdMs.within(0f, MAX_FWD_MS, d.maxFwdMs),
            maxRightMs = config.maxRightMs.within(0f, MAX_RIGHT_MS, d.maxRightMs),
            maxDownMs = config.maxDownMs.within(0f, MAX_DOWN_MS, d.maxDownMs),
            maxYawRate = config.maxYawRate.within(0f, MAX_YAW_RATE, d.maxYawRate),
            minAltM = minAlt,
            maxAltM = config.maxAltM.within(minAlt, MAX_ALT_M, d.maxAltM),
            maxHomeDistM = config.maxHomeDistM.within(0f, MAX_HOME_DIST_M, d.maxHomeDistM),
        )
    }

    private fun Float.within(lo: Float, hi: Float, fallback: Float): Float =
        if (isNaN()) fallback else coerceIn(lo, hi)
}