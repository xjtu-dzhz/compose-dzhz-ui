import { common } from '@kit.AbilityKit'
import { fileIo as fs } from '@kit.CoreFileKit'
import { Theme } from '@kit.ArkUI'
import { deviceInfo } from '@kit.BasicServicesKit'
import { vibrator } from '@kit.SensorServiceKit'
import { ArkUIViewController, Compose } from '@cpf-kmp-cmp/compose'
import native from 'libentry.so'
import { WindowMotion } from './WindowMotion'
import { WindowEnvironment } from './WindowEnvironment'
import { InteractionSettings } from './InteractionSettings'
import { TouchFeedback } from './TouchFeedback'
import { XComponentFrameRate } from './XComponentFrameRate'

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
  private xcompRate: XComponentFrameRate = new XComponentFrameRate()
  private xcompEnabled: boolean = false
  private reducedMotion: boolean = false
  private coldMarkerPath: string = ''
  private windowId: number = -1
  @State private starting: boolean = true
  private startupTimer: number = -1

  private reveal(): void {
    if (this.startupTimer !== -1) clearTimeout(this.startupTimer)
    this.startupTimer = -1
    if (this.starting) {
      this.starting = false
      if (this.coldMarkerPath !== '') {
        try {
          const f = fs.openSync(this.coldMarkerPath, fs.OpenMode.CREATE | fs.OpenMode.WRITE_ONLY)
          fs.closeSync(f)
        } catch (_) {}
        this.coldMarkerPath = ''
      }
    }
  }

  onWillApplyTheme(theme: Theme): void {
    this.environment.setBrand(theme.colors.brand)
  }

  aboutToAppear(): void {
    // 读不到 ID 时，常亮请求会因查不到窗口而跳过，Compose 仍可启动。
    let windowId = -1
    let fallbackMs = 2000
    try {
      const context = this.getUIContext().getHostContext() as common.UIAbilityContext
      const win = context.windowStage.getMainWindowSync()
      windowId = win.getWindowProperties().id
      this.xcompEnabled = native.isXComponentFrameRateEnabled()
      const holdMs = native.getColdLaunchHoldMs()
      fallbackMs = holdMs > 0 ? Math.max(2000, holdMs + 1500) : 2000
      if (holdMs > 0) {
        const marker = context.cacheDir + '/cold_warmed_v1.flag'
        try {
          if (!fs.accessSync(marker)) {
            this.coldMarkerPath = marker
            native.setLaunchCold(windowId, true)
          }
        } catch (_) {
          this.coldMarkerPath = marker
          native.setLaunchCold(windowId, true)
        }
      }
      this.motion.start(win, (cornerPx: number, reduced: boolean, rate: number, side: number, touch: boolean) => {
        this.reducedMotion = reduced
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
    // 仅在首绘回调丢失时兜底。首绘、触摸或离开页面都立即撤下启动层。
    this.startupTimer = setTimeout((): void => { this.reveal() }, fallbackMs)
    this.controller = native.create(windowId, hasVibrator(), (kind: number): void => {
      this.touch.play(kind)
    }, (): void => {
      native.probeGlesCapabilities()
      this.reveal()
    })
  }

  aboutToDisappear(): void {
    this.xcompRate.end(this.getUIContext())
    this.reveal()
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
      // 复用系统启动图。首页在原窗口内正常布局和绘制，启动层不接收触摸或无障碍焦点。
      if (this.starting) {
        Stack() {
          Image($r('app.media.start')).width(80).height(80).objectFit(ImageFit.Contain)
            .hitTestBehavior(HitTestMode.None).accessibilityLevel('no')
        }.width('100%').height('100%').backgroundColor($r('app.color.launch'))
          .hitTestBehavior(HitTestMode.None).accessibilityLevel('no-hide-descendants')
      }
    }.id('composeHostRoot').width('100%').height('100%')
      .onTouch((event: TouchEvent) => {
        if (event.type === TouchType.Down) {
          this.xcompRate.end(this.getUIContext())
          if (this.starting) this.reveal()
        }
      })
  }

  onPageShow(): void {
    this.touch.setVisible(true)
    native.setMemoryPressure(false)
    this.controller?.onPageShow()
  }

  onPageHide(): void {
    this.xcompRate.end(this.getUIContext())
    this.reveal()
    this.touch.setVisible(false)
    this.controller?.onPageHide()
  }

  // Compose 没处理时返回 false，由系统退回桌面
  onBackPress(): boolean {
    if (this.xcompEnabled && !this.reducedMotion) {
      this.xcompRate.begin(this.getUIContext())
    }
    const handled = this.controller?.onBackPress() ?? false
    if (!handled) this.xcompRate.end(this.getUIContext())
    return handled
  }
}
