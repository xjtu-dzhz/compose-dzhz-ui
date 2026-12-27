import { common, Configuration, EnvironmentCallback } from '@kit.AbilityKit'
import { inputDevice } from '@kit.InputKit'

/** 只认物理鼠标、触控板和完整键盘。音量键也可能以键盘设备上报。 */
async function hasPointerInput(): Promise<boolean> {
  for (const id of await inputDevice.getDeviceList()) {
    try {
      const device = await inputDevice.getDeviceInfo(id)
      if (device.isVirtual) continue
      if (device.sources.includes('mouse') || device.sources.includes('touchpad')) return true
      if (device.sources.includes('keyboard') &&
        (await inputDevice.getKeyboardType(id)) === inputDevice.KeyboardType.ALPHABETIC_KEYBOARD) return true
    } catch (_) {
      // 枚举后可能已经拔出。
    }
  }
  return false
}

export class InteractionSettings {
  private release?: () => void

  start(context: common.UIAbilityContext, publish: (pointer: boolean, weight: number) => void,
    lowMemory: () => void): void {
    this.stop()
    let active = true
    let revision = 0
    let pointer = false
    let weight = context.config.fontWeightScale ?? 1
    const app = context.getApplicationContext()
    let registration: number | undefined = undefined
    const environment: EnvironmentCallback = {
      onConfigurationUpdated: (config: Configuration): void => {
        const next = config.fontWeightScale ?? 1
        if (!active || next === weight) return
        weight = next
        publish(pointer, weight)
      },
      onMemoryLevel: (): void => { if (active) lowMemory() },
    }
    const refresh = (): void => {
      if (!active) return
      const current = ++revision
      hasPointerInput().then((next: boolean) => {
        if (!active || current !== revision || pointer === next) return
        pointer = next
        publish(pointer, weight)
      }).catch(() => {})
    }
    this.release = (): void => {
      active = false
      try { inputDevice.off('change', refresh) } catch (_) {}
      if (registration !== undefined) {
        try { app.off('environment', registration).catch(() => {}) } catch (_) {}
      }
    }
    try { registration = app.on('environment', environment) } catch (_) {}
    publish(pointer, weight)
    try { inputDevice.on('change', refresh) } catch (_) {}
    refresh()
  }

  stop(): void {
    this.release?.()
    this.release = undefined
  }
}
