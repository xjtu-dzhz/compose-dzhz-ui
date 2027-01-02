package io.github.dzhz.ui.nav

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ContentVersionTest {
    @Test
    fun retainsPreviousValidContentDuringAsyncDelayAndCommitsAtomically() {
        val gate = VersionedContentGate<String>()
        gate.bind("weather", transitionEpoch = 1L)
        assertTrue(gate.tryCommit("weather", transitionEpoch = 1L, version = 1L, value = "23°"))
        assertEquals("23°", gate.currentValue)

        // 同一卡片开启新转场代次但内容仍在异步生成期间，保留同一张卡的有效内容。
        gate.bind("weather", transitionEpoch = 2L)
        assertEquals("23°", gate.currentValue)

        // 旧代次或旧版本迟到结果被拒绝。
        assertFalse(gate.tryCommit("weather", transitionEpoch = 1L, version = 2L, value = "stale-epoch"))
        assertFalse(gate.tryCommit("weather", transitionEpoch = 2L, version = 1L, value = "stale-version"))
        assertEquals("23°", gate.currentValue)

        // 匹配当前代次且版本更新的异步结果原子交接。
        assertTrue(gate.tryCommit("weather", transitionEpoch = 2L, version = 2L, value = "24°"))
        assertEquals("24°", gate.currentValue)
        assertEquals(2, gate.acceptedCount)
        assertEquals(2, gate.rejectedStaleCount)
    }

    @Test
    fun switchingCardsNeverLeaksPreviousCardContent() {
        val gate = VersionedContentGate<String>()
        gate.bind("weather", transitionEpoch = 1L)
        assertTrue(gate.tryCommit("weather", transitionEpoch = 1L, version = 1L, value = "weather-v1"))

        gate.bind("todo", transitionEpoch = 2L)
        assertNull(gate.currentValue)
        assertFalse(gate.tryCommit("weather", transitionEpoch = 1L, version = 2L, value = "weather-late"))
        assertNull(gate.currentValue)

        assertTrue(gate.tryCommit("todo", transitionEpoch = 2L, version = 1L, value = "todo-v1"))
        assertEquals("todo-v1", gate.currentValue)
    }
}
