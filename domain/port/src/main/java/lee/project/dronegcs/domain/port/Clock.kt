package lee.project.dronegcs.domain.port

/** 단조 시계. 테스트에서 FakeClock 주입. */
public interface Clock {
    public fun nowNs(): Long
}