import { common } from '@kit.AbilityKit'
import { registerComposeInteropBuilder } from '@cpf-kmp-cmp/compose/src/main/ets/compose/ArkUIView'
import {
  Alignment,
  Artboard,
  FallbackAssetLoader,
  File,
  Fit,
  initializeRive,
  Renderer,
  RendererType,
  StateMachineInstance,
  ViewModel,
  ViewModelInstance,
} from '@ohos/rive'

const SIGNAL_READY = 80
const SIGNAL_ERROR = 81
const FIRST_FRAME_TIMEOUT_MS = 5000
const VM_PROP_NUMBER = 2
const VM_PROP_TRIGGER = 7
const SAFE_ASSET_PATH = /^([a-zA-Z0-9_-][a-zA-Z0-9_.-]*\/)*[a-zA-Z0-9_-][a-zA-Z0-9_.-]*\.riv$/

type Receive = (token: number, event: number, payload: string) => void

interface RiveSurfaceArgs {
  hostId: number
  token: number
  assetPath: string
  viewModelName: string
  exposed: boolean
}

interface Surface {
  id: string
  assetPath: string
  viewModelName: string
  uiContext: UIContext
}

interface TriggerCommand {
  name: string
}

let riveInitialized: boolean = false

// @ohos/rive owns the native worker once start() has run. Its disposal callback then
// decides when the objects used by draw/advance can safely be freed.
class TextureRiveRenderer extends Renderer {
  private readonly file: File
  private readonly artboard: Artboard
  private readonly stateMachine: StateMachineInstance
  private readonly viewModel: ViewModel
  private readonly vmInstance: ViewModelInstance
  private readonly onFirstFrame: () => void
  private readonly onError: () => void
  private drawn: boolean = false
  private closed: boolean = false
  private released: boolean = false

  constructor(
    uiContext: UIContext,
    file: File,
    artboard: Artboard,
    stateMachine: StateMachineInstance,
    viewModel: ViewModel,
    vmInstance: ViewModelInstance,
    onFirstFrame: () => void,
    onError: () => void,
  ) {
    super(uiContext, RendererType.Rive)
    this.file = file
    this.artboard = artboard
    this.stateMachine = stateMachine
    this.viewModel = viewModel
    this.vmInstance = vmInstance
    this.onFirstFrame = onFirstFrame
    this.onError = onError
  }

  draw(): void {
    if (this.closed) return
    try {
      this.artboard.drawFit(this.cppPointer, Fit.CONTAIN, Alignment.CENTER, 1.0, this.file.cppPointer)
      if (!this.drawn) {
        this.drawn = true
        // Do not re-enter the host or delete a renderer inside its native frame callback.
        Promise.resolve().then(this.onFirstFrame)
      }
    } catch (_) {
      Promise.resolve().then(this.onError)
    }
  }

  expectNextFrame(): void {
    this.drawn = false
  }

  advance(elapsed: number): void {
    if (this.closed) return
    try {
      if (!this.stateMachine.advance(elapsed)) this.stop()
    } catch (_) {
      Promise.resolve().then(this.onError)
    }
  }

  setNumber(name: string, value: number): void {
    this.vmInstance.getNumberProperty(name).value = value
  }

  fireTrigger(name: string): void {
    this.vmInstance.getTriggerProperty(name).trigger()
  }

  close(): void {
    if (this.closed) return
    this.closed = true
    const started = this.everStarted
    try {
      if (!this.hasCppObject) return
      try { this.cppMarkDisposing() } catch (_) {}
      // @ohos/rive 1.0.4: destroySurface (also called by delete) queues a
      // SetSurface(empty) which can rebuild EGL on the just-released window.
      // Drop make()'s single reference. The worker owns the window until
      // DisposeOnWorkerThread has destroyed EGL and notified disposeDependencies.
      this.isAttached = false
      try { this.stop() } catch (_) {}
      this.release()
    } catch (_) {
      // A failed release must not interrupt failure reporting or cleanup of other lanes.
    } finally {
      // Once started, only the worker can safely release the dependencies.
      if (!started) this.disposeDependencies()
    }
  }

  protected disposeDependencies(): void {
    if (this.released) return
    this.closed = true
    this.released = true
    try { super.disposeDependencies() } catch (_) {}
    try { this.stateMachine.release() } catch (_) {}
    try { this.vmInstance.release() } catch (_) {}
    try { this.viewModel.release() } catch (_) {}
    try { this.artboard.release() } catch (_) {}
    try { this.file.release() } catch (_) {}
  }
}

class RiveLane {
  private readonly token: number
  private readonly receive: Receive
  private readonly numbers: Map<string, number> = new Map()
  private surface?: Surface
  private renderer?: TextureRiveRenderer
  private pageVisible: boolean
  private requestedPlaying: boolean = false
  private loading: boolean = false
  private failed: boolean = false
  private ready: boolean = false
  private firstFrameTimer?: number

  constructor(token: number, receive: Receive, visible: boolean) {
    this.token = token
    this.receive = receive
    this.pageVisible = visible
  }

  private get playing(): boolean {
    return this.pageVisible && this.requestedPlaying
  }

  private cancelFirstFrameTimer(): void {
    if (this.firstFrameTimer === undefined) return
    clearTimeout(this.firstFrameTimer)
    this.firstFrameTimer = undefined
  }

  private awaitFirstFrame(surface?: Surface): void {
    if (this.firstFrameTimer !== undefined) return
    // A failed EGL worker may never call draw() or throw on the ArkTS thread.
    // Count only uninterrupted foreground playback, including the rawfile read.
    const timer: number = setTimeout(() => {
      if (this.firstFrameTimer === timer && this.playing) this.fail(surface)
    }, FIRST_FRAME_TIMEOUT_MS)
    this.firstFrameTimer = timer
  }

  private fail(surface?: Surface): void {
    if (this.surface !== surface || this.failed) return
    this.failed = true
    this.clear()
    this.receive(this.token, SIGNAL_ERROR, '')
  }

  attach(surface: Surface): void {
    if (this.failed) return
    this.clear()
    this.surface = surface
    this.syncPlaying()
  }

  detach(surfaceId: string): void {
    if (this.surface?.id !== surfaceId) return
    this.clear()
    this.syncPlaying()
  }

  clear(): void {
    // Surface identity invalidates asynchronous reads and queued callbacks even when IDs are reused.
    this.cancelFirstFrameTimer()
    this.surface = undefined
    this.loading = false
    this.ready = false
    const renderer = this.renderer
    this.renderer = undefined
    renderer?.close()
  }

  private async loadAndBind(surface: Surface): Promise<void> {
    this.loading = true
    let file: File | undefined
    let artboard: Artboard | undefined
    let stateMachine: StateMachineInstance | undefined
    let viewModel: ViewModel | undefined
    let vmInstance: ViewModelInstance | undefined
    let renderer: TextureRiveRenderer | undefined
    try {
      const path = surface.assetPath
      if (!SAFE_ASSET_PATH.test(path) || path.includes('..')) {
        this.fail(surface)
        return
      }
      const host = surface.uiContext.getHostContext() as common.UIAbilityContext
      const raw = await host.resourceManager.getRawFileContent(path)
      if (this.surface !== surface) return
      this.loading = false
      if (!this.playing) return
      if (!riveInitialized) {
        initializeRive()
        riveInitialized = true
      }
      const buffer = raw.buffer.slice(raw.byteOffset, raw.byteOffset + raw.byteLength) as ArrayBuffer
      // 1.0.4 creates the native render factory in the loader. Never fetch hosted assets.
      const loader = new FallbackAssetLoader(host, false)
      try {
        file = new File(buffer, RendererType.Rive, loader)
      } finally {
        // File retains its own reference on success.
        loader.release()
      }
      artboard = file.firstArtboard
      stateMachine = artboard.firstStateMachine
      viewModel = surface.viewModelName.length > 0
        ? file.getViewModelByName(surface.viewModelName)
        : file.defaultViewModelForArtboard(artboard)
      vmInstance = viewModel.createDefaultInstance()
      stateMachine.viewModelInstance = vmInstance

      const schema: Record<string, string> = {}
      const props = viewModel.properties
      for (let i = 0; i < props.length; i++) {
        const prop = props[i]
        const type = Number(prop.type)
        schema[prop.name] = type === VM_PROP_NUMBER ? 'NUMBER' : (type === VM_PROP_TRIGGER ? 'TRIGGER' : 'OTHER')
      }
      const payload = JSON.stringify(schema)
      renderer = new TextureRiveRenderer(surface.uiContext, file, artboard, stateMachine, viewModel, vmInstance, () => {
        if (this.surface !== surface) return
        this.cancelFirstFrameTimer()
        if (this.ready) return
        this.ready = true
        this.receive(this.token, SIGNAL_READY, payload)
      }, () => this.fail(surface))
      renderer.make()
      this.renderer = renderer
      // Recreating an XComponent keeps the logical binding. Restore state before the
      // first frame without replaying transient triggers sent to the previous surface.
      this.numbers.forEach((value: number, name: string) => this.renderer?.setNumber(name, value))
      renderer.setSurface(surface.id)
      // 1.0.4 catches start errors internally and can set everStarted before scheduleFrame fails.
      if (!renderer.everStarted || !renderer.isPlaying) throw new Error('Rive surface did not start')
    } catch (_) {
      if (renderer) {
        renderer.close()
      } else {
        try { stateMachine?.release() } catch (_) {}
        try { vmInstance?.release() } catch (_) {}
        try { viewModel?.release() } catch (_) {}
        try { artboard?.release() } catch (_) {}
        try { file?.release() } catch (_) {}
      }
      this.fail(surface)
    }
  }

  write(op: string, payload: string): void {
    const renderer = this.renderer
    const surface = this.surface
    if (this.failed) return
    try {
      if (op === 'riveNumber') {
        const values = JSON.parse(payload) as Record<string, number>
        for (const key of Object.keys(values)) {
          const value = values[key]
          if (typeof value !== 'number' || !Number.isFinite(value)) continue
          this.numbers.set(key, value)
          renderer?.setNumber(key, value)
        }
      } else if (renderer && this.playing) {
        const trigger = JSON.parse(payload) as TriggerCommand
        if (typeof trigger.name !== 'string') return
        renderer.fireTrigger(trigger.name)
      }
      // Wake an idle state machine once per batch, not once per property.
      this.syncPlaying()
    } catch (_) {
      if (surface) this.fail(surface)
    }
  }

  setPageVisible(visible: boolean): void {
    const wasPlaying = this.playing
    this.pageVisible = visible
    this.syncPlaying(!wasPlaying && this.playing)
  }

  setRequestedPlaying(playing: boolean): void {
    const wasPlaying = this.playing
    this.requestedPlaying = playing
    this.syncPlaying(!wasPlaying && this.playing)
  }

  private syncPlaying(resuming: boolean = false): void {
    if (this.failed) return
    const surface = this.surface
    // A play request can precede XComponent creation. Only actual foreground
    // resumes need another frame check, not every input that wakes an idle rig.
    if (!this.playing) {
      this.cancelFirstFrameTimer()
    } else if (!this.ready || resuming) {
      if (resuming) this.renderer?.expectNextFrame()
      this.awaitFirstFrame(surface)
    }
    if (!surface) return
    const renderer = this.renderer
    if (!renderer) {
      if (this.playing && !this.loading) this.loadAndBind(surface)
      return
    }
    try {
      if (this.playing && !renderer.isPlaying) {
        renderer.start()
        if (!renderer.isPlaying) this.fail(surface)
      } else if (!this.playing && renderer.isPlaying) {
        renderer.stop()
      }
    } catch (_) {
      this.fail(surface)
    }
  }
}

export class RiveSurfaces {
  readonly hostId: number
  private readonly receive: Receive
  private readonly lanes: Map<number, RiveLane> = new Map()
  // An XComponent can appear before its Compose effect or after riveDispose.
  // Only rivePlaying owns a lane. A standalone texture lives until its matching detach.
  private readonly pending: Map<number, Surface> = new Map()
  private visible: boolean = true
  private destroyed: boolean = false

  constructor(hostId: number, receive: Receive) {
    this.hostId = hostId
    this.receive = receive
  }

  attach(token: number, surfaceId: string, assetPath: string, viewModelName: string, uiContext: UIContext): void {
    if (this.destroyed || !Number.isInteger(token) || token >= 0) return
    const surface: Surface = { id: surfaceId, assetPath, viewModelName, uiContext }
    const lane = this.lanes.get(token)
    if (lane) lane.attach(surface)
    else this.pending.set(token, surface)
  }

  detach(token: number, surfaceId: string): void {
    if (this.pending.get(token)?.id === surfaceId) this.pending.delete(token)
    this.lanes.get(token)?.detach(surfaceId)
  }

  command(name: string, value: string, payload?: string): void {
    const token = Number(value)
    if (this.destroyed || !Number.isInteger(token) || token >= 0) return
    if (name === 'riveDispose') {
      this.pending.delete(token)
      this.lanes.get(token)?.clear()
      this.lanes.delete(token)
    } else if (name === 'rivePlaying') {
      let lane = this.lanes.get(token)
      if (!lane) {
        lane = new RiveLane(token, this.receive, this.visible)
        this.lanes.set(token, lane)
        const surface = this.pending.get(token)
        if (surface) {
          this.pending.delete(token)
          lane.attach(surface)
        }
      }
      lane.setRequestedPlaying(payload === '1')
    } else if ((name === 'riveNumber' || name === 'riveTrigger') && payload) {
      this.lanes.get(token)?.write(name, payload)
    }
  }

  visibility(visible: boolean): void {
    this.visible = visible
    this.lanes.forEach((lane: RiveLane) => lane.setPageVisible(visible))
  }

  destroy(): void {
    this.destroyed = true
    this.pending.clear()
    this.lanes.forEach((lane: RiveLane) => lane.clear())
    this.lanes.clear()
  }
}

const hosts: Map<number, RiveSurfaces> = new Map()
let riveBuilderRegistered: boolean = false

class RiveSlot extends XComponentController {
  private readonly owner?: RiveSurfaces
  private readonly token: number
  private readonly assetPath: string
  private readonly viewModelName: string
  private readonly uiContext?: UIContext

  constructor(hostId: number, token: number, assetPath: string, viewModelName: string, uiContext?: UIContext) {
    super()
    this.owner = hosts.get(hostId)
    this.token = token
    this.assetPath = assetPath
    this.viewModelName = viewModelName
    this.uiContext = uiContext
  }

  onSurfaceCreated(surfaceId: string): void {
    if (!this.uiContext) return
    this.owner?.attach(this.token, surfaceId, this.assetPath, this.viewModelName, this.uiContext)
  }

  onSurfaceDestroyed(surfaceId: string): void {
    this.owner?.detach(this.token, surfaceId)
  }
}

@Component
struct RiveSurface {
  @Require hostId: number
  @Require token: number
  @Require assetPath: string
  @Require viewModelName: string
  // The interop builder receives initial values. Subsequent ArkUIView2/ForeArkUIView
  // updates arrive via the CPF holder, without remounting the XComponent.
  @Consume('compose_args') private args: RiveSurfaceArgs
  private slot: RiveSlot = new RiveSlot(0, 0, '', '')

  aboutToAppear(): void {
    this.slot = new RiveSlot(this.hostId, this.token, this.assetPath, this.viewModelName, this.getUIContext())
  }

  build() {
    XComponent({ id: 'rive-slot-' + this.hostId.toString() + '-' + this.token.toString(),
      type: XComponentType.TEXTURE, controller: this.slot })
      .width('100%')
      .height('100%')
      .backgroundColor(Color.Transparent)
      .opacity(this.args.exposed === false ? 0 : 1)
      .hitTestBehavior(HitTestMode.None)
  }
}

@Builder
function riveSurface(args: RiveSurfaceArgs) {
  RiveSurface({ hostId: args.hostId, token: args.token, assetPath: args.assetPath, viewModelName: args.viewModelName })
}

export function registerRiveSurface(surfaces: RiveSurfaces): void {
  const owner = hosts.get(surfaces.hostId)
  if (owner && owner !== surfaces) throw new Error('Duplicate Rive host ID')
  if (!riveBuilderRegistered) {
    registerComposeInteropBuilder('DzhzRiveSurface', wrapBuilder(riveSurface).builder)
    riveBuilderRegistered = true
  }
  hosts.set(surfaces.hostId, surfaces)
}

export function unregisterRiveSurface(surfaces: RiveSurfaces): void {
  if (hosts.get(surfaces.hostId) === surfaces) hosts.delete(surfaces.hostId)
  surfaces.destroy()
}
