package io.github.dzhz.ui.effect

import io.github.dzhz.ui.glass.base.isRuntimeShaderSupported

internal actual val lightEffectsSupported: Boolean get() = isRuntimeShaderSupported()
