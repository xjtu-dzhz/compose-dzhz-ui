package io.github.dzhz.ui.surface

import io.github.dzhz.ui.glass.base.RuntimeShader

// Android 的 RuntimeShader 把程序和可变参数放在一起，每张卡各建一份。
internal actual fun cardShaders(): CardShaders = object : CardShaders {
    override fun create(): RuntimeShader = RuntimeShader(CARD_LIGHT)
    override fun onForgotten() = Unit
}
