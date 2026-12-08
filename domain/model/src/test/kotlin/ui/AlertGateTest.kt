package ui

import lee.project.dronegcs.domain.model.ui.AlertGate
import lee.project.dronegcs.domain.model.ui.AlertKind
import lee.project.dronegcs.domain.model.ui.Authority
import lee.project.dronegcs.domain.model.ui.LostStage
import lee.project.dronegcs.domain.model.ui.MissionSnapshot
import lee.project.dronegcs.domain.model.ui.StatusHead
import lee.project.dronegcs.domain.model.ui.TrackingInfo
import lee.project.dronegcs.domain.model.vehicle.FlightMode
import lee.project.dronegcs.domain.model.vehicle.LandedState
import lee.project.dronegcs.domain.model.vehicle.LinkState
import lee.project.dronegcs.domain.model.vehicle.VehicleState
import org.junit.Assert.assertEquals
import org.junit.Test

/*
 * 기대값 표 — 출처 §13.9 경고 알림 표·반복·세기 문단 (배터리 경계 25% 는 §10 = SafetyLimits.MIN_BATTERY_PCT)
 *
 * | 경우                         | 입력 순서 (시각)                                          | 울림                     | 근거 문장 (§13.9)
 * |------------------------------|-----------------------------------------------------------|--------------------------|------------------------------------------------
 * | failsafe 엣지 1회            | 없음(0s) → 생김(1s) → 계속(2s)                            | [] → [강 FS] → []        | "경고가 없다가 생김", "엣지에서 한 번만"
 * | 링크 끊김 엣지 1회           | CONNECTED(0s) → LOST(1s) → LOST(2s)                       | [] → [강 LINK] → []      | "연결 상태였다가 끊김 경고가 생김"
 * | 앱 시작 직후 미연결          | INITIAL(0s) → CONNECTING(1s)                              | [] → []                  | "앱 시작 직후 아직 연결 전인 상태는 울리지 않는다"
 * | 같은 알림 10s 억제           | LOST(1s) 울림 → 붙음 → LOST(10.9s) → 붙음 → LOST(11.0s)    | 울림 → [] → 울림         | "같은 알림은 10s 안에 다시 울리지 않는다"
 * | 배터리 히스테리시스          | 25 → 24 → 26 → 24 → 26 → 27 → 24 (각 시각은 표 아래 테스트) | [] → [약 BAT] → [] … → 27 뒤 24 에서 [약 BAT] | "25% 미만으로 처음", "27% 이상으로 오른 뒤에만 다시"
 * | Hold 임박 경계               | AiTrack 남은 5.1s → 5.0s → 4.9s                           | [] → [약 HOLD] → []      | "Hold 까지 남은 시간이 5s 이하가 됨"
 * | Hold 임박은 AiTrack 에서만    | PX4Auto, 남은 4.0s                                         | []                       | "AiTrack 상실 단계에서"
 * | 강·약 동시                   | failsafe 생김 + 배터리 24 같은 순간                        | [강 FS] 만, 다음 순간 []  | "강을 먼저 내고 약은 건너뛴다"
 */
class AlertGateTest {
    private val s = 1_000_000_000L
    private val connected = VehicleState.INITIAL.copy(
        link = LinkState.CONNECTED, armed = true, mode = FlightMode.POSITION, intendedMode = FlightMode.POSITION,
        landed = LandedState.IN_AIR, positionValid = true, batteryPct = 80,
    )
    private val snapshot = MissionSnapshot.INITIAL.copy(authority = Authority.MANUAL, airborne = true)

    private var state = AlertGate.State.INITIAL

    /** 경고 목록은 StatusHead.of 로 만든다 — AlertGate 가 같은 술어를 쓰는지까지 본다. */
    private fun step(nowNs: Long, v: VehicleState, snap: MissionSnapshot = snapshot): List<AlertKind> {
        val head = StatusHead.of(snap, v, safeMode = null, nowNs = nowNs)
        val (next, play) = AlertGate.next(state, head, v, snap, nowNs)
        state = next
        return play
    }

    private fun lost(atNs: Long) = connected.copy(link = LinkState.LOST, lastHeartbeatNs = atNs - 3 * s)
    private fun battery(pct: Int) = connected.copy(batteryPct = pct)
    private fun tracking(remainingMs: Long, authority: Authority = Authority.AI_TRACK) = snapshot.copy(
        authority = authority,
        tracking = TrackingInfo(
            targetId = 3,
            sizeRatio = 0f,
            lostStage = LostStage.SEARCHING,
            lostRemainingMs = remainingMs,
            altitudeOutOfBand = false,
            edgeGuard = false
        ),
    )

    @Test
    fun failsafe_는_생기는_순간_1회_강() {
        assertEquals(emptyList<AlertKind>(), step(0, connected))
        assertEquals(listOf(AlertKind.PX4_FAILSAFE), step(1 * s, connected.copy(failsafe = true)))
        assertEquals(emptyList<AlertKind>(), step(2 * s, connected.copy(failsafe = true)))
        assertEquals(true, AlertKind.PX4_FAILSAFE.strong)
    }

    @Test
    fun 링크_끊김은_끊기는_순간_1회_강() {
        assertEquals(emptyList<AlertKind>(), step(0, connected))
        assertEquals(listOf(AlertKind.LINK_LOST), step(1 * s, lost(1 * s)))
        assertEquals(emptyList<AlertKind>(), step(2 * s, lost(2 * s)))
        assertEquals(true, AlertKind.LINK_LOST.strong)
    }

    @Test
    fun 앱_시작_직후_미연결은_울리지_않는다() {
        assertEquals(emptyList<AlertKind>(), step(0, VehicleState.INITIAL))
        assertEquals(emptyList<AlertKind>(), step(1 * s, VehicleState.INITIAL.copy(link = LinkState.CONNECTING)))
    }

    @Test
    fun 같은_알림은_10초_안에_다시_울리지_않는다() {
        assertEquals(listOf(AlertKind.LINK_LOST), step(1 * s, lost(1 * s)))
        step(2 * s, connected)
        assertEquals(emptyList<AlertKind>(), step(10_900_000_000L, lost(10_900_000_000L)))   // 9.9s 뒤
        step(10_950_000_000L, connected)
        assertEquals(listOf(AlertKind.LINK_LOST), step(11 * s, lost(11 * s)))                // 10.0s 뒤
    }

    @Test
    fun 배터리는_25_미만_처음_1회_약_27_이상_뒤에만_다시() {
        assertEquals(emptyList<AlertKind>(), step(0, battery(25)))                        // 25 는 미만이 아니다
        assertEquals(listOf(AlertKind.BATTERY_LOW), step(1 * s, battery(24)))
        assertEquals(emptyList<AlertKind>(), step(2 * s, battery(26)))
        assertEquals(emptyList<AlertKind>(), step(20 * s, battery(24)))                   // 27 을 못 봤다 (10s 억제와 무관)
        assertEquals(emptyList<AlertKind>(), step(21 * s, battery(26)))
        assertEquals(emptyList<AlertKind>(), step(22 * s, battery(27)))
        assertEquals(listOf(AlertKind.BATTERY_LOW), step(23 * s, battery(24)))
        assertEquals(false, AlertKind.BATTERY_LOW.strong)
    }

    @Test
    fun Hold_임박은_남은_시간이_5초_이하가_되는_순간_약() {
        assertEquals(emptyList<AlertKind>(), step(0, connected, tracking(5_100)))
        assertEquals(listOf(AlertKind.HOLD_IMMINENT), step(1 * s, connected, tracking(5_000)))
        assertEquals(emptyList<AlertKind>(), step(2 * s, connected, tracking(4_900)))
        assertEquals(false, AlertKind.HOLD_IMMINENT.strong)
    }

    @Test
    fun Hold_임박은_AiTrack_에서만() {
        assertEquals(emptyList<AlertKind>(), step(0, connected, tracking(4_000, Authority.PX4_AUTO)))
    }

    @Test
    fun 강과_약이_겹치면_강만() {
        assertEquals(emptyList<AlertKind>(), step(0, connected))
        assertEquals(listOf(AlertKind.PX4_FAILSAFE), step(1 * s, connected.copy(failsafe = true, batteryPct = 24)))
        assertEquals(emptyList<AlertKind>(), step(2 * s, connected.copy(failsafe = true, batteryPct = 24)))   // 건너뛴 약은 다시 오지 않는다
    }
}