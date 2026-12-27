// 触感映射参考 JimmyWang0417/dzhz 的 Device.ets（GPL-3.0）。
import { audio } from '@kit.AudioKit'
import { vibrator } from '@kit.SensorServiceKit'

// 对应 Kotlin 的 SegmentTick、SegmentFrequentTick、ContextClick、Confirm、Reject。
const presets: string[] = ['haptic.effect.sharp', 'haptic.effect.soft', 'haptic.effect.hard',
  'haptic.notice.success', 'haptic.notice.fail']
const durations: number[] = [12, 7, 12, 25, 45]

export class TouchFeedback {
  private support: Map<string, Promise<boolean>> = new Map()
  private visible: boolean = false
  private revision: number = 0

  setVisible(visible: boolean): void {
    this.visible = visible
    if (!visible) this.revision++
  }

  async play(kind: number): Promise<void> {
    if (!this.visible || !Number.isInteger(kind) || kind < 0 || kind >= presets.length) return
    const current = ++this.revision
    try {
      if (canIUse('SystemCapability.Multimedia.Audio.Volume')) {
        const group = audio.getAudioManager().getVolumeManager().getVolumeGroupManagerSync(audio.DEFAULT_VOLUME_GROUP_ID)
        if (group.getRingerModeSync() === audio.AudioRingMode.RINGER_MODE_SILENT) return
      }
    } catch (_) {}
    const preset = presets[kind]
    try {
      let available = this.support.get(preset)
      if (available === undefined) {
        available = vibrator.isSupportEffect(preset)
        this.support.set(preset, available)
      }
      if (await available) {
        if (current !== this.revision) return
        await vibrator.startVibration({ type: 'preset', effectId: preset }, { usage: 'touch' })
        return
      }
    } catch (_) {
      this.support.delete(preset)
    }
    if (current !== this.revision) return
    try {
      await vibrator.startVibration({ type: 'time', duration: durations[kind] }, { usage: 'touch' })
    } catch (_) {}
  }
}
