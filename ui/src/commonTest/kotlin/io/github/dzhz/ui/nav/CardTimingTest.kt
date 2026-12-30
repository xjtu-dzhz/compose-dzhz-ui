package io.github.dzhz.ui.nav

import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Rect
import io.github.dzhz.ui.motion.SystemMotion
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

class CardTimingTest {
    private val card = Rect(16f, 116f, 102f, 202f)
    private val screen = Rect(0f, 0f, 400f, 800f)
    private val rates = listOf(60, 90, 120)

    @Test fun disablingAnimationsSettlesImmediatelyEvenOnTheFirstFrameOrDuringAReversal() {
        val motion = CardMotion(card)
        motion.advance(0L, screen, CardMotion.Mode.Open)
        motion.advance(80_000_000L, screen, CardMotion.Mode.Open)
        try {
            SystemMotion.attach(object : MotionDurationScale { override val scaleFactor = 0f })
            motion.advance(80_000_000L, card, CardMotion.Mode.Pop)
            assertEquals(card, motion.rect)
            assertTrue(motion.settled)
            motion.advance(81_000_000L, screen, CardMotion.Mode.Open)
            assertEquals(screen, motion.rect)
            assertTrue(motion.settled)
        } finally {
            SystemMotion.attach(null)
        }
    }

    @Test fun twoWindowsCanAdvanceIndependently() {
        val animated = CardMotion(card)
        val still = CardMotion(card)
        for (t in listOf(0L, 16_000_000L, 32_000_000L)) {
            animated.advance(t, screen, CardMotion.Mode.Open, scale = 1f)
            still.advance(t, screen, CardMotion.Mode.Open, scale = 0f)
        }
        assertTrue(animated.rect.width > card.width && animated.rect.width < screen.width)
        assertEquals(screen, still.rect)
        assertTrue(still.settled)
    }

    @Test fun smallCardStartsGentlyAcrossRefreshRates() {
        for (hz in rates) {
            val motion = CardMotion(card)
            motion.advance(0L, screen, CardMotion.Mode.Open)
            assertEquals(card, motion.rect)
            // 比较相同的前 16.7 ms。90 Hz 在第一帧后再补半帧，120 Hz 走两帧。
            val until = 1_000_000_000L / 60
            var frame = 1
            var now = 0L
            while (now < until) {
                now = minOf(frame++ * 1_000_000_000L / hz, until)
                val previous = motion.rect
                motion.advance(now, screen, CardMotion.Mode.Open)
                val next = motion.rect
                assertTrue(next.height > previous.height && next.width > previous.width)
                assertTrue(next.height <= card.height * 1.2f, "$hz Hz, $now ns: ${next.height}")
            }
        }
    }

    @Test fun openingAndClosingReach95PercentAtSimilarTimes() {
        for (hz in rates) {
            val open = timeTo95Percent(card, screen, CardMotion.Mode.Open, hz)
            val close = timeTo95Percent(screen, card, CardMotion.Mode.Pop, hz)
            // 两帧目标，两个到位时刻分别向上取整，最多再差一帧。
            val tolerance = (3_000_000_000L + hz - 1) / hz
            assertTrue(abs(open - close) <= tolerance, "$hz Hz: open=$open ns, close=$close ns")
        }
    }

    // 分别按各自的总行程归一化，任一维度没到位都不算完成。测试卡偏离两条中线。
    private fun timeTo95Percent(from: Rect, to: Rect, mode: CardMotion.Mode, hz: Int): Long {
        val motion = CardMotion(from)
        motion.advance(0L, to, mode)
        for (frame in 1..hz) {
            val now = frame * 1_000_000_000L / hz
            motion.advance(now, to, mode)
            val rect = motion.rect
            val remaining = maxOf(
                abs((rect.width - to.width) / (from.width - to.width)),
                abs((rect.height - to.height) / (from.height - to.height)),
                abs((rect.center.x - to.center.x) / (from.center.x - to.center.x)),
                abs((rect.center.y - to.center.y) / (from.center.y - to.center.y)),
            )
            if (remaining <= 0.05f) return now
        }
        fail("$mode at $hz Hz did not reach 95% within one second")
    }

    @Test fun sizeChangesStayEvenThroughTheMiddleOfTheTransition() {
        for (hz in rates) {
            for (mode in listOf(CardMotion.Mode.Open, CardMotion.Mode.Pop)) {
                val from = if (mode == CardMotion.Mode.Open) card else screen
                val to = if (mode == CardMotion.Mode.Open) screen else card
                val motion = CardMotion(from)
                motion.advance(0L, to, mode)
                var previous = 0f
                repeat(hz / 2) { i ->
                    val start = motion.rect.height
                    motion.advance((i + 1) * 1_000_000_000L / hz, to, mode)
                    // 速度按一秒能完成几次全程计算，检查中段峰值和相邻帧速度变化。
                    val speed = (motion.rect.height - start) * hz / (to.height - from.height)
                    assertTrue(speed <= 7f, "$mode $hz Hz, frame $i, speed=$speed")
                    assertTrue(abs(speed - previous) <= 100f / hz, "$mode $hz Hz, frame $i, $previous → $speed")
                    previous = speed
                }
            }
        }
    }

    @Test fun stalledOpeningResumesWithoutCatchingUpInOneFrame() {
        val motion = CardMotion(card)
        motion.advance(0L, screen, CardMotion.Mode.Open)
        motion.advance(300_000_000L, screen, CardMotion.Mode.Open)
        val afterStall = motion.rect
        assertTrue(afterStall.height > card.height && afterStall.height < card.height * 1.65f)
        motion.advance(316_666_667L, screen, CardMotion.Mode.Open)
        assertTrue(motion.rect.height > afterStall.height && motion.rect.height < screen.height / 2f)
    }

    @Test fun sustainedSlowFramesTrackTheClockInBothDirections() {
        for (mode in listOf(CardMotion.Mode.Open, CardMotion.Mode.Pop)) {
            val from = if (mode == CardMotion.Mode.Open) card else screen
            val to = if (mode == CardMotion.Mode.Open) screen else card
            val motion = CardMotion(from)
            motion.advance(0L, to, mode)
            var now = 0L
            for (ms in listOf(60, 55, 70, 65, 60)) {
                now += ms * 1_000_000L
                motion.advance(now, to, mode)
            }
            val rect = motion.rect
            assertTrue(abs(rect.height - to.height) <= 0.03f * (screen.height - card.height))
            assertTrue(abs(rect.width - to.width) <= 0.03f * (screen.width - card.width))
        }
    }

    @Test fun verySlowFramesReachFullSizeByNavigationHandoff() {
        try {
            for (scale in listOf(1f, 0.5f)) {
                SystemMotion.attach(object : MotionDurationScale { override val scaleFactor = scale })
                val motion = CardMotion(card)
                motion.advance(0L, screen, CardMotion.Mode.Open)
                val duration = (460L * scale).toLong()
                var now = 0L
                while (now < duration) {
                    now = minOf(now + 120L, duration)
                    motion.advance(now * 1_000_000L, screen, CardMotion.Mode.Open)
                }
                assertTrue(abs(motion.rect.width - screen.width) < screen.width * 0.03f, "$scale: ${motion.rect}")
                assertTrue(abs(motion.rect.height - screen.height) < screen.height * 0.03f, "$scale: ${motion.rect}")
            }
        } finally {
            SystemMotion.attach(null)
        }
    }

    @Test fun faceFollowsPressButStopsGrowingAt118Percent() {
        assertEquals(0.95f, CardZoom.faceScale(0.95f))
        assertEquals(1f, CardZoom.faceScale(1f))
        var previous = 1f
        for (step in 1..1000) {
            val scale = CardZoom.faceScale(1f + step / 100f)
            assertTrue(scale > 1f && scale >= previous && scale <= 1.18f, "step=$step scale=$scale")
            previous = scale
        }
    }
}
