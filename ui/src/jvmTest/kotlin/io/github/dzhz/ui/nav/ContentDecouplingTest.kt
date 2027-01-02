package io.github.dzhz.ui.nav

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ContentDecouplingTest {
    private val origin = Rect(60f, 1100f, 620f, 1620f)
    private val full = Rect(0f, 0f, 1280f, 2832f)
    private val frame120Ns = 8_333_333L
    private val frame60Ns = 16_666_667L

    @Test
    fun seedFirstFrameEliminatesIdleLatchAndClampsOrRejectsStaleSeeds() {
        // 120 Hz（delta = 8.33 ms）：首步直接推进，无空帧。
        val m120 = CardMotion(origin)
        val now120 = 100_000_000L
        m120.seedFirstFrame(now120 - frame120Ns)
        m120.advance(now120, full, CardMotion.Mode.Open, scale = 1f)
        assertTrue(m120.grown(origin.size, full.size) > 0f)

        // 60 Hz 与 30 ms 种子：首步被严格夹紧至 <= 17 ms。
        val m60 = CardMotion(origin)
        val m30 = CardMotion(origin)
        val now = 200_000_000L
        m60.seedFirstFrame(now - 17_000_000L)
        m30.seedFirstFrame(now - 30_000_000L)
        m60.advance(now, full, CardMotion.Mode.Open, scale = 1f)
        m30.advance(now, full, CardMotion.Mode.Open, scale = 1f)
        assertEquals(m60.rect, m30.rect)
        assertTrue(m60.grown(origin.size, full.size) > 0f)

        // 卡顿（> 50 ms）或倒退时间戳：安全退回 elapsed = 0，不跳帧。
        val mStall = CardMotion(origin)
        mStall.seedFirstFrame(now - 120_000_000L)
        mStall.advance(now, full, CardMotion.Mode.Open, scale = 1f)
        assertEquals(0f, mStall.grown(origin.size, full.size))

        val mBack = CardMotion(origin)
        mBack.seedFirstFrame(now + 10_000_000L)
        mBack.advance(now, full, CardMotion.Mode.Open, scale = 1f)
        assertEquals(0f, mBack.grown(origin.size, full.size))

        // Held 模式忽略种子。
        val mHeld = CardMotion(origin)
        mHeld.seedFirstFrame(now - frame120Ns)
        mHeld.advance(now, full, CardMotion.Mode.Held, scale = 1f)
        assertEquals(origin, mHeld.rect)

        // 确认 60 Hz 种子步长大于 120 Hz，说明夹紧逻辑而非固定常量生效。
        assertTrue(m60.grown(origin.size, full.size) > m120.grown(origin.size, full.size))
        assertTrue(frame60Ns > frame120Ns)
    }

    @Test
    fun async50msContentDelayKeepsMotionIdenticalAndRejectsStaleResults() {
        // 对照 A：正常；对照 B：详情内容异步晚到 50 ms（不阻塞 UI 线程，经 VersionedContentGate 原子交接）。
        val motionA = CardMotion(origin)
        val motionB = CardMotion(origin)
        val gateB = VersionedContentGate<String>()
        gateB.bind("weather", transitionEpoch = 1L)
        assertTrue(gateB.tryCommit("weather", transitionEpoch = 1L, version = 1L, value = "prev"))

        var now = 1_000_000_000L
        motionA.advance(now, full, CardMotion.Mode.Open, scale = 1f)
        motionB.advance(now, full, CardMotion.Mode.Open, scale = 1f)

        val positionsA = mutableListOf<Rect>()
        val positionsB = mutableListOf<Rect>()
        // 50 ms 窗口内 6 个 120 Hz 帧：两者必须呈现 6/6 个互不相同位置且逐位一致。
        repeat(6) {
            now += frame120Ns
            motionA.advance(now, full, CardMotion.Mode.Open, scale = 1f)
            motionB.advance(now, full, CardMotion.Mode.Open, scale = 1f)
            positionsA += motionA.rect
            positionsB += motionB.rect
            assertEquals("prev", gateB.currentValue)
        }
        assertEquals(6, positionsA.toSet().size)
        assertEquals(6, positionsB.toSet().size)
        assertEquals(positionsA, positionsB)

        // 50 ms 后新版本到达，原子交接成功；迟到旧版本被拒绝。
        assertTrue(gateB.tryCommit("weather", transitionEpoch = 1L, version = 2L, value = "fresh"))
        assertEquals("fresh", gateB.currentValue)
        assertFalse(gateB.tryCommit("weather", transitionEpoch = 1L, version = 1L, value = "stale"))

        // 覆盖 25% / 50% / 75% 中途反向及跨卡切换隔离。
        for (targetGrown in listOf(0.25f, 0.50f, 0.75f)) {
            val rev = CardMotion(origin)
            val gate = VersionedContentGate<String>()
            gate.bind("weather", transitionEpoch = 10L)
            assertTrue(gate.tryCommit("weather", transitionEpoch = 10L, version = 1L, value = "weather-v1"))
            var t = 2_000_000_000L
            rev.advance(t, full, CardMotion.Mode.Open, scale = 1f)
            var guard = 0
            while (rev.grown(origin.size, full.size) < targetGrown && guard++ < 120) {
                t += frame120Ns
                rev.advance(t, full, CardMotion.Mode.Open, scale = 1f)
            }
            val beforeReverse = rev.rect
            gate.bind("todo", transitionEpoch = 11L)
            assertFalse(gate.tryCommit("weather", transitionEpoch = 10L, version = 2L, value = "weather-late"))
            assertTrue(gate.rejectedStaleCount >= 1)
            assertEquals(null, gate.currentValue)

            t += frame120Ns
            rev.advance(t, origin, CardMotion.Mode.Pop, scale = 1f)
            // 反向从当下位置连续接管，不瞬移回终点或起点。
            assertTrue(rev.rect.width <= full.width)
            assertTrue(rev.rect.width > origin.width * 0.9f)
            assertTrue(kotlin.math.abs(rev.rect.left - beforeReverse.left) < full.width * 0.15f)
        }
    }

    @Test
    fun uiThreadBusy50msStallsOnlyOneStepAndClampsRecovery() {
        // 对照 C：UI 线程真实忙碌 50 ms，与异步延迟发布严格分开。
        val motion = CardMotion(origin)
        val start = 3_000_000_000L
        motion.advance(start, full, CardMotion.Mode.Open, scale = 1f)
        val before = motion.rect

        // 模拟真实 50 ms 阻塞后恢复：单帧步长被夹紧在 MAX_FRAME_SECONDS（34 ms）内。
        val afterStall = start + 50_000_000L
        motion.advance(afterStall, full, CardMotion.Mode.Open, scale = 1f)
        val clamped = CardMotion(origin)
        clamped.advance(start, full, CardMotion.Mode.Open, scale = 1f)
        clamped.advance(start + 34_000_000L, full, CardMotion.Mode.Open, scale = 1f)

        assertEquals(clamped.rect, motion.rect)
        assertTrue(motion.rect != before)
        assertTrue(motion.grown(Size(origin.width, origin.height), Size(full.width, full.height)) < 0.35f)
    }
}
