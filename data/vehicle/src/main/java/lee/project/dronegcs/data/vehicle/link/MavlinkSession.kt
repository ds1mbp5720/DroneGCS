package lee.project.dronegcs.data.vehicle.link

import com.divpundir.mavlink.api.MavBitmaskValue
import com.divpundir.mavlink.api.MavEnumValue
import com.divpundir.mavlink.api.MavFrame
import com.divpundir.mavlink.api.MavMessage
import com.divpundir.mavlink.definitions.common.CurrentMode
import com.divpundir.mavlink.definitions.common.Timesync
import com.divpundir.mavlink.definitions.minimal.Heartbeat
import com.divpundir.mavlink.definitions.minimal.MavAutopilot
import com.divpundir.mavlink.definitions.minimal.MavState
import com.divpundir.mavlink.definitions.minimal.MavType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import lee.project.dronegcs.core.mavlink.transport.UdpTransport
import lee.project.dronegcs.data.vehicle.ack.AckMatcher
import lee.project.dronegcs.data.vehicle.interval.MessageIntervalRequester
import lee.project.dronegcs.data.vehicle.offboard.SetpointStream
import lee.project.dronegcs.data.vehicle.send.CommandEncoder
import lee.project.dronegcs.data.vehicle.send.UdpWriter
import lee.project.dronegcs.data.vehicle.stick.StickStream
import lee.project.dronegcs.data.vehicle.telemetry.StateReducer
import lee.project.dronegcs.data.vehicle.thread.DedicatedThreads
import lee.project.dronegcs.data.vehicle.tick.SharedTicker
import lee.project.dronegcs.domain.model.command.CommandAck
import lee.project.dronegcs.domain.model.command.CommandResult
import lee.project.dronegcs.domain.model.command.VehicleCommand
import lee.project.dronegcs.domain.model.command.WatchdogExpired
import lee.project.dronegcs.domain.model.config.MavlinkEndpoint
import lee.project.dronegcs.domain.model.control.StickInput
import lee.project.dronegcs.domain.model.control.VelocityBody
import lee.project.dronegcs.domain.model.vehicle.LinkState
import lee.project.dronegcs.domain.model.vehicle.LinkStats
import lee.project.dronegcs.domain.model.vehicle.VehicleState
import lee.project.dronegcs.domain.port.Clock
import lee.project.dronegcs.domain.port.Logger
import lee.project.dronegcs.domain.port.VehicleGateway
import java.io.IOException
import java.nio.channels.ClosedChannelException
import com.divpundir.mavlink.definitions.common.CommandAck as MavCommandAck

/**
 * 14550 을 열고 PX4 가 먼저 보낸 패킷의 출발지로 회신한다 (§6).
 * 하트비트 3s 없음 → LOST, 다시 오면 CONNECTED 로 돌아가며 메시지 주기를 다시 요청한다(PX4 재시작 대비).
 * open() 은 첫 패킷이 올 때까지 막히므로 수신 스레드에서 부른다 — connect·disconnect 는 바로 돌아온다.
 * 명령·스틱·Offboard 송신은 순수 로직(CommandEncoder·AckMatcher·StickStream·SetpointStream)을 여기서 묶는다.
 */
internal class MavlinkSession(
    private val clock: Clock,
    private val logger: Logger,
    private val threads: DedicatedThreads,
    private val ticker: SharedTicker,
    private val scope: CoroutineScope,
) : VehicleGateway {
    private val _state = MutableStateFlow(VehicleState.INITIAL)
    override val state: StateFlow<VehicleState> = _state.asStateFlow()
    private val stats = LinkStatsCollector()
    override val linkStats: StateFlow<LinkStats> = stats.stats
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> =
        _error.asStateFlow()        // 마지막 연결 실패 사유(포트 사용 중 등). 새 연결 때 지운다

    private val stick = StickStream()
    private val ackMatcher = AckMatcher()
    private val _acks = MutableSharedFlow<CommandAck>(extraBufferCapacity = ACK_BUFFER)
    override val acks: Flow<CommandAck> = _acks.asSharedFlow()
    private val setpoint = SetpointStream()
    override val watchdog: Flow<WatchdogExpired> = setpoint.expired

    private val lock = Any()               // 수신·ticker·호출 스레드가 같이 쓴다 (상태·active)
    @Volatile
    private var active: Active? = null

    private class Active(val transport: UdpTransport, val writer: UdpWriter, val job: Job) {
        @Volatile
        var target: Pair<Int, Int>? = null     // 상대 (system id, component id) — 첫 기체 하트비트로 정한다
        var tickCount = 0L
    }

    override suspend fun connect(endpoint: MavlinkEndpoint) {
        val link = synchronized(lock) {
            if (active != null) return
            val transport = UdpTransport(endpoint.localPort)
            Active(
                transport,
                UdpWriter(transport, clock, logger),
                SupervisorJob(scope.coroutineContext[Job])
            ).also {
                active = it
                _error.value = null
                stats.reset()
                _state.value = VehicleState.INITIAL.copy(link = LinkState.CONNECTING)
            }
        }
        val linkScope = CoroutineScope(scope.coroutineContext + link.job)
        linkScope.launch(threads.writer) { link.writer.run() }
        linkScope.launch(threads.reader) { readLoop(link, StateReducer()) }
        linkScope.launch(threads.ticker) { ticker.sendTicks.collect { onTick(link, it) } }
    }

    override suspend fun disconnect() {
        val link = synchronized(lock) {
            val link = active ?: return
            active = null
            stats.reset()
            ackMatcher.clear()
            _state.value = VehicleState.INITIAL
            link
        }
        link.job.cancel()
        link.writer.close()
        link.transport.close()                 // 첫 패킷 대기(open)·블로킹 수신이 예외로 빠져나온다
    }

    // ── 명령·스틱·Offboard (§5) ──────────────────────

    override fun send(command: VehicleCommand, epoch: Long, attempt: Int) {
        val link = active
        val target = link?.target
        if (link == null || target == null) {
            logger.w(TAG, "상대 기체 없음 — 송신 안 함: $command")      // actor 의 재전송·Timeout 이 처리한다
            return
        }
        val msg = try {
            CommandEncoder.encode(command, attempt, _state.value.home, target.first, target.second)
        } catch (e: IllegalArgumentException) {
            emitAck(CommandAck(epoch, command, CommandResult.Rejected(e.message ?: "보낼 수 없는 명령")))
            return
        }
        ackMatcher.sent(epoch, command, attempt)         // 송신 전에 — ACK 가 항목보다 먼저 오지 않게
        link.writer.send(msg)
    }

    override fun commandTimedOut(epoch: Long, command: VehicleCommand) {
        ackMatcher.timedOut(epoch, command, clock.nowNs())
    }

    override fun setStick(input: StickInput?) {
        stick.set(input)
    }

    override fun setVelocity(sp: VelocityBody?, epoch: Long) {
        if (!setpoint.set(sp, epoch)) logger.w(TAG, "1.5s 로 송신을 멈춘 epoch $epoch — setVelocity 거부")
    }

    private fun emitAck(ack: CommandAck) {
        if (!_acks.tryEmit(ack)) logger.w(TAG, "ACK 버퍼 가득 — 버림: $ack")
    }

    // ── 수신 ─────────────────────────────────────────

    private fun readLoop(link: Active, reducer: StateReducer) {
        try {
            link.transport.open()              // bind 후 첫 패킷까지 대기
        } catch (e: Exception) {
            if (active === link) fail(link, e)
            return
        }
        while (active === link) {
            val frame = try {
                link.transport.receive()
            } catch (e: ClosedChannelException) {
                return
            } catch (e: IOException) {
                // 상대 포트가 닫혀 ICMP 가 오면(PX4 재시작 중) 한 번 던진다 — 계속 읽어야 LOST → CONNECTED 로 돌아온다
                if (active === link) logger.w(TAG, "수신 오류, 계속 읽음: ${e.message}")
                continue
            } catch (e: Exception) {
                if (active === link) fail(link, e)
                return
            }
            onFrame(link, reducer, frame)
        }
    }

    /** 열기 실패·복구 못 할 수신 오류 — 연결을 접고 사유를 남긴다. */
    private fun fail(link: Active, e: Exception) {
        logger.w(TAG, "링크 실패", e)
        synchronized(lock) {
            if (active !== link) return
            active = null
            stats.reset()
            ackMatcher.clear()
            _state.value = VehicleState.INITIAL
            _error.value = e.message ?: e::class.simpleName
        }
        link.job.cancel()
        link.writer.close()
        link.transport.close()
    }

    private fun onFrame(link: Active, reducer: StateReducer, frame: MavFrame<out MavMessage<*>>) {
        val now = clock.nowNs()
        val msg = frame.message
        val sys = frame.systemId.toInt()
        val comp = frame.componentId.toInt()
        synchronized(lock) {
            if (active !== link) return                         // 끊은 뒤 늦게 도착한 프레임
            if (msg is MavCommandAck) {                         // 상태에는 쓰지 않는다
                ackMatcher.onAck(msg, now)?.let(::emitAck)
                return
            }
            if (msg is Heartbeat) {
                // 기체 하트비트만 — 다른 GCS·짐벌·컴패니언 하트비트가 상태와 LOST 판정을 덮지 않게
                if (msg.autopilot.value == MAV_AUTOPILOT_INVALID) return
                val target = link.target
                if (target != null && target != (sys to comp)) return
                link.target = sys to comp
            }
            when (msg) {
                is Timesync -> stats.onTimesync(msg, now)
                is CurrentMode -> stats.onCurrentMode(now)
            }
            val before = _state.value
            if (msg is Heartbeat && before.link != LinkState.CONNECTED) {    // 링크 수립(첫 연결·재수립)마다
                reducer.resetSession()
                MessageIntervalRequester.requestAll(link.writer, sys, comp)
                logger.i(TAG, "링크 수립: system $sys")
            }
            val next = reducer.reduce(before, msg, now)
            _state.value = if (msg is Heartbeat) next.copy(link = LinkState.CONNECTED) else next
        }
    }

    // ── 공용 ticker 의 송신 틱 (§12) ─────────────────

    private fun onTick(link: Active, nowNs: Long) {
        synchronized(lock) {
            if (active !== link) return
            val s = _state.value
            val next = linkAfter(s.link, s.lastHeartbeatNs, nowNs)
            if (next != s.link) {
                _state.value = s.copy(link = next)
                logger.w(TAG, "하트비트 ${HEARTBEAT_TIMEOUT_NS / 1_000_000}ms 없음 → LOST")
            }
        }
        stats.onTick(nowNs, link.writer.queueDepth, link.writer.lastLatencyMs)
        val sp = setpoint.onTick(nowNs)        // 워치독 단계는 상대를 몰라도 진행한다
        val target = link.target ?: return     // 상대를 안 뒤에만 송신 (회신 주소가 그때 정해진다)
        link.writer.send(
            StickStream.manualControl(
                stick.valueAt(nowNs),
                target.first
            )
        )   // 연결 중 상시 20Hz, LOST 포함 (§6)
        if (sp != null) link.writer.send(SetpointStream.message(sp, target.first, target.second))
        if (link.tickCount++ % TICKS_PER_SECOND == 0L) {
            link.writer.send(GCS_HEARTBEAT)
            link.writer.send(stats.timesyncRequest(nowNs))
        }
    }

    companion object {
        private const val TAG = "MavlinkSession"
        private const val TICKS_PER_SECOND = 20L
        private const val ACK_BUFFER = 64
        private const val MAV_AUTOPILOT_INVALID = 8u
        const val HEARTBEAT_TIMEOUT_NS = 3_000_000_000L

        /** CONNECTED 인데 하트비트가 3s 넘게 없으면 LOST. 그 밖은 그대로 (복귀는 하트비트 수신 쪽). */
        fun linkAfter(link: LinkState, lastHeartbeatNs: Long, nowNs: Long): LinkState =
            if (link == LinkState.CONNECTED && nowNs - lastHeartbeatNs > HEARTBEAT_TIMEOUT_NS) LinkState.LOST else link

        private val GCS_HEARTBEAT = Heartbeat(
            type = MavEnumValue.of(MavType.GCS),
            autopilot = MavEnumValue.of(MavAutopilot.INVALID),
            baseMode = MavBitmaskValue.fromValue(0u),
            customMode = 0u,
            systemStatus = MavEnumValue.of(MavState.ACTIVE),
            mavlinkVersion = 3u,
        )
    }
}