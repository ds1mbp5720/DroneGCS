package lee.project.dronegcs.core.video

import kotlinx.coroutines.flow.StateFlow
import lee.project.dronegcs.core.video.frame.VideoFrame

/**
 * 최신 1장 (conflate). 표시와 core:ai 가 같은 프레임을 본다.
 * 매번 새 VideoFrame 래퍼를 넣는다 — 같은 객체를 다시 넣으면 StateFlow 가 방출하지 않는다.
 * 생명주기는 없다 — 열고 닫기는 입력원 묶음(VideoInput)이 한다.
 */
interface FrameSource {
    val frames: StateFlow<VideoFrame?>
}