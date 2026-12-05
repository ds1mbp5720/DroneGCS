package lee.project.dronegcs.di.source

import dagger.MapKey
import lee.project.dronegcs.domain.model.source.DetectionSourceId
import lee.project.dronegcs.domain.model.source.VideoSourceId

@MapKey
annotation class VideoSourceKey(val value: VideoSourceId)

@MapKey
annotation class DetectionSourceKey(val value: DetectionSourceId)