package lee.project.dronegcs

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import lee.project.dronegcs.domain.model.source.DetectionSourceId
import lee.project.dronegcs.domain.model.source.VideoSourceId
import lee.project.dronegcs.lifecycle.WifiLockHolder
import lee.project.dronegcs.source.SourceSelector
import javax.inject.Inject

@HiltAndroidApp
class DroneGcsApp : Application() {
    @Inject lateinit var sources: SourceSelector
    @Inject lateinit var wifiLock: WifiLockHolder

    override fun onCreate() {
        super.onCreate()
        // SourceSelector 생성자가 아니라 여기서 연다 — 생성 중 Provider.get() 이 @Singleton 재귀가 되지 않게 (§4.3)
        sources.select(VideoSourceId.FILE, DetectionSourceId.LITERT)
        wifiLock.start()
    }
}