package lee.project.dronegcs.core.ai.model

/** EfficientDet-Lite0 int8 (MediaPipe 모델 저장소, COCO). 출력에 NMS 가 들어 있다. */
object ModelSpec {
    const val ASSET = "efficientdet_lite0.tflite"
    const val INPUT_SIZE = 320                // 입력 [1, 320, 320, 3] uint8 RGB
    const val MAX_DETECTIONS = 25

    /** 쓰는 클래스만 — 모델 출력 class index → 라벨. 표에 없는 클래스는 버린다. (확인) 라벨 파일과 index 대조 */
    val CLASSES: Map<Int, String> = mapOf(
        0 to "person", 1 to "bicycle", 2 to "car", 3 to "motorcycle", 5 to "bus", 7 to "truck",
    )
}