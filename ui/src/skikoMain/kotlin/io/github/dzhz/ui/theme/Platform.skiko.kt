package io.github.dzhz.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

@Composable
internal actual fun CutoutFix() = Unit

@Composable
internal actual fun systemSeed(): Color? = LocalSystemSeed.current

internal val LocalSystemSeed = compositionLocalOf<Color?> { null }
