package io.github.dzhz.ui.rive

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RiveSessionTest {
    private val required = mapOf("progress" to RiveProperty.NUMBER, "done" to RiveProperty.TRIGGER)
    private val binding = RiveBinding("Status", required, mapOf("hint" to RiveProperty.NUMBER))

    private class Recorder : RiveSink {
        val messages = mutableListOf<String>()
        override fun number(name: String, value: Float) { messages += "$name=$value" }
        override fun fire(name: String) { messages += name }
    }

    @Test
    fun batchesOnlyNumbersAndFlushesBeforeEveryTrigger() {
        val sink = Recorder()
        val player = RiveSession(binding, required, sink, true) { error("unexpected failure") }
        player.number("progress", 1f)
        player.number("progress", 2f)
        assertTrue(sink.messages.isEmpty())
        player.fire("done")
        player.fire("done")
        player.number("progress", 3f)
        player.flush()
        player.flush()
        assertEquals(listOf("progress=2.0", "done", "done", "progress=3.0"), sink.messages)
    }

    @Test
    fun pauseAndDisposeAffectOnlyOnePlayer() {
        val left = Recorder()
        val right = Recorder()
        val first = RiveSession(binding, required, left, false, null)
        val second = RiveSession(binding, required, right, true, null)
        first.number("progress", 1f)
        first.fire("done")
        first.flush()
        assertTrue(left.messages.isEmpty())
        first.number("progress", 2f)
        first.setActive(true)
        first.flush()
        first.number("progress", 3f)
        first.close()
        first.setActive(true)
        first.fire("done")
        first.flush()
        second.fire("done")
        assertEquals(listOf("progress=2.0"), left.messages)
        assertEquals(listOf("done"), right.messages)
        assertFalse(first.isPlaying)
    }

    @Test
    fun ignoresUnsupportedMismatchedAndNonFiniteInputs() {
        assertFalse(binding.accepts(required + ("done" to RiveProperty.NUMBER)))
        assertFalse(binding.accepts(required - "progress"))
        val schema = required + ("hint" to RiveProperty.TRIGGER) + ("extra" to RiveProperty.NUMBER)
        assertTrue(binding.accepts(schema))
        val sink = Recorder()
        val session = RiveSession(binding, schema, sink, true, null)
        session.number("hint", 7f)
        session.number("progress", Float.NaN)
        session.number("extra", 2f)
        session.fire("progress")
        session.fire("hint")
        assertEquals(required, session.properties)
        assertFalse(session.pending)
        assertTrue(sink.messages.isEmpty())
    }

    @Test
    fun failedBatchDoesNotSendTriggerOrReportTwice() {
        var failures = 0
        val broken = object : RiveSink {
            override fun number(name: String, value: Float) = error("closed")
            override fun fire(name: String) = throw AssertionError("trigger after failed number")
        }
        val session = RiveSession(binding, required, broken, true) { failures++ }
        session.number("progress", 1f)
        session.fire("done")
        session.fire("done")
        assertEquals(1, failures)
        assertFalse(session.isPlaying)
    }
}
