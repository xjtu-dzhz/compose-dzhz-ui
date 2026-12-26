package io.github.dzhz.ui.demo

import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import io.github.dzhz.ui.demo.app.ShowApp
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import io.github.dzhz.ui.surface.BrightLight
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val hdr = hdrLight()
        setContent { CompositionLocalProvider(LocalHdrLight provides hdr) { ShowApp(english = Locale.getDefault().language != "zh") } }
    }

    /** 屏幕支持 HDR 时给一束比白更亮的光。平时只要 1 倍亮度，拿起卡片时才向系统多要。 */
    private fun hdrLight(): BrightLight? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM || display?.isHdr != true) return null
        window.colorMode = ActivityInfo.COLOR_MODE_HDR
        window.desiredHdrHeadroom = 1f
        return BrightLight(HDR_TIMES) { on -> window.desiredHdrHeadroom = if (on) HDR_TIMES else 1f }
    }
}

private const val HDR_TIMES = 1.6f
