package lee.project.dronegcs.domain.portui

/** domain 의 Clock 과 같은 구현을 :app 이 바인딩한다 — 매퍼의 now 와 VehicleState 시각의 기준이 같다. */
public interface UiClock {
    public fun nowNs(): Long
}