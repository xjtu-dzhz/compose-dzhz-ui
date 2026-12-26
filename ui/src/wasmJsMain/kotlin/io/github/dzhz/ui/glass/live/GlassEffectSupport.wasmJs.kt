// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

/** 浏览器有硬件加速的 WebGL 2。用软件模拟的不算：画得出来，但每帧要几百毫秒。 */
actual val glassEffectsSupported: Boolean by lazy { hasHardwareWebGl() }

private fun hasHardwareWebGl(): Boolean = js(
    """{
        try {
            const gl = document.createElement('canvas').getContext('webgl2', { failIfMajorPerformanceCaveat: true });
            if (!gl) return false;
            const release = gl.getExtension('WEBGL_lose_context');
            if (release) release.loseContext();
            return true;
        } catch (e) {
            return false;
        }
    }""",
)
