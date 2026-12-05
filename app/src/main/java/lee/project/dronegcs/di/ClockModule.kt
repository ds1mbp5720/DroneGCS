package lee.project.dronegcs.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import lee.project.dronegcs.domain.port.Clock
import lee.project.dronegcs.domain.port.Logger
import lee.project.dronegcs.domain.portui.UiClock
import lee.project.dronegcs.time.AndroidLogger
import lee.project.dronegcs.time.MonotonicClock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ClockModule {
    @Provides @Singleton fun monotonicClock(): MonotonicClock = MonotonicClock()
    @Provides fun clock(c: MonotonicClock): Clock = c
    @Provides fun uiClock(c: MonotonicClock): UiClock = c
    @Provides @Singleton fun logger(): Logger = AndroidLogger()
}