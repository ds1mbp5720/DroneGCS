package lee.project.dronegcs.domain.model.perception

/** 원본 영상 기준 0..1 정규화 상자 (중심·크기). */
public data class Box01(val cx: Float, val cy: Float, val w: Float, val h: Float)