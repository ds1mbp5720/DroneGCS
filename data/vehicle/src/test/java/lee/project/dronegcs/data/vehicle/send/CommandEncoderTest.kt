package lee.project.dronegcs.data.vehicle.send

import lee.project.dronegcs.domain.model.command.VehicleCommand
import lee.project.dronegcs.domain.model.vehicle.FlightMode
import lee.project.dronegcs.domain.model.vehicle.Home
import lee.project.dronegcs.domain.model.vehicle.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// 기대값 출처 §6 명령 표·명령 처리 규칙·custom_mode 표
// | 명령                    | command id | params
// | Arm / Disarm            | 400        | param1 1 / 0
// | Takeoff(2.5), home 488  | 22         | param7 = 490.5 (AMSL), param5·6 NaN
// | Takeoff, home 없음      | 22         | param7 NaN (PX4 MIS_TAKEOFF_ALT)
// | Land                    | 21         |
// | Hold                    | 176        | param1 1 (CUSTOM_MODE_ENABLED), main 4, sub 3 (AUTO.LOITER)
// | ReturnToLaunch          | 176        | 1, 4, 5 (AUTO.RTL)
// | SetMode POSITION / ALTITUDE / OFFBOARD | 176 | (3,0) / (2,0) / (6,0)
// | SetMode OTHER           | 보낼 수 없음
// | attempt 0 / 1 / 3       | confirmation 0 / 1 / 3
class CommandEncoderTest {
    private fun enc(c: VehicleCommand, attempt: Int = 0, home: Home? = null) =
        CommandEncoder.encode(c, attempt, home, targetSystem = 1, targetComponent = 1)

    private fun modeParams(c: VehicleCommand) =
        enc(c).let { Triple(it.param1, it.param2, it.param3) }

    @Test
    fun 시동_해제는_400_param1_1과_0() {
        assertEquals(400u, enc(VehicleCommand.Arm).command.value)
        assertEquals(1f, enc(VehicleCommand.Arm).param1, 0f)
        assertEquals(400u, enc(VehicleCommand.Disarm).command.value)
        assertEquals(0f, enc(VehicleCommand.Disarm).param1, 0f)
    }

    @Test
    fun 이륙_param7은_home_AMSL_더하기_상대고도() {
        val msg = enc(VehicleCommand.Takeoff(2.5f), home = Home(Vec3(0f, 0f, 0f), amslM = 488.0))
        assertEquals(22u, msg.command.value)
        assertEquals(490.5f, msg.param7, 0f)
        assertTrue(msg.param5.isNaN() && msg.param6.isNaN())
    }

    @Test
    fun home이_없으면_이륙_param7은_NaN() {
        assertTrue(enc(VehicleCommand.Takeoff(2.5f), home = null).param7.isNaN())
    }

    @Test
    fun 착륙은_21() {
        assertEquals(21u, enc(VehicleCommand.Land).command.value)
    }

    @Test
    fun Hold와_RTL은_DO_SET_MODE() {
        assertEquals(176u, enc(VehicleCommand.Hold).command.value)
        assertEquals(Triple(1f, 4f, 3f), modeParams(VehicleCommand.Hold))
        assertEquals(176u, enc(VehicleCommand.ReturnToLaunch).command.value)
        assertEquals(Triple(1f, 4f, 5f), modeParams(VehicleCommand.ReturnToLaunch))
    }

    @Test
    fun SetMode는_custom_main_sub() {
        assertEquals(Triple(1f, 3f, 0f), modeParams(VehicleCommand.SetMode(FlightMode.POSITION)))
        assertEquals(Triple(1f, 2f, 0f), modeParams(VehicleCommand.SetMode(FlightMode.ALTITUDE)))
        assertEquals(Triple(1f, 6f, 0f), modeParams(VehicleCommand.SetMode(FlightMode.OFFBOARD)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun OTHER_모드는_보낼_수_없다() {
        enc(VehicleCommand.SetMode(FlightMode.OTHER))
    }

    @Test
    fun attempt는_confirmation() {
        assertEquals(
            listOf(0, 1, 3),
            listOf(0, 1, 3).map { enc(VehicleCommand.Hold, attempt = it).confirmation.toInt() })
    }

    @Test
    fun target은_상대_id() {
        val msg = CommandEncoder.encode(
            VehicleCommand.Land,
            0,
            null,
            targetSystem = 1,
            targetComponent = 190
        )
        assertEquals(1.toUByte(), msg.targetSystem)
        assertEquals(190.toUByte(), msg.targetComponent)
    }
}