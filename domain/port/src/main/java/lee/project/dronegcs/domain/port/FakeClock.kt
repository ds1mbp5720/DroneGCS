package lee.project.dronegcs.domain.port

public class FakeClock(public var nowNs: Long = 0L) : Clock {
    override fun nowNs(): Long = nowNs
    public fun advanceMs(ms: Long) { nowNs += ms * 1_000_000 }
}