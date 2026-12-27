import { common } from '@kit.AbilityKit'
import { ArkUIViewController, Compose } from '@cpf-kmp-cmp/compose'
import native from 'libentry.so'

@Entry
@Component
struct Index {
  private controller?: ArkUIViewController

  aboutToAppear(): void {
    // 读不到 ID 时，常亮请求会因查不到窗口而跳过，Compose 仍可启动。
    let windowId = -1
    try {
      const context = this.getUIContext().getHostContext() as common.UIAbilityContext
      windowId = context.windowStage.getMainWindowSync().getWindowProperties().id
    } catch (e) {
      console.warn(`getWindowProperties: ${e}`)
    }
    this.controller = native.create(windowId)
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
