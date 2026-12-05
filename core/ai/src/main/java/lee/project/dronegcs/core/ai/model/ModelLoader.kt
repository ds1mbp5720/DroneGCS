package lee.project.dronegcs.core.ai.model

import android.content.Context
import java.io.File

/** assets 의 모델을 앱 파일 영역으로 복사해 경로를 준다. 앱이 갱신된 뒤에만 다시 복사한다. */
object ModelLoader {
    fun load(context: Context, asset: String = ModelSpec.ASSET): File {
        val out = File(context.filesDir, asset)
        val installedAt = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        if (!out.exists() || out.lastModified() < installedAt) {
            val tmp = File(context.filesDir, "$asset.tmp")
            context.assets.open(asset).use { input -> tmp.outputStream().use { input.copyTo(it) } }
            check(tmp.renameTo(out)) { "모델 복사 실패: $out" }
        }
        return out
    }
}