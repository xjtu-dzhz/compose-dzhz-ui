// 改自 kyant backdrop 2.0.1（https://github.com/Kyant0/AndroidLiquidGlass ，Apache-2.0，Copyright 2025 Kyant），见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.base

import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.FilterTileMode
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.asComposeShader
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.skiaShader
import org.jetbrains.skia.impl.use
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

actual fun RuntimeShader(shaderString: String): RuntimeShader =
    RuntimeEffect.makeForShader(shaderString).use { SkikoRuntimeShader(RuntimeShaderBuilder(it)) }

internal actual fun sharedShader(source: String): RuntimeShader =
    idlePrograms.take(source)?.use { SkikoRuntimeShader(RuntimeShaderBuilder(it)) } ?: RuntimeShader(source)

actual fun RuntimeShader.asComposeShader(): Shader {
    return this.asSkikoRuntimeShader().makeShader().asComposeShader()
}

fun RuntimeShader.asSkikoRuntimeShader(): RuntimeShaderBuilder {
    return (this as SkikoRuntimeShader).shader
}

actual fun ImageBitmap.toLinearShader(): Shader =
    asSkiaBitmap().makeShader(
        FilterTileMode.CLAMP,
        FilterTileMode.CLAMP,
        SamplingMode.LINEAR,
    ).asComposeShader()

internal class SkikoRuntimeShader(val shader: RuntimeShaderBuilder) : RuntimeShader {

    override fun setInputShader(name: String, shader: Shader) {
        this.shader.child(name, shader.skiaShader)
    }

    override fun setFloatUniform(name: String, value: Float) {
        shader.uniform(name, value)
    }

    override fun setFloatUniform(name: String, value1: Float, value2: Float) {
        shader.uniform(name, value1, value2)
    }

    override fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float) {
        shader.uniform(name, value1, value2, value3)
    }

    override fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float, value4: Float) {
        shader.uniform(name, value1, value2, value3, value4)
    }

    override fun setFloatUniform(name: String, values: FloatArray) {
        shader.uniform(name, values)
    }

    override fun setIntUniform(name: String, value: Int) {
        shader.uniform(name, value)
    }

    override fun setIntUniform(name: String, value1: Int, value2: Int) {
        shader.uniform(name, value1, value2)
    }

    override fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int) {
        shader.uniform(name, value1, value2, value3)
    }

    override fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int, value4: Int) {
        shader.uniform(name, value1, value2, value3, value4)
    }

    override fun setIntUniform(name: String, values: IntArray) {
        throw UnsupportedOperationException("Setting int array uniforms is not supported on Skia RuntimeShader.")
    }

    override fun setColorUniform(name: String, color: Color) {
        val srgb = color.convert(ColorSpaces.Srgb)
        // `layout(color)` 的 uniform 要的是没预乘的 sRGB（安卓传的就是），上游这里先预乘了，半透明色会偏暗
        shader.uniform(name, srgb.red, srgb.green, srgb.blue, srgb.alpha)
    }
}

actual fun isRuntimeShaderSupported(): Boolean = true
