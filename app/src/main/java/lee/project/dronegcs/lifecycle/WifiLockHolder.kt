package lee.project.dronegcs.lifecycle

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import lee.project.dronegcs.di.source.AppScope
import lee.project.dronegcs.domain.model.vehicle.LinkState
import lee.project.dronegcs.domain.portui.ConnectionControl
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 링크가 열려 있는 동안(CONNECTING·CONNECTED·LOST) Wi-Fi 저지연 락을 쥐고, DISCONNECTED 면 놓는다 (§13).
 * 저지연 락은 화면이 켜져 있을 때만 효과가 있어, 화면이 꺼져도 수신 스레드가 돌게 CPU 락도 함께 쥔다.
 */
@Singleton
class WifiLockHolder @Inject constructor(
    @ApplicationContext context: Context,
    private val connection: ConnectionControl,
    @AppScope private val scope: CoroutineScope,
) {
    private val wifi = (context.getSystemService(Context.WIFI_SERVICE) as WifiManager)
        .createWifiLock(WIFI_MODE, "dronegcs:link").apply { setReferenceCounted(false) }
    private val cpu = (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "dronegcs:link").apply { setReferenceCounted(false) }

    fun start() {
        connection.state
            .map { it != LinkState.DISCONNECTED }
            .distinctUntilChanged()
            .onEach { open ->
                if (open) {
                    wifi.acquire()
                    cpu.acquire()            // 끊기 전까지 — 비행 중 시간 제한을 두지 않는다
                } else {
                    if (wifi.isHeld) wifi.release()
                    if (cpu.isHeld) cpu.release()
                }
            }
            .launchIn(scope)
    }

    private companion object {
        val WIFI_MODE =
            if (Build.VERSION.SDK_INT >= 29) WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            else @Suppress("DEPRECATION") WifiManager.WIFI_MODE_FULL_HIGH_PERF
    }
}