package io.github.dzhz.ui.surface

import io.github.dzhz.ui.glass.base.RuntimeShader
import io.github.dzhz.ui.glass.base.SkikoRuntimeShader
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

internal actual fun cardShaders(): CardShaders = SkikoCardShaders()

internal class SkikoCardShaders : CardShaders {
    internal var effect: RuntimeEffect? = null
        private set

    override fun create(): RuntimeShader {
        val compiled = effect ?: RuntimeEffect.makeForShader(CARD_LIGHT).also { effect = it }
        return SkikoRuntimeShader(RuntimeShaderBuilder(compiled))
    }

    override fun onForgotten() {
        effect?.close()
        effect = null
    }
}
