package lee.project.dronegcs.core.video.frame

import androidx.test.runner.AndroidJUnit4
import org.junit.Assert
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FramePoolTest {

    @Test
    fun 소비자가_쥔_버퍼는_생산자가_다시_잡지_못한다() {
        val pool = FramePool(4, 4, size = 1)
        val frame = pool.claim()!!.publish(arrivalNs = 1, rtpTimestamp = null)
        Assert.assertNotNull(frame.tryAcquire())        // 소비자 참조
        frame.release()                          // 생산자가 다음 프레임으로 교체
        Assert.assertNull(pool.claim())                 // 소비자가 아직 쥐고 있다
        frame.release()                          // 소비자 사용 끝
        Assert.assertNotNull(pool.claim())
    }

    @Test
    fun 풀이_고갈되면_null_로_드롭한다() {
        val pool = FramePool(4, 4, size = 2)
        Assert.assertNotNull(pool.claim())
        Assert.assertNotNull(pool.claim())
        Assert.assertNull(pool.claim())
    }

    @Test
    fun 같은_버퍼라도_발행마다_새_래퍼다() {
        val pool = FramePool(4, 4, size = 1)
        val first = pool.claim()!!.publish(1, null)
        first.release()
        val second = pool.claim()!!.publish(2, null)
        Assert.assertNotSame(first, second)
    }

    @Test
    fun 재사용된_버퍼는_세대가_달라_옛_래퍼로_잡을_수_없다() {
        val pool = FramePool(4, 4, size = 1)
        val old = pool.claim()!!.publish(1, null)
        old.release()
        val current = pool.claim()!!.publish(2, null)   // 같은 버퍼, 세대 +1, 참조 > 0
        Assert.assertNull(old.tryAcquire())                    // ABA — 참조 수만 보면 잡혔을 것
        Assert.assertNotNull(current.tryAcquire())
    }

    @Test
    fun 발행_뒤_교체된_프레임은_잡을_수_없다() {
        val pool = FramePool(4, 4, size = 2)
        val frame = pool.claim()!!.publish(1, null)
        frame.release()                                 // 아무도 받지 못하고 교체됨
        Assert.assertNull(frame.tryAcquire())
    }
}