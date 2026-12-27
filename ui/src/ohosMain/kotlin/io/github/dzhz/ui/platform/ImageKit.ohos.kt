@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package io.github.dzhz.ui.platform

import cnames.structs.OH_DecodingOptions
import cnames.structs.OH_ImageSourceNative
import cnames.structs.OH_PixelmapNative
import cnames.structs.OH_Pixelmap_ImageInfo
import cnames.structs.OH_Pixelmap_InitializationOptions
import kotlinx.cinterop.*
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.Pixmap
import org.jetbrains.skia.impl.use
import platform.ArkUI.WindowManager.OH_WindowManager_GetWindowProperties
import platform.ArkUI.WindowManager.OH_WindowManager_Snapshot
import platform.ArkUI.WindowManager.WindowManager_WindowProperties
import platform.ImageKit.Image_NativeModule.*
import platform.posix.RTLD_LAZY
import platform.posix.dlopen
import platform.posix.dlsym

// API 18 的 Destroy 同时回收句柄。按符号探测，让最低支持的 API 17 仍能加载这个库。
// N-API 加载的动态库不一定在全局符号表中，显式从 libpixelmap 查找，句柄与函数指针同寿命。
private typealias DestroyPixelMap = CFunction<(CPointer<CPointerVar<OH_PixelmapNative>>) -> Int>
private val destroyPixelMap by lazy {
    val library = dlopen("libpixelmap.so", RTLD_LAZY) ?: return@lazy null
    dlsym(library, "OH_PixelmapNative_Destroy")?.reinterpret<DestroyPixelMap>()
}

/** 只在系统持有像素锁时借用地址。返回的 Bitmap 有自己的内存，不依赖 PixelMap 的寿命。 */
private fun CPointer<OH_PixelmapNative>.copyPixels(width: Int, height: Int, shrink: Int = 1): Bitmap? = memScoped {
    val info = alloc<CPointerVar<OH_Pixelmap_ImageInfo>>()
    if (OH_PixelmapImageInfo_Create(info.ptr) != IMAGE_SUCCESS) return null
    defer { OH_PixelmapImageInfo_Release(info.value) }
    if (OH_PixelmapNative_GetImageInfo(this@copyPixels, info.value) != IMAGE_SUCCESS) return null
    val w = alloc<UIntVar>()
    val h = alloc<UIntVar>()
    val stride = alloc<UIntVar>()
    val format = alloc<IntVar>()
    if (OH_PixelmapImageInfo_GetWidth(info.value, w.ptr) != IMAGE_SUCCESS || w.value.toInt() != width ||
        OH_PixelmapImageInfo_GetHeight(info.value, h.ptr) != IMAGE_SUCCESS || h.value.toInt() != height ||
        OH_PixelmapImageInfo_GetRowStride(info.value, stride.ptr) != IMAGE_SUCCESS || stride.value.toInt() < width * 4 ||
        OH_PixelmapImageInfo_GetPixelFormat(info.value, format.ptr) != IMAGE_SUCCESS
    ) return null
    val type = when (format.value) {
        PIXEL_FORMAT_RGBA_8888.toInt() -> ColorType.RGBA_8888
        PIXEL_FORMAT_BGRA_8888.toInt() -> ColorType.BGRA_8888
        else -> return null
    }
    val address = alloc<COpaquePointerVar>()
    if (OH_PixelmapNative_AccessPixels(this@copyPixels, address.ptr) != IMAGE_SUCCESS) return null
    defer { OH_PixelmapNative_UnaccessPixels(this@copyPixels) }
    val source = ImageInfo(width, height, type, ColorAlphaType.OPAQUE)
    val target = ImageInfo(maxOf(1, width / shrink), maxOf(1, height / shrink), type, ColorAlphaType.OPAQUE)
    Pixmap().use { pixels ->
        pixels.reset(source, address.value?.rawValue ?: return null, stride.value.toInt())
        val bitmap = Bitmap()
        var copied = false
        try {
            if (!bitmap.allocPixels(target)) return null
            val success = bitmap.peekPixels()?.use { dest ->
                if (shrink == 1) pixels.readPixels(dest)
                else pixels.scalePixels(dest, FilterMipmap(FilterMode.LINEAR, MipmapMode.NONE))
            }
            if (success != true) return null
            bitmap.notifyPixelsChanged()
            copied = true
            bitmap
        } finally {
            if (!copied) bitmap.close()
        }
    }
}

/** 请求 Image Kit 在 JPEG 解码阶段就缩到目标尺寸。系统拒绝参数或返回其他尺寸时走 Skia。 */
internal fun decodeOhosJpeg(bytes: ByteArray, width: Int, height: Int): Bitmap? = bytes.usePinned { data ->
    memScoped {
        val destroy = destroyPixelMap ?: return null
        val source = alloc<CPointerVar<OH_ImageSourceNative>>()
        if (OH_ImageSourceNative_CreateFromData(data.addressOf(0).reinterpret(), bytes.size.toULong(), source.ptr) != IMAGE_SUCCESS) return null
        defer { OH_ImageSourceNative_Release(source.value) }
        val options = alloc<CPointerVar<OH_DecodingOptions>>()
        if (OH_DecodingOptions_Create(options.ptr) != IMAGE_SUCCESS) return null
        defer { OH_DecodingOptions_Release(options.value) }
        val size = alloc<Image_Size>()
        size.width = width.toUInt()
        size.height = height.toUInt()
        if (OH_DecodingOptions_SetDesiredSize(options.value, size.ptr) != IMAGE_SUCCESS ||
            OH_DecodingOptions_SetPixelFormat(options.value, PIXEL_FORMAT_RGBA_8888.toInt()) != IMAGE_SUCCESS
        ) return null
        val map = alloc<CPointerVar<OH_PixelmapNative>>()
        if (OH_ImageSourceNative_CreatePixelmap(source.value, options.value, map.ptr) != IMAGE_SUCCESS) return null
        defer { destroy(map.ptr) }
        map.value?.copyPixels(width, height)
    }
}

internal class WindowThumbnail(val bitmap: Bitmap, val x: Int, val y: Int)

/** UI 线程上取得一帧并缩小。调用方在模糊完成或任务取消时释放缩略图。 */
internal fun snapshotOhosWindow(windowId: Int, width: Int, height: Int): WindowThumbnail? = memScoped {
    val destroy = destroyPixelMap ?: return null
    val props = alloc<WindowManager_WindowProperties>()
    if (OH_WindowManager_GetWindowProperties(windowId, props.ptr) != 0 || props.isPrivacyMode ||
        props.windowRect.width.toInt() != width || props.windowRect.height.toInt() != height
    ) return null
    val options = alloc<CPointerVar<OH_Pixelmap_InitializationOptions>>()
    if (OH_PixelmapInitializationOptions_Create(options.ptr) != IMAGE_SUCCESS) return null
    defer { OH_PixelmapInitializationOptions_Release(options.value) }
    // Snapshot 接收已有的 PixelMap 句柄，系统负责替换其内容。
    if (OH_PixelmapInitializationOptions_SetWidth(options.value, 1u) != IMAGE_SUCCESS ||
        OH_PixelmapInitializationOptions_SetHeight(options.value, 1u) != IMAGE_SUCCESS
    ) return null
    val map = alloc<CPointerVar<OH_PixelmapNative>>()
    if (OH_PixelmapNative_CreateEmptyPixelmap(options.value, map.ptr) != IMAGE_SUCCESS) return null
    defer { destroy(map.ptr) }
    if (OH_WindowManager_Snapshot(windowId, map.value) != 0) return null
    map.value?.copyPixels(width, height, shrink = 10)?.let {
        WindowThumbnail(it, props.windowRect.posX, props.windowRect.posY)
    }
}
