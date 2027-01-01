package io.github.dzhz.ui.glass.base

import io.github.dzhz.ui.glass.live.GlassCausticShader
import io.github.dzhz.ui.glass.live.topBarGradientSources
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.impl.use
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShaderPreparationTest {
    @Test
    fun onlyWarmRelatedProgramsAndKeepBounded() = runBlocking {
        assertTrue(glassPreparationOrder(3f) { false }.isEmpty())
        val planned = glassPreparationOrder(3f) { it == GlassCausticShader }
        assertEquals(topBarGradientSources(3f), planned)
        assertTrue(planned.size <= 2)
        assertTrue(topBarGradientSources(2.5f).size <= 1)
        assertTrue(topBarGradientSources(30f).size <= 1)
        val programs = List(3) { "half4 main(float2 p) { return half4(0.$it); }" }
        val staged = ShaderPreparation()
        try {
            for (key in programs) staged.prepare(key, { true })
            staged.prepare(programs.first(), { true }) { error("duplicate") }
            assertNull(staged.take(programs.last()))
            for (key in programs.take(2)) {
                checkNotNull(staged.take(key)).use { assertFalse(it.isClosed) }
                assertNull(staged.take(key))
            }
        } finally {
            staged.clear()
        }
    }

    @Test
    fun lostRaceAndMemoryPressureCannotPublish() = runBlocking {
        val staged = ShaderPreparation()
        val src = "half4 main(float2 p) { return half4(0.5); }"
        var needed = true
        val lost = RuntimeEffect.makeForShader(src)
        staged.prepare(src, { needed }) { needed = false; lost }
        assertTrue(lost.isClosed)
        val expired = RuntimeEffect.makeForShader(src)
        staged.prepare(src, { true }) { staged.clear(); expired }
        assertTrue(expired.isClosed)
        assertNull(staged.take(src))
        staged.prepare(src, { true })
        staged.clear()
        assertNull(staged.take(src))
    }

    @Test
    fun releaseUnusedOnlyAfterLastOwnerStops() = runBlocking {
        val staged = ShaderPreparation()
        val src = "half4 main(float2 p) { return half4(0.5); }"
        val program = RuntimeEffect.makeForShader(src)
        staged.withOwner {
            staged.withOwner { staged.prepare(src, { true }) { program } }
            assertFalse(program.isClosed)
        }
        assertTrue(program.isClosed)
        assertNull(staged.take(src))
    }

    @Test
    fun actualConsumerUsesProgramAndBuildersAreIndependent() = runBlocking {
        val src = "uniform float alpha; half4 main(float2 p) { return half4(alpha); }"
        idlePrograms.prepare(src, { true })
        RuntimeShader(src).asSkikoRuntimeShader().close()
        val shader = sharedShader(src)
        assertNull(idlePrograms.take(src))
        shader.setFloatUniform("alpha", 0.5f)
        shader.asSkikoRuntimeShader().use { it.makeShader().close() }
    }
}
