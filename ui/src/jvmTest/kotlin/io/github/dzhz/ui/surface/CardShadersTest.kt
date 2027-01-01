package io.github.dzhz.ui.surface

import io.github.dzhz.ui.glass.base.asSkikoRuntimeShader
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class CardShadersTest {
    @Test
    fun oneProgramPerFieldAndOneBuilderPerCard() {
        val shaders = cardShaders() as SkikoCardShaders
        assertNull(shaders.effect)
        val first = shaders.create().asSkikoRuntimeShader()
        val program = assertNotNull(shaders.effect)
        try {
            repeat(33) {
                val next = shaders.create().asSkikoRuntimeShader()
                assertNotSame(first, next)
                assertSame(program, shaders.effect)
                next.close()
            }
            assertFalse(program.isClosed)
        } finally {
            first.close()
            shaders.onForgotten()
        }
        assertTrue(program.isClosed)
        assertNull(shaders.effect)
    }

    @Test
    fun abandoningOneFieldLeavesTheOtherIntact() {
        val a = SkikoCardShaders()
        val b = SkikoCardShaders()
        try {
            a.create().asSkikoRuntimeShader().close()
            b.create().asSkikoRuntimeShader().close()
            val first = assertNotNull(a.effect)
            val second = assertNotNull(b.effect)
            assertNotSame(first, second)
            a.onAbandoned()
            assertTrue(first.isClosed)
            assertFalse(second.isClosed)
        } finally {
            a.onForgotten()
            b.onForgotten()
        }
    }
}
