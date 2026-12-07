package lee.project.dronegcs.data.vehicle.thread

import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import java.util.concurrent.Executors

/** 수신·송신·ticker 전용 스레드를 모듈 안에서 만든다 — 바깥 qualifier 가 필요 없다 (§12). 앱 수명과 같다. */
internal class DedicatedThreads {
    val reader: ExecutorCoroutineDispatcher = single("mav-reader")
    val writer: ExecutorCoroutineDispatcher = single("mav-writer")
    val ticker: ExecutorCoroutineDispatcher = single("mav-ticker")

    private fun single(name: String) =
        Executors.newSingleThreadExecutor { Thread(it, name).apply { isDaemon = true } }.asCoroutineDispatcher()
}