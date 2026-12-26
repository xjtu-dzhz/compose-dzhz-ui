package io.github.dzhz.ui.glass.live

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GlassScrollPhysicsTest {
    private val frame = 1f / 60f

    private fun settle(physics: GlassScrollPhysics): Int {
        var elapsed = 0f
        repeat(2000) {
            elapsed += frame * 1000f
            if (!physics.update(frame, elapsed)) return physics.current
        }
        error("甩动一直没停")
    }

    /** 甩出去以后切到别的应用，半小时才回来：离开的时间一次加进去。 */
    @Test fun aFlingSurvivesHalfAnHourInTheBackground() {
        for (velocity in listOf(800, -800, 6000, -20000)) {
            val stopped = GlassScrollPhysics(1).apply { fling(500, velocity, frame) }.let(::settle)
            val physics = GlassScrollPhysics(1).apply { fling(500, velocity, frame) }
            val away = 30f * 60f
            physics.update(frame, 16f)
            assertFalse(physics.update(away, away * 1000f), "速度 $velocity 回来后还在动")
            // 逐帧走会在离终点几像素、慢得看不出时停；一次推到头就是终点
            assertTrue(abs(stopped - physics.current) <= 6, "速度 $velocity 停在 ${physics.current}，正常是 $stopped")
        }
    }

    @Test fun aFasterFlingGoesFurther() {
        val slow = GlassScrollPhysics(1).apply { fling(0, 1000, frame) }.let(::settle)
        val fast = GlassScrollPhysics(1).apply { fling(0, 4000, frame) }.let(::settle)
        assertTrue(slow > 0 && fast > slow, "$slow / $fast")
    }
}
