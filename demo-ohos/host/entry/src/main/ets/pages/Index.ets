import { ArkUIViewController, Compose } from '@cpf-kmp-cmp/compose'
import native from 'libentry.so'

@Entry
@Component
struct Index {
  private controller: ArkUIViewController = native.create()

  build() {
    Stack() {
      Compose({ controller: this.controller, libraryName: 'entry' })
    }.width('100%').height('100%')
  }

  onPageShow(): void {
    this.controller.onPageShow()
  }

  onPageHide(): void {
    this.controller.onPageHide()
  }

  // Compose 没处理时返回 false，由系统退回桌面
  onBackPress(): boolean {
    return this.controller.onBackPress()
  }
}
