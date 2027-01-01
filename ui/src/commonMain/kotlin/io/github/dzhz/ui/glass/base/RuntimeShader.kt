// 改自 kyant backdrop 2.0.1（https://github.com/Kyant0/AndroidLiquidGlass ，Apache-2.0，Copyright 2025 Kyant），见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.base

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shader

expect fun RuntimeShader(shaderString: String): RuntimeShader

expect fun RuntimeShader.asComposeShader(): Shader

/**
 * 图片转成双线性采样、边缘夹取的着色器，给 [RuntimeShader.setInputShader] 当子着色器用。
 * 不直接用 Compose 的 `ImageShader`：子着色器里取样时拿不到画笔的过滤标志，Android 上会退成最近邻，放大时一格一格的。
 */
expect fun ImageBitmap.toLinearShader(): Shader

interface RuntimeShader {

    /** 给着色器里的 `uniform shader name;` 接一个子着色器（比如 [toLinearShader] 的图）。 */
    fun setInputShader(name: String, shader: Shader)

    fun setFloatUniform(name: String, value: Float)
    fun setFloatUniform(name: String, value1: Float, value2: Float)
    fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float)
    fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float, value4: Float)
    fun setFloatUniform(name: String, values: FloatArray)

    fun setIntUniform(name: String, value: Int)
    fun setIntUniform(name: String, value1: Int, value2: Int)
    fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int)
    fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int, value4: Int)
    fun setIntUniform(name: String, values: IntArray)

    fun setColorUniform(name: String, color: Color)
}

expect fun isRuntimeShaderSupported(): Boolean

/**
 * 整个进程每种着色器只编译一次：每个玻璃节点各编一份的话，一页几十张卡在第一次绘制那一帧里各编一遍。
 *
 * 共用是安全的：每处使用前都把这种着色器的全部参数重设一遍，取用时拿的是当时的快照，之后别处再改不影响已经录下的。
 * 只在 UI 线程使用。
 */
object SharedRuntimeShaders {
    private val shaders = mutableMapOf<String, RuntimeShader>()

    internal fun containsProgram(source: String): Boolean = source in shaders

    fun obtainRuntimeShader(key: String, string: String): RuntimeShader = shaders.getOrPut(key) { sharedShader(string) }
}

// 只有 UI 线程的共享入口可领取预备程序。独立调用 RuntimeShader 仍可在任意线程执行。
internal expect fun sharedShader(source: String): RuntimeShader

internal typealias BoardPreparation = suspend (isIdle: () -> Boolean) -> Unit
internal val LocalBoardPreparation = staticCompositionLocalOf<BoardPreparation?> { null }
