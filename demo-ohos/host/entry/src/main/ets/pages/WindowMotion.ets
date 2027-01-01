// 窗口圆角的判定和监听沿用 JimmyWang0417/dzhz 的 WindowCorners.ets（许可见 THIRD_PARTY_NOTICES.md）。
import { accessibility } from '@kit.AccessibilityKit'
import { display, window } from '@kit.ArkUI'
import { deviceInfo } from '@kit.BasicServicesKit'

// 屏幕圆角只适用于铺满这块屏幕的窗口。分屏、悬浮窗和不支持的屏幕不能套用。
function screenCornerPx(rect: window.Rect, panel: display.Display): number {
  if (deviceInfo.sdkApiVersion < 23 || rect.left !== 0 || rect.top !== 0 ||
    rect.width !== panel.width || rect.height !== panel.height) return 0
  try {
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

  start(win: window.Window, publish: (cornerPx: number, reduced: boolean, rate: number,
    side: number, touch: boolean) => void): void {
    this.stop()
    let active = true
    let corner = -1
    let reduced = false
    let touch = false
    let rate = 0
    let side = 0
    const updateDisplay = (): void => {
      if (!active) return
      let nextCorner = 0
      let nextRate = 0
      let nextSide = 0
      try {
        const props = win.getWindowProperties()
        const panel = props.displayId === undefined ? display.getDefaultDisplaySync() :
          display.getDisplayByIdSync(props.displayId)
        nextRate = panel.refreshRate
        if (panel.densityPixels > 0) nextSide = Math.min(panel.width, panel.height) / panel.densityPixels
        if (props.displayId !== undefined) nextCorner = screenCornerPx(props.windowRect, panel)
      } catch (_) {}
      if (nextCorner === corner && nextRate === rate && nextSide === side) return
      corner = nextCorner
      rate = nextRate
      side = nextSide
      publish(corner, reduced, rate, side, touch)
    }
    const updateReduced = (next: boolean): void => {
      if (!active || next === reduced) return
      reduced = next
      if (corner >= 0) publish(corner, reduced, rate, side, touch)
    }
    const updateTouch = (next: boolean): void => {
      if (!active || next === touch) return
      touch = next
      if (corner >= 0) publish(corner, reduced, rate, side, touch)
    }
    this.release = (): void => {
      active = false
      try { display.off('change', updateDisplay) } catch (_) {}
      try { win.off('windowRectChange', updateDisplay) } catch (_) {}
      try { win.off('displayIdChange', updateDisplay) } catch (_) {}
      try { accessibility.off('touchGuideStateChange', updateTouch) } catch (_) {}
      if (deviceInfo.sdkApiVersion >= 23) {
        try { accessibility.offAnimationReduceStateChange(updateReduced) } catch (_) {}
      }
      publish(0, false, 0, 0, false)
    }
    try { display.on('change', updateDisplay) } catch (_) {}
    try { win.on('windowRectChange', updateDisplay) } catch (_) {}
    try { win.on('displayIdChange', updateDisplay) } catch (_) {}
    try { accessibility.on('touchGuideStateChange', updateTouch) } catch (_) {}
    try { touch = accessibility.isOpenTouchGuideSync() } catch (_) {}
    if (deviceInfo.sdkApiVersion >= 23) {
      try { accessibility.onAnimationReduceStateChange(updateReduced) } catch (_) {}
      try { reduced = accessibility.isAnimationReduceEnabledSync() } catch (_) {}
    }
    updateDisplay()
  }

  stop(): void {
    this.release?.()
    this.release = undefined
  }
}
