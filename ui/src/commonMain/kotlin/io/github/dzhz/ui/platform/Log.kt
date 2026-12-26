package io.github.dzhz.ui.platform

/** 着色器编译失败这类只在排查时有用的话。 */
internal object Log {
    fun w(tag: String, message: String, error: Throwable? = null) = println("$tag: $message" + (error?.let { " ($it)" } ?: ""))
}
