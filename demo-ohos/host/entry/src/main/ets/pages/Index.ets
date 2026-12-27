import { common } from '@kit.AbilityKit'
import { Theme } from '@kit.ArkUI'
import { deviceInfo } from '@kit.BasicServicesKit'
import { vibrator } from '@kit.SensorServiceKit'
import { ArkUIViewController, Compose } from '@cpf-kmp-cmp/compose'
import native from 'libentry.so'
import { WindowMotion } from './WindowMotion'
import { WindowEnvironment } from './WindowEnvironment'
import { InteractionSettings } from './InteractionSettings'
import { TouchFeedback } from './TouchFeedback'

// 部分模拟器提供振动服务，但没有振动器。API 19 之前仍由系统处理。
function hasVibrator(): boolean {
  if (!canIUse('SystemCapability.Sensors.MiscDevice')) {
    return false
  }
  if (deviceInfo.sdkApiVersion < 19) {
    return true
  }
  try {
    return vibrator.getVibratorInfoSync().length > 0
  } catch (e) {
    console.warn(`getVibratorInfoSync: ${e}`)
    return false
  }
}

@Entry
@Component
struct Index {
  private controller?: ArkUIViewController
  private motion: WindowMotion = new WindowMotion()
  private environment: WindowEnvironment = new WindowEnvironment()
  private settings: InteractionSettings = new InteractionSettings()
  private touch: TouchFeedback = new TouchFeedback()
  private windowId: number = -1

  onWillApplyTheme(theme: Theme): void {
    this.environment.setBrand(theme.colors.brand)
  }

  aboutToAppear(): void {
    // 读不到 ID 时，常亮请求会因查不到窗口而跳过，Compose 仍可启动。
    let windowId = -1
    try {
      const context = this.getUIContext().getHostContext() as common.UIAbilityContext
      const win = context.windowStage.getMainWindowSync()
      windowId = win.getWindowProperties().id
      this.motion.start(win, (cornerPx: number, reduced: boolean, rate: number, side: number, touch: boolean) => {
        native.updateWindowMotion(windowId, cornerPx, reduced, rate, side, touch)
      })
      let pointer = false
      let weight = 1
      let brand = 0
      let left = 0
      let top = 0
      let right = 0
      let bottom = 0
      const send = (): void => native.updateWindowEnvironment(windowId, brand, left, top, right, bottom, pointer, weight)
      this.environment.start(win, (seed: number, x: number, y: number, endX: number, endY: number) => {
        brand = seed
        left = x
        top = y
        right = endX
        bottom = endY
        send()
      })
      this.settings.start(context, (hasPointer: boolean, scale: number) => {
        if (pointer === hasPointer && weight === scale) return
        pointer = hasPointer
        weight = scale
        send()
      }, () => native.setMemoryPressure(true))
    } catch (e) {
      console.warn(`getWindowProperties: ${e}`)
    }
    this.windowId = windowId
    this.controller = native.create(windowId, hasVibrator(), (kind: number): void => {
      this.touch.play(kind)
    })
  }

  aboutToDisappear(): void {
    this.touch.setVisible(false)
    this.settings.stop()
    this.environment.stop()
    this.motion.stop()
    native.disposeWindow(this.windowId, false)
  }

  build() {
    Stack() {
      if (this.controller) {
        Compose({ controller: this.controller, libraryName: 'entry' })
      }
    }.width('100%').height('100%')
  }

  onPageShow(): void {
    this.touch.setVisible(true)
    native.setMemoryPressure(false)
    this.controller?.onPageShow()
  }

  onPageHide(): void {
    this.touch.setVisible(false)
    this.controller?.onPageHide()
  }

  // Compose 没处理时返回 false，由系统退回桌面
  onBackPress(): boolean {
    return this.controller?.onBackPress() ?? false
  }
}
