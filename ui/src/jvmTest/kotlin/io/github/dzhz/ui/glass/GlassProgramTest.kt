package io.github.dzhz.ui.glass

import androidx.compose.ui.graphics.Shader
import io.github.dzhz.ui.glass.base.RuntimeShader
import kotlin.test.Test
import kotlin.test.assertEquals

/** 卡片玻璃的参数只写变了的：漏写会把上一张卡的位置、圆角画到这一张上。 */
class GlassProgramTest {
    private class Recorder(real: RuntimeShader) : RuntimeShader by real {
        val writes = mutableListOf<String>()

        override fun setInputShader(name: String, shader: Shader) { writes += name }

        override fun setFloatUniform(name: String, value: Float) { writes += name }

        override fun setFloatUniform(name: String, value1: Float, value2: Float) { writes += name }
    }

    private val shader = Recorder(RuntimeShader("uniform float r; uniform float2 at; half4 main(float2 p) { return half4(r + at.x); }"))
    private val program = GlassProgram(shader)

    private fun draw(r: Float, x: Float, y: Float): List<String> {
        shader.writes.clear()
        program.bind { set("r", r); set("at", x, y) }
        return shader.writes.toList()
    }

    @Test fun onlyChangedParametersAreWritten() {
        assertEquals(listOf("r", "at"), draw(8f, 0f, 0f))
        assertEquals(emptyList(), draw(8f, 0f, 0f))
        assertEquals(listOf("at"), draw(8f, 0f, 1f))
        assertEquals(listOf("r"), draw(20f, 0f, 1f))
        program.invalidate()
        assertEquals(listOf("r", "at"), draw(20f, 0f, 1f))
    }

    @Test fun aFailedWriteStartsOver() {
        draw(8f, 0f, 0f)
        runCatching { program.bind { set("r", 9f); error("断了") } }
        assertEquals(listOf("r", "at"), draw(9f, 0f, 0f))
    }
}
