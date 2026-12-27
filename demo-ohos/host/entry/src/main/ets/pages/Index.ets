import { common } from '@kit.AbilityKit'
import { deviceInfo } from '@kit.BasicServicesKit'
import { vibrator } from '@kit.SensorServiceKit'
import { ArkUIViewController, Compose } from '@cpf-kmp-cmp/compose'
import native from 'libentry.so'
import { WindowMotion } from './WindowMotion'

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

  aboutToAppear(): void {
    // 读不到 ID 时，常亮请求会因查不到窗口而跳过，Compose 仍可启动。
    let windowId = -1
    try {
      const context = this.getUIContext().getHostContext() as common.UIAbilityContext
      const win = context.windowStage.getMainWindowSync()
      windowId = win.getWindowProperties().id
      this.motion.start(win, (cornerPx: number, reduced: boolean) => {
        native.updateWindowMotion(windowId, cornerPx, reduced)
      })
    } catch (e) {
      console.warn(`getWindowProperties: ${e}`)
    }
    this.controller = native.create(windowId, hasVibrator())
  }

  aboutToDisappear(): void {
    this.motion.stop()
  }

  build() {
    Stack() {
      if (this.controller) {
        Compose({ controller: this.controller, libraryName: 'entry' })
      }
    }.width('100%').height('100%')
  }

  onPageShow(): void {
    this.controller?.onPageShow()
  }

  onPageHide(): void {
    this.controller?.onPageHide()
  }

  // Compose 没处理时返回 false，由系统退回桌面
  onBackPress(): boolean {
    return this.controller?.onBackPress() ?? false
  }
}
