import { ConfigurationConstant, UIAbility } from '@kit.AbilityKit'
import { window } from '@kit.ArkUI'

export default class EntryAbility extends UIAbility {
  async onWindowStageCreate(stage: window.WindowStage): Promise<void> {
    try {
      this.context.getApplicationContext().setColorMode(ConfigurationConstant.ColorMode.COLOR_MODE_NOT_SET)
    } catch (e) {
      console.warn(`setColorMode: ${e}`)
    }
    try {
      // 先全屏再载入页面，Compose 第一帧就能拿到状态栏和导航条的边距
      await stage.getMainWindowSync().setWindowLayoutFullScreen(true)
    } catch (e) {
      console.warn(`setWindowLayoutFullScreen: ${e}`)
    }
    try {
      await stage.loadContent('pages/Index')
    } catch (e) {
      console.error(`loadContent: ${e}`)
    }
  }
}
