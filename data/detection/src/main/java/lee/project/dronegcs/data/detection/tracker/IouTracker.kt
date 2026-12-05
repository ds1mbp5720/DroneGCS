package lee.project.dronegcs.data.detection.tracker

import lee.project.dronegcs.domain.model.perception.Box01
import lee.project.dronegcs.domain.model.perception.Detection
import kotlin.math.max
import kotlin.math.min

/**
 * 직전 상자와 IoU 가 큰 쌍부터 같은 라벨끼리 묶어 trackId 를 잇는다 (추적기는 여기 한 곳).
 * maxMissed 프레임까지 사라졌다 돌아오면 같은 id.
 * ponytail: 탐욕 매칭·위치 예측 없음 — 빠르게 엇갈리는 물체에서 id 가 바뀌면 칼만 예측을 붙인다.
 */
internal class IouTracker(private val minIou: Float = 0.3f, private val maxMissed: Int = 15) {
    private class Track(val id: Int, val label: String, var box: Box01, var missed: Int = 0)

    private val tracks = mutableListOf<Track>()
    private var nextId = 1

    fun assign(items: List<Detection>): List<Detection> {
        val pairs = buildList {
            tracks.forEachIndexed { ti, t ->
                items.forEachIndexed { di, d ->
                    if (t.label == d.label) iou(t.box, d.box).takeIf { it >= minIou }?.let { add(Triple(it, ti, di)) }
                }
            }
        }.sortedByDescending { it.first }

        val trackTaken = BooleanArray(tracks.size)
        val ids = IntArray(items.size)                      // 0 = 아직 없음
        for ((_, ti, di) in pairs) {
            if (trackTaken[ti] || ids[di] != 0) continue
            trackTaken[ti] = true
            ids[di] = tracks[ti].id
            tracks[ti].box = items[di].box
            tracks[ti].missed = 0
        }
        tracks.forEachIndexed { i, t -> if (!trackTaken[i]) t.missed++ }
        tracks.removeAll { it.missed > maxMissed }

        return items.mapIndexed { i, d ->
            val id = if (ids[i] != 0) ids[i] else nextId++.also { tracks += Track(it, d.label, d.box) }
            d.copy(trackId = id)
        }
    }

    private fun iou(a: Box01, b: Box01): Float {
        val w = min(a.cx + a.w / 2, b.cx + b.w / 2) - max(a.cx - a.w / 2, b.cx - b.w / 2)
        val h = min(a.cy + a.h / 2, b.cy + b.h / 2) - max(a.cy - a.h / 2, b.cy - b.h / 2)
        if (w <= 0f || h <= 0f) return 0f
        val inter = w * h
        return inter / (a.w * a.h + b.w * b.h - inter)
    }
}