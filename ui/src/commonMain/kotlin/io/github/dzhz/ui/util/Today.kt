package io.github.dzhz.ui.util

import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/** 手机时区里的今天。 */
internal fun todayHere(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())
