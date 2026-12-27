// 窗口圆角的判定和监听沿用 JimmyWang0417/dzhz 的 WindowCorners.ets（GPL-3.0）。
import { accessibility } from '@kit.AccessibilityKit'
import { display, window } from '@kit.ArkUI'
import { deviceInfo } from '@kit.BasicServicesKit'

// 屏幕圆角只适用于铺满这块屏幕的窗口。分屏、悬浮窗和不支持的屏幕不能套用。
function screenCornerPx(win: window.Window): number {
  try {
    const props = win.getWindowProperties()
    if (props.displayId === undefined) return 0
    const panel = display.getDisplayByIdSync(props.displayId)
    const rect = props.windowRect
    if (rect.left !== 0 || rect.top !== 0 || rect.width !== panel.width || rect.height !== panel.height) {
      return 0
    }
    let radius = 0
    for (const corner of panel.getRoundedCorner()) {
      if (Number.isFinite(corner.radius) && corner.radius <= Math.min(rect.width, rect.height) / 2) {
        radius = Math.max(radius, corner.radius)
      }
    }
    return radius
  } catch (_) {
    return 0
  }
}

export class WindowMotion {
  private release?: () => void

  start(win: window.Window, publish: (cornerPx: number, reduced: boolean) => void): void {
    this.stop()
    if (deviceInfo.sdkApiVersion < 23) return
    let active = true
    let corner = -1
    let reduced = false
    const updateCorner = (): void => {
      if (!active) return
      const next = screenCornerPx(win)
      if (next === corner) return
      corner = next
      publish(corner, reduced)
    }
    const updateReduced = (next: boolean): void => {
      if (!active || next === reduced) return
      reduced = next
      if (corner >= 0) publish(corner, reduced)
    }
    this.release = (): void => {
      active = false
      try { display.off('change', updateCorner) } catch (_) {}
      try { win.off('windowRectChange', updateCorner) } catch (_) {}
      try { win.off('displayIdChange', updateCorner) } catch (_) {}
      try { accessibility.offAnimationReduceStateChange(updateReduced) } catch (_) {}
      publish(0, false)
    }
    try { display.on('change', updateCorner) } catch (_) {}
    try { win.on('windowRectChange', updateCorner) } catch (_) {}
    try { win.on('displayIdChange', updateCorner) } catch (_) {}
    try { accessibility.onAnimationReduceStateChange(updateReduced) } catch (_) {}
    try { reduced = accessibility.isAnimationReduceEnabledSync() } catch (_) {}
    updateCorner()
  }

  stop(): void {
    this.release?.()
    this.release = undefined
  }
}
