package lee.project.dronegcs.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import lee.project.dronegcs.data.vehicle.VehicleStack
import lee.project.dronegcs.domain.port.Clock
import lee.project.dronegcs.domain.port.Logger
import lee.project.dronegcs.domain.portui.ConnectionControl
import lee.project.dronegcs.domain.portui.VehicleTelemetry
import javax.inject.Singleton

/** 연결 세션은 앱 범위 싱글턴 — 화면 이동·구성 변경에도 유지된다 (§12). */
@Module
@InstallIn(SingletonComponent::class)
object VehicleModule {
    @Provides @Singleton fun vehicleStack(clock: Clock, logger: Logger): VehicleStack = VehicleStack(clock, logger)
    @Provides fun telemetry(stack: VehicleStack): VehicleTelemetry = stack.telemetry
    @Provides fun connection(stack: VehicleStack): ConnectionControl = stack.connection
}