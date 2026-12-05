package lee.project.dronegcs.time

import lee.project.dronegcs.domain.port.Clock
import lee.project.dronegcs.domain.portui.UiClock

/** CLOCK_MONOTONIC. Clock 과 UiClock 을 같은 인스턴스로 바인딩한다 — 시각 기준이 하나. */
class MonotonicClock : Clock, UiClock {
    override fun nowNs(): Long = System.nanoTime()
}