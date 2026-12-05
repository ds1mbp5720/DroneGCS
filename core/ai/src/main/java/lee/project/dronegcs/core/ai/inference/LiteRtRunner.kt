package lee.project.dronegcs.core.ai.inference

import java.io.File

/** 모델 출력 (후처리·NMS 내장). boxes 는 [ymin, xmin, ymax, xmax] × N, 모델 입력 기준 0..1. */
class ModelOutput(val boxes: FloatArray, val classes: FloatArray, val scores: FloatArray, val count: Int)

/** 한 스레드에서만 부른다 (입출력 버퍼를 재사용한다). */
class LiteRtRunner(modelFile: File) : AutoCloseable {
    private val selected = AcceleratorSelector.open(modelFile.absolutePath)
    private val model = selected.model
    private val inputs = model.createInputBuffers()
    private val outputs = model.createOutputBuffers()

    val accelerator: String get() = selected.accelerator
    val fellBackToCpu: Boolean get() = selected.fellBackToCpu
    val gpuError: Throwable? get() = selected.gpuError

    /** rgb = letterbox 된 320×320 RGB uint8. */
    fun run(rgb: ByteArray): ModelOutput {
        inputs[0].writeInt8(rgb)                     // (확인) uint8 입력 쓰기 API
        model.run(inputs, outputs)
        // (확인) 출력 순서 — TFLite_Detection_PostProcess 기본: 위치, 클래스, 점수, 개수
        return ModelOutput(
            boxes = outputs[0].readFloat(),
            classes = outputs[1].readFloat(),
            scores = outputs[2].readFloat(),
            count = outputs[3].readFloat()[0].toInt(),
        )
    }

    override fun close() {
        inputs.forEach { it.close() }
        outputs.forEach { it.close() }
        model.close()
    }
}