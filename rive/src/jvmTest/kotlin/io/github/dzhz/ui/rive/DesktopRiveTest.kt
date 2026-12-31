package io.github.dzhz.ui.rive

import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.unit.IntSize
import dev.muazkadan.rivecmp.native.ViewModelException
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assume.assumeTrue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 指定 dzhz 的 pidai_cat.riv 即可运行，素材不随 UI 库分发。 */
class DesktopRiveTest {
    private fun cat(): File {
        val path = System.getenv("DZHZ_RIVE_TEST_ASSET")
        assumeTrue("Set DZHZ_RIVE_TEST_ASSET to pidai_cat.riv", !path.isNullOrBlank())
        return File(checkNotNull(path))
    }

    private fun binding(name: String = "Pidai") = RiveBinding(
        viewModelName = name,
        required = mapOf("beat" to RiveProperty.NUMBER, "poke" to RiveProperty.TRIGGER),
        optional = mapOf("side" to RiveProperty.NUMBER),
    )

    @Test
    fun rendersTransparentFramesSleepsAndRespondsToTriggers() = runBlocking<Unit> {
        val path = cat()
        val asset = DesktopRiveAsset { path.readBytes() }
        val player = asset.open(binding())
        try {
            assertEquals(RiveProperty.NUMBER, player.schema["side"])
            player.number("beat", 0f)
            repeat(60) { player.advance(1 / 60f) }
            val pixels = checkNotNull(player.draw(IntSize(144, 144)).asSkiaBitmap().readPixels())
            val alpha = 3 until pixels.size step 4
            assertTrue(alpha.count { (pixels[it].toInt() and 0xff) > 200 } > 2_000)
            assertTrue(alpha.count { pixels[it] == 0.toByte() } > 2_000)
            assertFalse(player.advance(1 / 60f))
            player.fire("poke")
            assertTrue(player.advance(1 / 60f))
            val resized = player.draw(IntSize(96, 128))
            assertEquals(96, resized.width)
            assertEquals(128, resized.height)
        } finally {
            player.close()
        }
    }

    @Test
    fun concurrentOpensShareBytesWithinEachAssetAndLoadDifferentAssetsInParallel() = runBlocking<Unit> {
        val path = cat()
        val reads = AtomicInteger()
        val bothLoading = CompletableDeferred<Unit>()
        val assets = List(2) {
            DesktopRiveAsset {
                if (reads.incrementAndGet() == 2) bothLoading.complete(Unit)
                bothLoading.await()
                path.readBytes()
            }
        }
        withTimeout(10_000) {
            for (asset in assets) repeat(2) {
                launch {
                    val player = asset.open(binding())
                    try {
                        assertEquals(RiveProperty.NUMBER, player.schema["beat"])
                    } finally {
                        player.close()
                    }
                }
            }
        }
        assertEquals(2, reads.get())
    }

    @Test
    fun failedOpenAndClosingOnePlayerLeaveOtherPlayersUsable() = runBlocking<Unit> {
        val path = cat()
        var reads = 0
        val asset = DesktopRiveAsset { reads++; path.readBytes() }
        assertFailsWith<ViewModelException> { asset.open(binding("MissingViewModel")) }
        val first = asset.open(binding())
        try {
            val second = asset.open(binding())
            try {
                first.close()
                second.number("beat", 1f)
                second.advance(1 / 60f)
                assertEquals(64, second.draw(IntSize(64, 64)).width)
            } finally {
                second.close()
            }
        } finally {
            first.close()
        }
        assertEquals(1, reads)
    }

    @Test
    fun reportsActualPropertyTypesAndOmitsMissingNames() = runBlocking<Unit> {
        val path = cat()
        val wrongTypes = RiveBinding(
            viewModelName = "Pidai",
            required = mapOf("beat" to RiveProperty.TRIGGER, "poke" to RiveProperty.NUMBER),
            optional = mapOf("unknown" to RiveProperty.NUMBER),
        )
        val player = DesktopRiveAsset { path.readBytes() }.open(wrongTypes)
        try {
            assertEquals(mapOf("beat" to RiveProperty.NUMBER, "poke" to RiveProperty.TRIGGER), player.schema)
        } finally {
            player.close()
        }
    }
}
