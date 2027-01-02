import { FrameNode } from '@ohos.arkui.node'
import { UIContext } from '@ohos.arkui.UIContext'
import { deviceInfo } from '@kit.BasicServicesKit'
import native from 'libentry.so'

/**
 * 为绘制侧 XComponent 申请返回转场期间的 120 Hz 期望帧率。
 * 仅在开关启用且 API >= 12 时生效（底层优先使用 API 11/12 的 OH_NativeXComponent 接口，兼容 API 17）；
 * 超时、触摸、离页、销毁或未处理返回时恢复 {0, 0, 0}。
 */
export class XComponentFrameRate {
  private activeId: number = -1
  private timer: number = -1
  private onEvent?: (msg: string) => void

  constructor(onEvent?: (msg: string) => void) {
    this.onEvent = onEvent
  }

  private findTarget(ctx: UIContext): FrameNode | null {
    const root = ctx.getAttachedFrameNodeById('composeHostRoot')
    if (!root) return null
    const queue: FrameNode[] = [root]
    let found: FrameNode | null = null
    let budget: number = 64
    while (queue.length > 0) {
      const node = queue.pop()
      if (!node || !node.isAttached() || budget-- <= 0) return null
      if (node.getNodeType() === 'XComponent') {
        if (found !== null) return null
        found = node
      } else {
        const count = node.getChildrenCount()
        if (count > budget) return null
        for (let i = 0; i < count; i++) {
          const child = node.getChild(i)
          if (!child) return null
          queue.push(child)
        }
      }
    }
    return found
  }

  begin(ctx: UIContext): void {
    if (deviceInfo.sdkApiVersion < 12) return
    if (this.activeId >= 0) {
      if (this.timer >= 0) clearTimeout(this.timer)
      this.timer = setTimeout((): void => this.end(ctx), 750)
      return
    }
    try {
      const node = this.findTarget(ctx)
      if (!node || node.getUniqueId() < 0) {
        this.onEvent?.('xcomp-missing')
        return
      }
      this.activeId = node.getUniqueId()
      const rc = native.setXComponentFrameRate(node, 0, 120, 120)
      this.onEvent?.('xcomp-set-' + this.activeId + '-' + rc)
      if (rc !== 0) {
        this.activeId = -1
        return
      }
      this.timer = setTimeout((): void => this.end(ctx), 750)
    } catch (_) {
      this.activeId = -1
      this.onEvent?.('xcomp-error')
    }
  }

  end(ctx: UIContext): void {
    if (this.activeId < 0) return
    if (this.timer >= 0) clearTimeout(this.timer)
    this.timer = -1
    const id = this.activeId
    this.activeId = -1
    try {
      const node = this.findTarget(ctx)
      if (!node || node.getUniqueId() !== id) {
        this.onEvent?.('xcomp-detached')
        return
      }
      const rc = native.setXComponentFrameRate(node, 0, 0, 0)
      this.onEvent?.('xcomp-reset-' + id + '-' + rc)
    } catch (_) {
      this.onEvent?.('xcomp-reset-error')
    }
  }
}
