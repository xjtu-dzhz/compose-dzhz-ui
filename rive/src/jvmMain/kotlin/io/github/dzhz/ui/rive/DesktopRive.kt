package io.github.dzhz.ui.rive

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.unit.IntSize
import dev.muazkadan.rivecmp.RiveDesktop
import dev.muazkadan.rivecmp.native.File
import dev.muazkadan.rivecmp.native.Renderer
import dev.muazkadan.rivecmp.native.ViewModelException
import dev.muazkadan.rivecmp.native.ViewModelInstance
import dev.muazkadan.rivecmp.native.model.Alignment
import dev.muazkadan.rivecmp.native.model.Fit
import dev.muazkadan.rivecmp.native.model.PixelFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.impl.BufferUtil

/**
 * 在桌面端用 Rive-CMP 的原生运行时绘制自包含的 .riv 文件。
 * 首次播放时在 IO 线程调用 [load]，同一来源复用素材字节。请勿修改返回的数组。
 */
public fun desktopRiveSource(load: suspend () -> ByteArray): RiveSource {
    val asset = DesktopRiveAsset(load)
    return pixelRiveSource { binding -> asset.open(binding) }
}

internal class DesktopRiveAsset(private val load: suspend () -> ByteArray) {
    private val lock = Mutex()
    private var bytes: ByteArray? = null

    suspend fun open(binding: RiveBinding): PixelPlayer {
        // 每个播放器独占一个 File。Rive-CMP 会把画板、状态机和模型挂在它的依赖树下。
        // 在 withContext 里保存所有权，切回界面线程时即使协程已取消也能回收。
        var opened: File? = null
        try {
            withContext(Dispatchers.IO) {
                lock.withLock {
                    val data = bytes ?: run {
                        // 0.7.0 通过同步 lazy 完成全局初始化。此锁只协调同一素材的首次读取。
                        RiveDesktop.init()
                        load()
                    }
                    require(data.isNotEmpty()) { "Rive file is empty" }
                    opened = File(data, fileAssetLoader = null)
                    bytes = data
                }
            }
            return DesktopPlayer(checkNotNull(opened), binding)
        } catch (error: Throwable) {
            opened?.release()
            throw error
        }
    }
}

private class DesktopPlayer(private val file: File, binding: RiveBinding) : PixelPlayer {
    private val artboard = file.firstArtboard
    private val machine = artboard.stateMachine(
        checkNotNull(artboard.stateMachineNames.firstOrNull()) { "Rive artboard has no state machine" },
    )
    private val model = file.getViewModelByName(binding.viewModelName).createDefaultInstance()
    private var bitmap: Bitmap? = null
    private var image: ImageBitmap? = null
    private var closed = false

    override val schema: Map<String, RiveProperty> = buildMap {
        // 0.7.0 只提供按类型查询的接口。声明不符时也向共用层返回实际类型。
        for ((name, expected) in binding.required + binding.optional) {
            val other = if (expected == RiveProperty.NUMBER) RiveProperty.TRIGGER else RiveProperty.NUMBER
            when {
                model.has(name, expected) -> put(name, expected)
                model.has(name, other) -> put(name, other)
            }
        }
    }

    init {
        artboard.viewModelInstance = model
        machine.viewModelInstance = model
    }

    // 独立于 File 的最后一个原生对象。前面的初始化失败时只需释放 File。
    private val renderer = object : Renderer() {
        override fun draw() = artboard.draw(cppPointer, Fit.CONTAIN, Alignment.CENTER, 1f)
        override fun advance(elapsed: Float) = Unit
    }

    override fun number(name: String, value: Float) {
        check(!closed)
        model.getNumberProperty(name).value = value
    }

    override fun fire(name: String) {
        check(!closed)
        model.getTriggerProperty(name).trigger()
    }

    override fun advance(seconds: Float): Boolean {
        check(!closed)
        return machine.advance(seconds)
    }

    override fun draw(size: IntSize): ImageBitmap {
        check(!closed)
        val target = bitmap?.takeIf { it.width == size.width && it.height == size.height } ?: allocate(size)
        target.erase(0)
        renderer.draw()
        target.notifyPixelsChanged()
        return checkNotNull(image)
    }

    private fun allocate(size: IntSize): Bitmap {
        val next = Bitmap()
        val nextImage = try {
            // Rive 与 Compose 各自携带 Skia，显式指定同一预乘像素格式和行跨度。
            next.allocPixels(ImageInfo(size.width, size.height, ColorType.RGBA_8888, ColorAlphaType.PREMUL))
            val pixels = checkNotNull(next.peekPixels())
            val image = next.asComposeImageBitmap()
            renderer.setBuffer(
                BufferUtil.getByteBufferFromPointer(pixels.addr, Math.multiplyExact(next.rowBytes, next.height)),
                next.width, next.height, next.rowBytes, PixelFormat.RGBA_8888,
            )
            image
        } catch (error: Throwable) {
            next.close()
            throw error
        }
        val previous = bitmap
        bitmap = next
        image = nextImage
        previous?.close()
        return next
    }

    override fun close() {
        if (closed) return
        closed = true
        // 原生渲染器持有位图的裸指针，先断开它再释放像素。
        try {
            renderer.release()
        } finally {
            try {
                bitmap?.close()
                bitmap = null
                image = null
            } finally {
                file.release()
            }
        }
    }
}

private fun ViewModelInstance.has(name: String, property: RiveProperty): Boolean = try {
    when (property) {
        RiveProperty.NUMBER -> getNumberProperty(name)
        RiveProperty.TRIGGER -> getTriggerProperty(name)
    }
    true
} catch (_: ViewModelException) {
    false
}
