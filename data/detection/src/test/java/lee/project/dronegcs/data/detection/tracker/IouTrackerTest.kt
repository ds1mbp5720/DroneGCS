package lee.project.dronegcs.data.detection.tracker

import lee.project.dronegcs.domain.model.perception.Box01
import lee.project.dronegcs.domain.model.perception.Detection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class IouTrackerTest {
    private fun det(cx: Float, cy: Float, label: String = "person") =
        Detection(0, label, 0.9f, Box01(cx, cy, 0.2f, 0.3f), frameArrivalNs = 0, inferenceMs = 0f)

    @Test
    fun 같은_물체가_조금씩_움직이면_같은_id() {
        val t = IouTracker()
        val first = t.assign(listOf(det(0.30f, 0.5f))).single().trackId
        val second = t.assign(listOf(det(0.32f, 0.5f))).single().trackId
        assertEquals(first, second)
    }

    @Test
    fun 겹침이_낮으면_새_id() {
        val t = IouTracker()
        val first = t.assign(listOf(det(0.2f, 0.5f))).single().trackId
        val second = t.assign(listOf(det(0.8f, 0.5f))).single().trackId
        assertNotEquals(first, second)
    }

    @Test
    fun 몇_프레임_사라졌다_돌아오면_같은_id_오래_사라지면_새_id() {
        val t = IouTracker(maxMissed = 3)
        val id = t.assign(listOf(det(0.5f, 0.5f))).single().trackId
        repeat(3) { t.assign(emptyList()) }
        assertEquals(id, t.assign(listOf(det(0.5f, 0.5f))).single().trackId)
        repeat(4) { t.assign(emptyList()) }
        assertNotEquals(id, t.assign(listOf(det(0.5f, 0.5f))).single().trackId)
    }

    @Test
    fun 두_물체가_엇갈려도_id_가_바뀌지_않는다() {
        val t = IouTracker()
        // a 는 오른쪽으로, b 는 왼쪽으로 — 위아래로 조금 어긋난 채 x 가 겹쳤다 지나간다
        var ids: Pair<Int, Int>? = null
        for (k in 0..30) {
            val x = 0.2f + 0.02f * k
            val out = t.assign(listOf(det(x, 0.4f), det(1f - x, 0.6f)))
            val now = out[0].trackId to out[1].trackId
            if (ids == null) ids = now else assertEquals("k=$k", ids, now)
        }
    }

    @Test
    fun 라벨이_다르면_묶지_않는다() {
        val t = IouTracker()
        val person = t.assign(listOf(det(0.5f, 0.5f, "person"))).single().trackId
        val car = t.assign(listOf(det(0.5f, 0.5f, "car"))).single().trackId
        assertNotEquals(person, car)
    }
}