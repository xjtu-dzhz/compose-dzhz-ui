import { ColorMetrics, display, window } from '@kit.ArkUI'
import { deviceInfo } from '@kit.BasicServicesKit'

function brandArgb(resource?: ResourceColor): number {
  try {
    const color = ColorMetrics.resourceColor(resource ?? $r('sys.color.brand'))
    if (color.alpha > 0) {
      return color.alpha * 0x1000000 + color.red * 0x10000 + color.green * 0x100 + color.blue
    }
  } catch (_) {}
  return 0
}

function creaseRects(panel: display.Display): display.Rect[] {
  if (deviceInfo.sdkApiVersion >= 20) {
    try {
      const live = panel.getLiveCreaseRegion()
      // 空数组也有意义，例如外屏正在显示时不能套用内屏的静态折痕。
      return live.displayId === panel.id ? live.creaseRects : []
    } catch (_) {}
  }
  // 旧接口给的是固定方向的物理坐标。仅在长边能与当前显示器对齐时转换。
  let region: display.FoldCreaseRegion
  try {
    if (display.getFoldDisplayMode() !== display.FoldDisplayMode.FOLD_DISPLAY_MODE_FULL) return []
    region = display.getCurrentFoldCreaseRegion()
  } catch (_) {
    return []
  }
  if (!region || region.displayId !== panel.id) return []
  const result: display.Rect[] = []
  for (const rect of region.creaseRects) {
    if ((rect.top === 0 && rect.height === panel.height) || (rect.left === 0 && rect.width === panel.width)) {
      result.push(rect)
    } else if ((rect.top === 0 && rect.height === panel.width) || (rect.left === 0 && rect.width === panel.height)) {
      result.push({ left: rect.top, top: rect.left, width: rect.height, height: rect.width })
    }
  }
  return result
}

/** 坐标始终是 px。在屏幕内裁剪再减窗口原点，三折屏取与窗口中心最近的可见折痕。 */
function windowCrease(win: window.Window): display.Rect | undefined {
  try {
    const props = win.getWindowProperties()
    const panel = props.displayId === undefined ? display.getDefaultDisplaySync() :
      display.getDisplayByIdSync(props.displayId)
    const frame = props.windowRect
    let nearest: display.Rect | undefined
    let distance = Infinity
    for (const rect of creaseRects(panel)) {
      const left = Math.max(frame.left, rect.left, 0) - frame.left
      const top = Math.max(frame.top, rect.top, 0) - frame.top
      const right = Math.min(frame.left + frame.width, rect.left + rect.width, panel.width) - frame.left
      const bottom = Math.min(frame.top + frame.height, rect.top + rect.height, panel.height) - frame.top
      if (left >= right || top >= bottom) continue
      const dx = left + right - frame.width
      const dy = top + bottom - frame.height
      const squared = dx * dx + dy * dy
      if (squared < distance) {
        nearest = { left, top, width: right - left, height: bottom - top }
        distance = squared
      }
    }
    return nearest
  } catch (_) {
    return undefined
  }
}

export class WindowEnvironment {
  private brand?: ResourceColor
  private refreshBrand?: () => void
  private release?: () => void

  // onWillApplyTheme 可能早于 aboutToAppear。
  setBrand(value: ResourceColor): void {
    this.brand = value
    this.refreshBrand?.()
  }

  start(win: window.Window, publish: (seedArgb: number, left: number, top: number,
    right: number, bottom: number) => void): void {
    this.stop()
    let active = true
    let seed = brandArgb(this.brand)
    let crease: display.Rect | undefined
    const send = (): void => {
      if (crease) {
        publish(seed, crease.left, crease.top, crease.left + crease.width, crease.top + crease.height)
      } else {
        publish(seed, 0, 0, 0, 0)
      }
    }
    this.refreshBrand = (): void => {
      const next = brandArgb(this.brand)
      if (seed === next) return
      seed = next
      send()
    }
    const update = (): void => {
      if (!active) return
      const next = windowCrease(win)
      if (next?.left === crease?.left && next?.top === crease?.top &&
        next?.width === crease?.width && next?.height === crease?.height) return
      crease = next
      send()
    }
    let foldable = false
    try { foldable = display.isFoldable() } catch (_) {}
    this.release = (): void => {
      active = false
      if (foldable) {
        try { display.off('change', update) } catch (_) {}
        try { display.off('foldStatusChange', update) } catch (_) {}
        try { display.off('foldDisplayModeChange', update) } catch (_) {}
        try { win.off('windowRectChange', update) } catch (_) {}
        try { win.off('displayIdChange', update) } catch (_) {}
      }
      publish(0, 0, 0, 0, 0)
    }
    if (foldable) {
      try { display.on('change', update) } catch (_) {}
      try { display.on('foldStatusChange', update) } catch (_) {}
      try { display.on('foldDisplayModeChange', update) } catch (_) {}
      try { win.on('windowRectChange', update) } catch (_) {}
      try { win.on('displayIdChange', update) } catch (_) {}
      crease = windowCrease(win)
    }
    send()
  }

  stop(): void {
    this.refreshBrand = undefined
    this.release?.()
    this.release = undefined
  }
}
