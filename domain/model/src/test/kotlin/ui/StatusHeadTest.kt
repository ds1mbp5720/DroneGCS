package ui

import lee.project.dronegcs.domain.model.control.SafeMode
import lee.project.dronegcs.domain.model.control.StopPhase
import lee.project.dronegcs.domain.model.ui.Authority
import lee.project.dronegcs.domain.model.ui.Availability
import lee.project.dronegcs.domain.model.ui.FlightAction
import lee.project.dronegcs.domain.model.ui.MissionSnapshot
import lee.project.dronegcs.domain.model.ui.StatusHead
import lee.project.dronegcs.domain.model.ui.Warning
import lee.project.dronegcs.domain.model.ui.WarningKind
import lee.project.dronegcs.domain.model.vehicle.FlightMode
import lee.project.dronegcs.domain.model.vehicle.LandedState
import lee.project.dronegcs.domain.model.vehicle.LinkState
import lee.project.dronegcs.domain.model.vehicle.VehicleState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// 기대값 출처: §13.3 첫 문단(배너 순서: 안전 모드 > 링크 끊김 > PX4 failsafe > 자세 모드 > 위치추정 무효 > 텔레메트리 오래됨
//   > 영상 정지 > RTF 저하, 안전 모드 합성 문구), §13.3 표의 PX4 failsafe·안전 모드 행, §9 자세 모드 배너 문구
// 화면 공중·공중 잠금: §12 화면 꺼짐 방지(공중, Disconnected 면 마지막 기억), §13.3 안전 모드 행(maybeAirborne 이면 잠금 —
//   사유는 멈춘 스냅샷의 사유, 없으면 "비행 중", 지상 확정이면 활성), §13.1 Disconnect 사유
class StatusHeadTest {
    private val s = 1_000_000_000L
    private val now = 100 * s
    private val flying = VehicleState.INITIAL.copy(
        link = LinkState.CONNECTED, armed = true, mode = FlightMode.POSITION, landed = LandedState.IN_AIR,
        intendedMode = FlightMode.POSITION, positionValid = true, rtf = 1.0f,
        lastLocalPositionNs = now, lastAttitudeNs = now, lastHeartbeatNs = now,
    )
    private val snapshot = MissionSnapshot.INITIAL.copy(authority = Authority.MANUAL, airborne = true)
    private val safe = SafeMode(fenceEpoch = 1, sinceNs = now - s, acked = false, lastActorAliveNs = 0L, canExit = false, stop = null)

    private fun w(kind: WarningKind) = Warning(kind, kind.name, now)
    private fun head(v: VehicleState, safeMode: SafeMode? = null, snap: MissionSnapshot = snapshot) = StatusHead.of(snap, v, safeMode, now)

    // ── 정상 ─────────────────────────────────────────

    @Test
    fun 경고는_13_3_배너_순서로_정렬되고_최고_1개가_배너() {
        val snap = snapshot.copy(warnings = listOf(w(WarningKind.RTF_LOW), w(WarningKind.VIDEO_STALL), w(
            WarningKind.TELEMETRY_STALE), w(WarningKind.POSITION_INVALID)))
        val h = head(flying.copy(mode = FlightMode.STABILIZED, intendedMode = null, failsafe = true), snap = snap)
        assertEquals(
            listOf(
                WarningKind.PX4_FAILSAFE, WarningKind.ATTITUDE_MODE, WarningKind.POSITION_INVALID,
                WarningKind.TELEMETRY_STALE, WarningKind.VIDEO_STALL, WarningKind.RTF_LOW),
            h.warnings.map { it.kind },
        )
        assertEquals(WarningKind.PX4_FAILSAFE, h.banner?.kind)
        assertEquals(5, h.otherWarnings)
    }

    @Test
    fun 링크_끊김이_failsafe_보다_위() {
        val h = head(flying.copy(link = LinkState.LOST, lastHeartbeatNs = now - 4_500_000_000L, failsafe = true))
        assertEquals(WarningKind.LINK_LOST, h.banner?.kind)
        assertEquals("링크 끊김 4초", h.banner?.text)
    }

    @Test
    fun 링크가_끊기면_낡은_failsafe_자세_모드_경고는_내지_않는다() {
        val h = head(flying.copy(link = LinkState.LOST, lastHeartbeatNs = now - 4 * s, mode = FlightMode.STABILIZED, failsafe = true))
        assertEquals(listOf(WarningKind.LINK_LOST), h.warnings.map { it.kind })
        assertEquals(0, h.otherWarnings)
    }

    @Test
    fun 안전_모드_칩은_착륙_상태_UNKNOWN이면_지상으로_보지_않는다() {
        assertEquals(Authority.PX4_AUTO, head(flying.copy(landed = LandedState.UNKNOWN, mode = FlightMode.HOLD, intendedMode = FlightMode.HOLD), safe).authority)
    }

    @Test
    fun 링크_failsafe_자세_모드는_스냅샷이_아니라_VehicleState_로만() {
        val snap = snapshot.copy(warnings = listOf(w(WarningKind.PX4_FAILSAFE), w(WarningKind.LINK_LOST), w(
            WarningKind.ATTITUDE_MODE)))
        val h = head(flying, snap = snap)
        assertNull(h.banner)
        assertEquals(0, h.otherWarnings)
    }

    @Test
    fun failsafe_배너는_STATUSTEXT_와_의도_모드() {
        val h = head(flying.copy(mode = FlightMode.RTL, intendedMode = FlightMode.POSITION, failsafe = true, statusText = "데이터 링크 손실"))
        assertEquals(
            Warning(
                WarningKind.PX4_FAILSAFE,
                "PX4 failsafe: 데이터 링크 손실 · 의도 모드 POSCTL",
                now
            ), h.banner)   // §13.7 ③ (PX4 명칭)
    }

    @Test
    fun 실제와_의도가_다르면_CRITICAL_전이라도_failsafe() {
        val h = head(flying.copy(mode = FlightMode.HOLD, intendedMode = FlightMode.OFFBOARD, failsafe = false))
        assertEquals(WarningKind.PX4_FAILSAFE, h.banner?.kind)
    }

    @Test
    fun 자세_모드는_STABILIZED_ACRO_MANUAL_만() {
        for (m in listOf(FlightMode.STABILIZED, FlightMode.ACRO, FlightMode.MANUAL)) {
            assertEquals(m.name, "자세 모드 — 스로틀 가운데 = 추력 약 50%", head(flying.copy(mode = m, intendedMode = m)).banner?.text)
        }
        for (m in listOf(FlightMode.ALTITUDE, FlightMode.POSITION)) {
            assertNull(m.name, head(flying.copy(mode = m, intendedMode = m)).banner)
        }
    }

    @Test
    fun 정상이면_권한_칩은_스냅샷_그대로() = assertEquals(Authority.MANUAL, head(flying).authority)

    // ── 안전 모드 합성 ────────────────────────────────

    @Test
    fun 안전_모드와_링크_끊김은_합성_문구() {
        val h = head(flying.copy(link = LinkState.LOST, lastHeartbeatNs = now - 3 * s), safe)
        assertEquals("앱 판단 로직 정지 + 링크 끊김 3초 — 입력이 기체에 닿는지 알 수 없습니다", h.banner?.text)
        assertEquals(WarningKind.SAFE_MODE, h.banner?.kind)
        assertEquals(Authority.DISCONNECTED, h.authority)      // 링크가 끊겼으면 "연결 끊김"
        assertEquals(0, h.otherWarnings)                       // 링크 끊김은 배너에 합쳐졌다
        assertEquals(listOf(WarningKind.SAFE_MODE, WarningKind.LINK_LOST), h.warnings.map { it.kind })   // 목록에는 남는다(알림용)
    }

    @Test
    fun 안전_모드와_failsafe_자동_모드면_STOP만() {
        val h = head(flying.copy(mode = FlightMode.RTL, intendedMode = FlightMode.POSITION, failsafe = true), safe)
        assertEquals("앱 판단 로직 정지 · PX4 RTL 진행 중 — STOP만 동작합니다", h.banner?.text)
        assertEquals(Authority.PX4_AUTO, h.authority)
        assertEquals(0, h.otherWarnings)
    }

    @Test
    fun 안전_모드와_failsafe_ALTCTL_폴백이면_스틱_조종_계속() {
        val h = head(flying.copy(mode = FlightMode.ALTITUDE, intendedMode = FlightMode.POSITION, failsafe = true), safe)
        assertEquals("앱 판단 로직 정지 · PX4 ALTCTL · 스틱 조종은 계속됩니다", h.banner?.text)
        assertEquals(Authority.MANUAL, h.authority)
    }

    @Test
    fun 안전_모드_단독_수동_비행이면_스틱_조종_계속() {
        assertEquals("앱 판단 로직 정지 — 스틱 조종은 계속됩니다", head(flying, safe).banner?.text)
    }

    @Test
    fun 안전_모드_단독_자동_비행이면_STOP만_ack_뒤에는_STOP_착륙만() {
        val hold = flying.copy(mode = FlightMode.HOLD, intendedMode = FlightMode.HOLD)
        assertEquals("앱 판단 로직 정지 — STOP만 동작합니다", head(hold, safe).banner?.text)
        assertEquals("앱 판단 로직 정지 — STOP·착륙만 동작합니다", head(hold, safe.copy(acked = true)).banner?.text)
    }

    @Test
    fun STOP_진행_중이면_스틱_계열이어도_STOP만() {
        assertEquals("앱 판단 로직 정지 — STOP만 동작합니다", head(flying, safe.copy(stop = StopPhase.HoldSent)).banner?.text)
    }

    @Test
    fun 안전_모드와_자세_모드는_덧붙인다() {
        val h = head(flying.copy(mode = FlightMode.STABILIZED, intendedMode = FlightMode.STABILIZED), safe)
        assertEquals("앱 판단 로직 정지 — 스틱 조종은 계속됩니다 · 자세 모드 — 스로틀 가운데 = 추력 약 50%", h.banner?.text)
        assertEquals(0, h.otherWarnings)
    }

    @Test
    fun 안전_모드는_멈춘_스냅샷_대신_VehicleState_로_경고와_칩을_다시_만든다() {
        val frozen = snapshot.copy(authority = Authority.AI_TRACK, warnings = listOf(w(WarningKind.VIDEO_STALL)))
        val v = flying.copy(landed = LandedState.ON_GROUND, positionValid = false, rtf = 0.5f, lastLocalPositionNs = now - 600_000_000L)
        val h = head(v, safe, frozen)
        assertEquals(
            listOf(WarningKind.SAFE_MODE, WarningKind.POSITION_INVALID, WarningKind.TELEMETRY_STALE, WarningKind.RTF_LOW),
            h.warnings.map { it.kind },
        )
        assertEquals(Authority.IDLE, h.authority)       // 지상이면 "대기"
        assertEquals(3, h.otherWarnings)
    }

    // ── 화면 공중·공중 잠금 ──────────────────────────
    // | 안전 모드 | 링크      | landed    | 스냅샷 공중 | 화면 공중 | Disconnect (멈춘 값)        → 기대
    // | 없음      | CONNECTED | IN_AIR    | false       | false     | Enabled                     → Enabled (스냅샷 그대로)
    // | 없음      | CONNECTED | ON_GROUND | true        | true      | 없음                        → null (호출자가 "판단 로직 대기 중")
    // | 있음      | CONNECTED | ON_GROUND | true        | false     | Disabled(비행 중 — …)       → Enabled
    // | 있음      | CONNECTED | IN_AIR    | false       | true      | Disabled(비행 중 — …)       → 멈춘 사유
    // | 있음      | CONNECTED | UNKNOWN   | false       | true      | Enabled                     → Disabled("비행 중")
    // | 있음      | LOST      | ON_GROUND | true        | true      | 없음                        → Disabled("비행 중") (마지막 기억)
    // | 있음      | LOST      | IN_AIR    | false       | false     | Disabled(비행 중 — …)       → Enabled

    private val frozenReason = Availability.Disabled("비행 중 — 연결을 끊으면 수동 입력 송신이 멈춥니다")   // §13.1

    private fun seen(safeMode: SafeMode?, link: LinkState, landed: LandedState, memory: Boolean) =
        StatusHead.airborne(snapshot.copy(airborne = memory), flying.copy(link = link, landed = landed), safeMode)

    private fun lock(safeMode: SafeMode?, link: LinkState, landed: LandedState, memory: Boolean, frozen: Availability?) =
        StatusHead.airLock(
            FlightAction.DISCONNECT,
            snapshot.copy(airborne = memory, availableActions = listOfNotNull(frozen?.let { FlightAction.DISCONNECT to it }).toMap()),
            flying.copy(link = link, landed = landed), safeMode,
        )

    @Test
    fun 정상이면_화면_공중과_잠금은_스냅샷_그대로() {
        assertFalse(seen(null, LinkState.CONNECTED, LandedState.IN_AIR, memory = false))
        assertTrue(seen(null, LinkState.CONNECTED, LandedState.ON_GROUND, memory = true))
        assertEquals(Availability.Enabled, lock(null, LinkState.CONNECTED, LandedState.IN_AIR, memory = false, Availability.Enabled))
        assertNull(lock(null, LinkState.CONNECTED, LandedState.ON_GROUND, memory = true, frozen = null))
    }

    @Test
    fun 안전_모드면_VehicleState_로_지상_확정만_활성() {
        assertFalse(seen(safe, LinkState.CONNECTED, LandedState.ON_GROUND, memory = true))
        assertEquals(Availability.Enabled, lock(safe, LinkState.CONNECTED, LandedState.ON_GROUND, memory = true, frozenReason))
        assertTrue(seen(safe, LinkState.CONNECTED, LandedState.IN_AIR, memory = false))
        assertEquals(frozenReason, lock(safe, LinkState.CONNECTED, LandedState.IN_AIR, memory = false, frozenReason))
    }

    @Test
    fun 안전_모드_착륙_상태_UNKNOWN은_공중_쪽이라_잠금_사유가_없으면_비행_중() {
        for (l in listOf(LandedState.TAKING_OFF, LandedState.IN_AIR, LandedState.LANDING, LandedState.UNKNOWN)) {
            assertTrue(l.name, seen(safe, LinkState.CONNECTED, l, memory = false))
        }
        assertEquals(Availability.Disabled("비행 중"), lock(safe, LinkState.CONNECTED, LandedState.UNKNOWN, memory = false, Availability.Enabled))
    }

    @Test
    fun 안전_모드_링크_끊김이면_마지막_기억() {
        assertTrue(seen(safe, LinkState.LOST, LandedState.ON_GROUND, memory = true))
        assertEquals(Availability.Disabled("비행 중"), lock(safe, LinkState.LOST, LandedState.ON_GROUND, memory = true, frozen = null))
        assertFalse(seen(safe, LinkState.LOST, LandedState.IN_AIR, memory = false))
        assertEquals(Availability.Enabled, lock(safe, LinkState.LOST, LandedState.IN_AIR, memory = false, frozenReason))
    }
}