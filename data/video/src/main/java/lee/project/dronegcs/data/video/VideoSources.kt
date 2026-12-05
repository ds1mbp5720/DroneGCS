package lee.project.dronegcs.data.video

import android.content.Context
import android.net.Uri
import lee.project.dronegcs.domain.port.Clock
import lee.project.dronegcs.domain.port.Logger

/**
 * 공개 조립점. 입력원은 부를 때 만든다(지연 생성).
 * 설계서 §4.3 의 lifecycleOwner 인자는 카메라 입력원(createCamera)을 만들 때 넣는다.
 */
class VideoSources(
    private val context: Context,
    private val clock: Clock,
    private val logger: Logger,
) {
    fun createFile(uri: Uri): VideoInput = FileFrameSource(context, uri, clock, logger)
}