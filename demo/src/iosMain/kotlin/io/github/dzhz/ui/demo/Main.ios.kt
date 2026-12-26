package io.github.dzhz.ui.demo

import androidx.compose.ui.window.ComposeUIViewController
import io.github.dzhz.ui.demo.app.ShowApp
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.languageCode

/** 展示应用的 iOS 入口，工程在 `demo-ios`。 */
fun MainViewController() = ComposeUIViewController { ShowApp(english = NSLocale.currentLocale.languageCode != "zh") }
