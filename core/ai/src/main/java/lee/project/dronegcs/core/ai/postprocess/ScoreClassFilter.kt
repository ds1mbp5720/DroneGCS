package lee.project.dronegcs.core.ai.postprocess

import lee.project.dronegcs.core.ai.inference.ModelOutput
import lee.project.dronegcs.core.ai.model.ModelSpec

object ScoreClassFilter {
    /** 점수 ≥ minScore 이고 ModelSpec.CLASSES 에 있는 출력의 인덱스. */
    fun select(out: ModelOutput, minScore: Float): List<Int> =
        (0 until out.count).filter { out.scores[it] >= minScore && out.classes[it].toInt() in ModelSpec.CLASSES }
}