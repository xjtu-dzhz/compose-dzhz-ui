package io.github.dzhz.ui.theme

import androidx.compose.ui.text.font.FontFamily

/**
 * 界面字体；null = 用框架默认的，不指定。
 *
 * 只有桌面需要指定：框架在 Windows 上的默认字体是 Segoe UI，没有汉字，回退时又不带语言，
 * 选中的是笔画偏细、按繁体习惯写字形的微软正黑体。这里只用系统自带的字体，不随包附带。
 *
 * 主题的文字样式已经带上它；不从 `DzhzTheme.type` 出发、自己写 `TextStyle(...)` 的地方要传 `fontFamily`。
 */
expect val AppFontFamily: FontFamily?
