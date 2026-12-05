package lee.project.dronegcs.data.video

import lee.project.dronegcs.core.video.FrameSource
import lee.project.dronegcs.domain.port.VideoStatus

/** 영상 입력원 묶음. start() 로 소켓·디코더를 열고 close() 로 해제한다. */
interface VideoInput : AutoCloseable {
    val frames: FrameSource
    val status: VideoStatus
    fun start()
}