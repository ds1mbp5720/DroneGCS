package lee.project.dronegcs.domain.port

/**
 * 탐지 입력원 묶음. start() 로 인터프리터 등을 열고 close() 로 해제한다.
 * DetectionStream 자체에는 생명주기가 없다 — 화면이 공유 프록시를 닫을 수 없게.
 */
public interface DetectionInput : AutoCloseable {
    public val stream: DetectionStream
    public val status: InferenceStatus
    public fun start()
}