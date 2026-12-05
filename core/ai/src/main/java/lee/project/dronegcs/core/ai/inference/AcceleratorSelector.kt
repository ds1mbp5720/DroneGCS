package lee.project.dronegcs.core.ai.inference

import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel

/** GPU 를 먼저 시도하고, 실패하면 CPU(XNNPACK). 로그는 data 가 남긴다. */
internal object AcceleratorSelector {
    class Selected(val model: CompiledModel, val accelerator: String, val fellBackToCpu: Boolean, val gpuError: Throwable?)

    fun open(modelPath: String): Selected =
        try {
            Selected(CompiledModel.create(modelPath, CompiledModel.Options(Accelerator.GPU)), "GPU", false, null)
        } catch (e: Exception) {          // (확인) GPU 위임 실패 예외 타입 — LiteRtException
            Selected(CompiledModel.create(modelPath, CompiledModel.Options(Accelerator.CPU)), "CPU", true, e)
        }
}