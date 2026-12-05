package lee.project.dronegcs.data.video.stats

/** 최근 1s 창에 도착한 프레임 수. 정지 중에는 0. */
internal class FpsWindow(private val windowNs: Long = 1_000_000_000L) {
    private val arrivals = ArrayDeque<Long>()

    @Synchronized
    fun add(arrivalNs: Long) = arrivals.addLast(arrivalNs)

    @Synchronized
    fun fps(nowNs: Long): Float {
        while (arrivals.isNotEmpty() && arrivals.first() <= nowNs - windowNs) arrivals.removeFirst()
        return arrivals.size * 1e9f / windowNs
    }
}