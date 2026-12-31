@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package io.github.dzhz.ui.rive

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.await
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import org.khronos.webgl.Int8Array
import org.khronos.webgl.toByteArray
import kotlin.js.Promise

/** 首次播放时才加载官方运行时和 [url]。用离屏画布保留 Compose 图层变换和遮挡关系。 */
public fun webRiveSource(url: String): RiveSource = pixelRiveSource { binding ->
    val opening = openRive(url, binding.viewModelName)
    try {
        WebPlayer(opening, opening.ready.await<JsPlayer>(), binding)
    } catch (error: Throwable) {
        // 下载途中离开、初始化失败、Promise 完成和协程恢复之间取消都走同一条释放路径。
        opening.close()
        throw error
    }
}

private class WebPlayer(
    private val opening: JsOpening,
    private val player: JsPlayer,
    binding: RiveBinding,
) : PixelPlayer {
    override val schema: Map<String, RiveProperty> = buildMap {
        for (name in binding.required.keys + binding.optional.keys) {
            when (player.type(name)) {
                "number" -> put(name, RiveProperty.NUMBER)
                "trigger" -> put(name, RiveProperty.TRIGGER)
            }
        }
    }

    private val bitmap = Bitmap()
    private var closed = false

    override fun number(name: String, value: Float) = player.number(name, value)
    override fun fire(name: String) = player.fire(name)
    override fun advance(seconds: Float): Boolean = player.advance(seconds)

    override fun draw(size: IntSize): ImageBitmap {
        val pixels = player.draw(size.width, size.height).toByteArray()
        // getImageData 返回的颜色未经透明度预乘。
        val info = ImageInfo(size.width, size.height, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL)
        check(bitmap.installPixels(info, pixels, size.width * 4))
        bitmap.notifyPixelsChanged()
        return bitmap.asComposeImageBitmap()
    }

    override fun close() {
        if (closed) return
        closed = true
        try {
            opening.close()
        } finally {
            bitmap.close()
        }
    }
}

private external interface JsOpening : JsAny {
    val ready: Promise<JsPlayer>
    fun close()
}

private external interface JsPlayer : JsAny {
    fun type(name: String): String
    fun number(name: String, value: Float)
    fun fire(name: String)
    fun advance(seconds: Float): Boolean
    fun draw(width: Int, height: Int): Int8Array
}

/**
 * 同一个页面共用运行时，同一个 URL 只在播放期间共享文件和在途请求。
 * 画板、状态机、属性实例和画布都归单个播放器所有。最后一个使用者离开即取消下载或释放文件。
 */
@JsFun(
    """(url, name) => {
  const key = new URL(url, document.baseURI).href;
  const shared = (globalThis.__dzhzRiveCanvas261 ??= { files: new Map() });
  const runtime = (shared.runtime ??= import('@rive-app/canvas-advanced')
    .then(module => module.default({
      locateFile: () => new URL('@rive-app/canvas-advanced/rive.wasm', import.meta.url).href
    })).catch(error => { delete shared.runtime; throw error; }));
  let entry = shared.files.get(key);
  if (!entry) {
    const controller = new AbortController();
    const bytes = fetch(key, { signal: controller.signal }).then(response => {
      if (!response.ok) throw new Error(key + ' HTTP ' + response.status);
      return response.arrayBuffer();
    });
    const file = Promise.all([runtime, bytes]).then(([rive, data]) => rive.load(new Uint8Array(data)));
    entry = { controller, file, users: 0 };
    shared.files.set(key, entry);
  }
  entry.users++;
  let closed = false, model, artboard, machine, renderer;
  const close = () => {
    if (closed) return;
    closed = true;
    // Release every handle even if another one failed during partial initialization.
    const dispose = fn => { try { fn(); } catch (e) { console.warn('Rive disposal failed', e); } };
    dispose(() => renderer?.delete?.());
    dispose(() => machine?.delete());
    dispose(() => artboard?.delete());
    dispose(() => model?.unref?.());
    if (--entry.users === 0) {
      shared.files.delete(key);
      entry.controller.abort();
      entry.file.then(file => dispose(() => file?.unref?.()), () => {});
    }
  };
  const ready = Promise.all([runtime, entry.file]).then(([rive, file]) => {
    if (closed) throw new Error('Rive player closed');
    // Rive 2.61.0 caches this borrowed ViewModel on File. Only the instance below
    // gains a reference for this player. Deleting the source would invalidate other players.
    const source = file.viewModelByName(name);
    model = source && (source.defaultInstance() ?? source.instance());
    if (!model) throw new Error('Missing Rive ViewModel: ' + name);
    artboard = file.defaultArtboard();
    const state = artboard?.stateMachineByIndex(0);
    if (!state) throw new Error('Missing Rive state machine');
    machine = new rive.StateMachineInstance(state, artboard);
    artboard.bindViewModelInstance(model);
    machine.bindViewModelInstance(model);
    const canvas = document.createElement('canvas');
    const context = canvas.getContext('2d', { willReadFrequently: true });
    if (!context) throw new Error('Canvas 2D unavailable');
    renderer = rive.makeRenderer(canvas);
    const types = new Map(model.getProperties().map(p => [p.name, p.type]));
    return {
      type: key => types.get(key) ?? '',
      number: (key, value) => { model.number(key).value = value; },
      fire: key => { model.trigger(key).trigger(); },
      advance: seconds => machine.advanceAndApply(seconds),
      draw: (width, height) => {
        if (canvas.width !== width || canvas.height !== height) { canvas.width = width; canvas.height = height; }
        renderer.clear();
        renderer.save();
        renderer.align(rive.Fit.contain, rive.Alignment.center, { minX: 0, minY: 0, maxX: width, maxY: height }, artboard.bounds);
        artboard.draw(renderer);
        renderer.restore();
        renderer.flush?.();
        rive.resolveAnimationFrame();
        return new Int8Array(context.getImageData(0, 0, width, height).data.buffer);
      }
    };
  });
  return { ready, close };
}""",
)
private external fun openRive(url: String, name: String): JsOpening
