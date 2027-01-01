import { ConfigurationConstant, UIAbility } from '@kit.AbilityKit'
import { window } from '@kit.ArkUI'
import { deviceInfo } from '@kit.BasicServicesKit'
import native from 'libentry.so'

export default class EntryAbility extends UIAbility {
  private windowId: number = -1

  onWindowStageDestroy(): void {
    if (this.windowId >= 0) {
      native.disposeWindow(this.windowId, true)
      this.windowId = -1
    }
  }

  async onWindowStageCreate(stage: window.WindowStage): Promise<void> {
    try {
      this.context.getApplicationContext().setColorMode(ConfigurationConstant.ColorMode.COLOR_MODE_NOT_SET)
    } catch (e) {
      console.warn(`setColorMode: ${e}`)
    }
    try {
      // 先全屏再载入页面，Compose 第一帧就能拿到状态栏和导航条的边距
      const main = stage.getMainWindowSync()
      this.windowId = main.getWindowProperties().id
      await main.setWindowLayoutFullScreen(true)
    } catch (e) {
      console.warn(`setWindowLayoutFullScreen: ${e}`)
    }
    try {
      native.enableDriverCache(this.context.cacheDir, deviceInfo.osFullName)
    } catch (e) {
      console.warn('Driver cache unavailable')
    }
    try {
      await stage.loadContent('pages/Index')
    } catch (e) {
      console.error(`loadContent: ${e}`)
    }
  }
}
