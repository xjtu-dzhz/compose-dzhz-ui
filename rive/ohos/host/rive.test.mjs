import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { stripTypeScriptTypes } from 'node:module'
import { Script, createContext } from 'node:vm'
import test from 'node:test'

const raw = readFileSync(new URL('./RiveSurface.ets', import.meta.url), 'utf8').replaceAll('\r\n', '\n')
const source = raw
  .replace(/^import\s+[\s\S]*?from\s+['"][^'"]+['"]\s*$/gm, '')
  .replace(/^@Component\nstruct RiveSurface \{[\s\S]*?^\}\n/gm, '')
  .replace(/^@Builder\nfunction riveSurface[\s\S]*?^\}\n/gm, '')
  .replace(/^export\s+/gm, '')
const script = new Script(stripTypeScriptTypes(source) + '\n({ RiveSlot, RiveSurfaces, registerRiveSurface, unregisterRiveSurface })')

function harness(options = {}) {
  const renderers = []
  const calls = []
  let initCalls = 0
  const registrations = []

  class FakeNativeObject {
    cppPointer = 100n
    released = false
    release() {
      assert.equal(this.released, false)
      this.released = true
      calls.push(`release:${this.constructor.name}`)
    }
  }

  class FakeViewModelInstance extends FakeNativeObject {
    constructor() {
      super()
      this.numbers = new Map()
      this.triggers = []
    }
    getNumberProperty(name) {
      if (!this.numbers.has(name)) this.numbers.set(name, { value: 0 })
      const prop = this.numbers.get(name)
      return new Proxy(prop, {
        set(target, key, val) {
          target[key] = val
          if (key === 'value') calls.push(`number:${name}=${val}`)
          return true
        },
      })
    }
    getTriggerProperty(name) {
      return {
        trigger: () => {
          this.triggers.push(name)
          calls.push(`trigger:${name}`)
        },
      }
    }
  }

  class FakeViewModel extends FakeNativeObject {
    constructor() {
      super()
      this.properties = options.properties ?? [
        { name: 'beat', type: 2 },
        { name: 'gazeX', type: 2 },
        { name: 'gazeY', type: 2 },
        { name: 'voice', type: 2 },
        { name: 'poke', type: 7 },
        { name: 'kick', type: 7 },
        { name: 'blink', type: 7 },
      ]
    }
    createDefaultInstance() {
      calls.push('createDefaultInstance')
      return new FakeViewModelInstance()
    }
  }

  class FakeStateMachine extends FakeNativeObject {
    advance() {
      if (options.advanceThrows) throw new Error('failed to advance')
      return false
    }
    set viewModelInstance(v) {
      this._vm = v
      calls.push('bindViewModelInstance')
    }
    get viewModelInstance() { return this._vm }
  }

  class FakeArtboard extends FakeNativeObject {
    get firstStateMachine() { return new FakeStateMachine() }
    drawFit() {
      if (options.drawThrows) throw new Error('failed to draw')
      calls.push('drawFit')
    }
  }

  class FakeLoader extends FakeNativeObject {
    constructor(context, loadCDNAssets) {
      super()
      assert.ok(context.resourceManager)
      assert.equal(loadCDNAssets, false)
    }
  }

  class FakeFile extends FakeNativeObject {
    constructor(buffer, type, loader) {
      super()
      assert.equal(type, 0)
      assert.ok(loader instanceof FakeLoader && !loader.released)
      if (options.importThrows) throw new Error('malformed file')
      this.buffer = buffer
      calls.push(`file:${buffer.byteLength}`)
    }
    get firstArtboard() { return new FakeArtboard() }
    getViewModelByName(name) {
      calls.push(`getViewModelByName:${name}`)
      if (options.missingViewModel) throw new Error('missing view model')
      return new FakeViewModel()
    }
    defaultViewModelForArtboard() {
      calls.push('defaultViewModelForArtboard')
      return new FakeViewModel()
    }
  }

  class FakeRenderer {
    constructor(uiContext, type) {
      this.uiContext = uiContext
      this.type = type
      renderers.push(this)
      this.isPlaying = false
      this.everStarted = false
      calls.push('renderer:new')
    }
    make() {
      if (options.makeThrows) throw new Error('no native renderer')
      this.hasCppObject = true
      calls.push('renderer:make')
    }
    setSurface(id) { calls.push(`renderer:setSurface:${id}`); this.start() }
    start() {
      if (options.startThrows) throw new Error('failed to start')
      this.everStarted = true
      this.isPlaying = !options.silentStartFailure
      calls.push('renderer:start')
    }
    stop() { this.isPlaying = false; calls.push('renderer:stop') }
    cppMarkDisposing() { calls.push('renderer:cppMarkDisposing') }
    destroySurface() { calls.push('renderer:destroySurface') }
    delete() { calls.push('renderer:delete') }
    disposeDependencies() { calls.push('renderer:sharedSurfaceReleased') }
    release() {
      assert.equal(this.hasCppObject, true)
      assert.equal(this.isPlaying, false)
      this.hasCppObject = false
      calls.push('renderer:release')
      if (this.everStarted) Promise.resolve().then(() => this.disposeDependencies())
      if (options.releaseThrows) throw new Error('failed to release renderer')
    }
  }

  const timers = new Map()
  let timerId = 0
  const ctx = createContext({
    setTimeout(callback, ms) {
      assert.equal(ms, 5000)
      timers.set(++timerId, callback)
      return timerId
    },
    clearTimeout(id) { timers.delete(id) },
    initializeRive: () => {
      initCalls++
      if (options.initThrows) throw new Error('init failed')
    },
    Renderer: FakeRenderer,
    RendererType: { Rive: 0 },
    Fit: { CONTAIN: 0 },
    Alignment: { CENTER: 0 },
    File: FakeFile,
    FallbackAssetLoader: FakeLoader,
    XComponentController: class {},
    wrapBuilder: fn => ({ builder: fn }),
    riveSurface: () => {},
    registerComposeInteropBuilder: (name, builder) => { registrations.push({ name, builder }) },
    Uint8Array,
    Number,
    Map,
    JSON,
  })
  const uiContext = {
    getHostContext: () => ({
      resourceManager: {
        getRawFileContent: async path => {
          calls.push(`raw:${path}`)
          if (options.loadThrows) throw new Error('missing file')
          return options.load ? options.load(path) : new Uint8Array([0, 1, 2, 3, 4, 5]).subarray(1, 5)
        },
      },
    }),
  }
  const mod = script.runInContext(ctx)
  function host(id = 1) {
    const events = []
    const surfaces = new mod.RiveSurfaces(id, (token, event, value) => events.push({ token, event, value }))
    mod.registerRiveSurface(surfaces)
    const slot = (token = -7, path = 'rive/sample.riv', model = 'SampleModel') =>
      new mod.RiveSlot(id, token, path, model, uiContext)
    const play = (token = -7) => surfaces.command('rivePlaying', String(token), '1')
    const attach = (path, model) => {
      const s = slot(-7, path, model)
      s.onSurfaceCreated('surf')
      play()
      return s
    }
    return { surfaces, slot, play, attach, events }
  }
  return { mod, host, renderers, calls, registrations, timers, getInitCalls: () => initCalls }
}

const flush = () => new Promise(resolve => setImmediate(resolve))

test('uses only the public Rive API and accepts the host callback without importing libentry', () => {
  assert.doesNotMatch(raw, /Pidai|libentry\.so|@ohos\/rive\//)
  assert.match(raw, /from '@ohos\/rive'/)
})

test('first drawn frame publishes the schema once; idle state machines wake once per batch', async () => {
  const h = harness()
  const { attach, surfaces, events } = h.host()
  assert.equal(h.registrations[0].name, 'DzhzRiveSurface')
  attach()
  await flush()
  assert.equal(h.getInitCalls(), 1)
  assert.ok(h.calls.includes('file:4'))
  assert.ok(h.calls.includes('getViewModelByName:SampleModel'))
  assert.deepEqual(events, [])
  const renderer = h.renderers[0]
  renderer.draw()
  renderer.draw()
  await flush()
  assert.equal(events.length, 1)
  assert.equal(events[0].token, -7)
  assert.equal(events[0].event, 80)
  assert.deepEqual(JSON.parse(events[0].value), {
    beat: 'NUMBER', gazeX: 'NUMBER', gazeY: 'NUMBER', voice: 'NUMBER',
    poke: 'TRIGGER', kick: 'TRIGGER', blink: 'TRIGGER',
  })

  renderer.advance(0)
  h.calls.length = 0
  surfaces.command('riveNumber', '-7', JSON.stringify({ gazeX: 0.5, gazeY: -1, voice: 0.25 }))
  surfaces.command('riveTrigger', '-7', JSON.stringify({ name: 'poke' }))
  surfaces.command('rivePlaying', '-7', '0')
  assert.deepEqual(h.calls, [
    'number:gazeX=0.5', 'number:gazeY=-1', 'number:voice=0.25', 'renderer:start',
    'trigger:poke', 'renderer:stop',
  ])
  h.calls.length = 0
  surfaces.command('riveDispose', '-7')
  surfaces.command('riveNumber', '-7', '{"beat":42}')
  surfaces.command('riveDispose', '-7')
  surfaces.destroy()
  await Promise.resolve()
  assert.deepEqual(h.calls, [
    'renderer:cppMarkDisposing', 'renderer:stop', 'renderer:release', 'renderer:sharedSurfaceReleased',
    'release:FakeStateMachine', 'release:FakeViewModelInstance', 'release:FakeViewModel',
    'release:FakeArtboard', 'release:FakeFile',
  ])
})

test('no local file read or native setup while hidden or paused, in either mount order', async () => {
  const h = harness()
  const { surfaces, play, slot } = h.host()
  surfaces.visibility(false)
  play()
  slot(-7, 'rive/sample.riv', '').onSurfaceCreated('a')
  slot(-8).onSurfaceCreated('b')
  await flush()
  assert.deepEqual(h.calls, [])
  surfaces.visibility(true)
  await flush()
  assert.ok(h.calls.includes('defaultViewModelForArtboard'))
  assert.equal(h.renderers.length, 1)
  surfaces.command('rivePlaying', '-7', '0')
  surfaces.visibility(false)
  surfaces.visibility(true)
  assert.equal(h.renderers[0].isPlaying, false)
  play(-8)
  await flush()
  assert.equal(h.renderers.length, 2)
  assert.equal(h.getInitCalls(), 1)
  surfaces.visibility(false)
  surfaces.command('riveNumber', '-8', '{"beat":1}')
  assert.equal(h.renderers[1].isPlaying, false)
  surfaces.visibility(true)
  assert.equal(h.renderers[1].isPlaying, true)
  assert.equal(h.renderers[0].isPlaying, false)
})

test('hosts may reuse tokens, and old slots cannot attach to a new host with the same ID', async () => {
  const h = harness()
  const first = h.host(5)
  const second = h.host(6)
  const old = first.attach()
  second.attach()
  assert.throws(() => h.host(5), /Duplicate/)
  assert.equal(h.registrations.length, 1)
  await flush()
  h.renderers[0].draw()
  h.renderers[1].draw()
  h.mod.unregisterRiveSurface(first.surfaces)
  await flush()
  assert.deepEqual(first.events, [])
  assert.equal(second.events.length, 1)
  const replacement = h.host(5)
  h.mod.unregisterRiveSurface(first.surfaces)
  replacement.play()
  old.onSurfaceCreated('zombie')
  replacement.slot().onSurfaceCreated('new')
  await flush()
  assert.ok(!h.calls.includes('renderer:setSurface:zombie'))
  assert.ok(h.calls.includes('renderer:setSurface:new'))
  assert.equal(h.renderers[1].isPlaying, true)
})

test('stale asynchronous reads, draw notifications and destroy callbacks cannot replace the live surface', async () => {
  const reads = []
  const h = harness({ load: () => new Promise((resolve, reject) => reads.push({ resolve, reject })) })
  const { attach, events, surfaces } = h.host()
  const slot = attach()
  slot.onSurfaceCreated('second')
  slot.onSurfaceDestroyed('surf')
  reads[0].reject(new Error('stale'))
  reads[1].resolve(new Uint8Array([1]))
  await flush()
  assert.equal(h.renderers.length, 1)
  h.renderers[0].draw()
  slot.onSurfaceCreated('third')
  reads[2].resolve(new Uint8Array([2]))
  await flush()
  assert.deepEqual(events, [])
  h.renderers[1].draw()
  await flush()
  assert.equal(events.length, 1)
  assert.equal(events[0].event, 80)
  slot.onSurfaceCreated('fourth')
  surfaces.command('riveDispose', '-7')
  reads[3].resolve(new Uint8Array([3]))
  await flush()
  assert.equal(h.renderers.length, 2)
  assert.equal(h.calls.filter(c => c === 'release:FakeFile').length, 2)
})

test('a hide during the read defers allocation until the next show', async () => {
  const h = harness()
  const { attach, surfaces } = h.host()
  attach()
  surfaces.visibility(false)
  await flush()
  assert.equal(h.getInitCalls(), 0)
  surfaces.visibility(true)
  await flush()
  assert.equal(h.renderers.length, 1)
})

test('first frame timeout covers a stalled worker but never counts hidden or paused time', async () => {
  const h = harness()
  const { attach, surfaces, play, events } = h.host()
  const slot = attach()
  await flush()
  const [initial] = h.timers.values()
  surfaces.visibility(false)
  assert.equal(h.timers.size, 0)
  surfaces.visibility(true)
  const [resumed] = h.timers.values()
  surfaces.command('rivePlaying', '-7', '0')
  assert.equal(h.timers.size, 0)
  play()
  const [restarted] = h.timers.values()
  slot.onSurfaceCreated('replacement')
  await flush()
  assert.equal(h.timers.size, 1)
  for (const stale of [initial, resumed, restarted]) stale()
  assert.deepEqual(events, [])
  const [timeout] = h.timers.values()
  play()
  assert.equal([...h.timers.values()][0], timeout)
  timeout()
  h.renderers[1].draw()
  await flush()
  assert.equal(h.timers.size, 0)
  assert.deepEqual(events, [{ token: -7, event: 81, value: '' }])
  assert.equal(h.calls.filter(c => c === 'release:FakeFile').length, 2)
})

test('a slow rawfile read completing after timeout cannot start the renderer', async () => {
  let complete
  const h = harness({ load: () => new Promise(resolve => { complete = resolve }) })
  const { attach, events } = h.host()
  attach()
  const [timeout] = h.timers.values()
  timeout()
  complete(new Uint8Array([1, 2]))
  await flush()
  assert.deepEqual(events, [{ token: -7, event: 81, value: '' }])
  assert.equal(h.getInitCalls(), 0)
})

test('SDK swallowing a start or resume error still signals once and releases the renderer', async () => {
  for (const resume of [false, true]) {
    const options = { silentStartFailure: !resume }
    const h = harness(options)
    const { attach, surfaces, events } = h.host()
    attach()
    await flush()
    if (resume) {
      h.renderers[0].draw()
      await flush()
      surfaces.visibility(false)
      options.silentStartFailure = true
      surfaces.visibility(true)
    }
    await flush()
    assert.deepEqual(events.map(e => e.event), resume ? [80, 81] : [81])
    assert.equal(h.timers.size, 0)
    assert.equal(h.calls.filter(c => c === 'renderer:release').length, 1)
  }
})

test('missing texture fails once and a late attach cannot resurrect a failed player', async () => {
  const h = harness()
  const { play, events, slot, surfaces } = h.host()
  play()
  const [initial] = h.timers.values()
  surfaces.visibility(false)
  initial()
  assert.deepEqual(events, [])
  surfaces.visibility(true)
  const [timeout] = h.timers.values()
  timeout()
  slot().onSurfaceCreated('late')
  play()
  await flush()
  assert.deepEqual(events.map(e => e.event), [81])
  assert.equal(h.renderers.length, 0)
  assert.equal(h.timers.size, 0)
})

test('a resumed worker must draw again but must not announce a second session', async () => {
  const h = harness()
  const { attach, events, surfaces } = h.host()
  attach()
  await flush()
  h.renderers[0].draw()
  await flush()
  surfaces.visibility(false)
  surfaces.visibility(true)
  assert.equal(h.timers.size, 1)
  h.renderers[0].draw()
  await flush()
  assert.deepEqual(events.map(e => e.event), [80])
  assert.equal(h.timers.size, 0)
  surfaces.visibility(false)
  surfaces.visibility(true)
  const [timeout] = h.timers.values()
  timeout()
  await flush()
  assert.deepEqual(events.map(e => e.event), [80, 81])
  assert.equal(h.calls.filter(c => c === 'renderer:release').length, 1)
})

test('in-flight triggers are dropped while hidden or paused, numbers remain current', async () => {
  const h = harness()
  const { attach, surfaces, play, events } = h.host()
  attach()
  await flush()
  const [timeout] = h.timers.values()
  h.renderers[0].draw()
  await flush()
  assert.equal(h.timers.size, 0)
  timeout()
  surfaces.visibility(false)
  surfaces.command('riveTrigger', '-7', '{"name":"poke"}')
  surfaces.visibility(true)
  surfaces.command('rivePlaying', '-7', '0')
  surfaces.command('riveNumber', '-7', '{"beat":4}')
  surfaces.command('riveTrigger', '-7', '{"name":"kick"}')
  play()
  surfaces.command('riveTrigger', '-7', '{"name":"blink"}')
  assert.deepEqual(h.calls.filter(c => /^(number:|trigger:)/.test(c)), ['number:beat=4', 'trigger:blink'])
  h.renderers[0].draw()
  await flush()
  assert.deepEqual(events.map(e => e.event), [80])
  assert.equal(h.timers.size, 0)
})

test('late texture creation and destruction after disposal leave no lanes or pending surfaces', async () => {
  const h = harness()
  const { attach, surfaces, events } = h.host()
  const slot = attach()
  await flush()
  const [timeout] = h.timers.values()
  surfaces.command('riveDispose', '-7')
  assert.equal(h.timers.size, 0)
  timeout()
  slot.onSurfaceCreated('late')
  assert.equal(surfaces.lanes.size, 0)
  slot.onSurfaceDestroyed('late')
  assert.equal(surfaces.pending.size, 0)
  slot.onSurfaceCreated('late-again')
  surfaces.destroy()
  assert.equal(surfaces.pending.size, 0)
  assert.equal(h.renderers.length, 1)
  assert.deepEqual(events, [])
})

test('surface recreation restores the latest numbers before starting and drops old triggers', async () => {
  const h = harness()
  const { attach, surfaces } = h.host()
  const slot = attach()
  await flush()
  h.renderers[0].draw()
  await flush()
  surfaces.command('riveNumber', '-7', '{"beat":1,"voice":0.5}')
  surfaces.command('riveTrigger', '-7', '{"name":"blink"}')
  slot.onSurfaceDestroyed('surf')
  h.calls.length = 0
  surfaces.command('riveNumber', '-7', '{"beat":2}')
  surfaces.command('riveTrigger', '-7', '{"name":"poke"}')
  slot.onSurfaceCreated('new')
  await flush()
  assert.deepEqual(h.calls.filter(c => /^(number:|trigger:|renderer:start)/.test(c)),
    ['number:beat=2', 'number:voice=0.5', 'renderer:start'])
})

test('only local rawfile .riv paths reach the loader', async () => {
  for (const path of ['../evil.riv', 'a/../b.riv', 'https://bad/a.riv', '/asset.riv', 'a.json', 'a//b.riv']) {
    const h = harness()
    const { attach, events } = h.host()
    attach(path)
    await flush()
    assert.deepEqual(events, [{ token: -7, event: 81, value: '' }])
    assert.deepEqual(h.calls, [])
  }
})

test('release errors preserve startup failure reporting and worker ownership of dependencies', async () => {
  for (const started of [false, true]) {
    const h = harness({ startThrows: !started, releaseThrows: true })
    const { attach, surfaces, events } = h.host()
    attach()
    await flush()
    surfaces.destroy()
    if (started) {
      assert.deepEqual(events, [])
      assert.ok(!h.calls.includes('renderer:sharedSurfaceReleased'))
      assert.ok(!h.calls.includes('release:FakeFile'))
      await flush()
    } else {
      assert.deepEqual(events, [{ token: -7, event: 81, value: '' }])
    }
    assert.equal(h.calls.filter(c => c === 'renderer:release').length, 1)
    assert.deepEqual(h.calls.slice(-6), [
      'renderer:sharedSurfaceReleased', 'release:FakeStateMachine', 'release:FakeViewModelInstance',
      'release:FakeViewModel', 'release:FakeArtboard', 'release:FakeFile',
    ])
  }
})

test('initialization, file import, binding and renderer failures signal once and release acquired resources', async () => {
  for (const option of ['initThrows', 'loadThrows', 'importThrows', 'missingViewModel',
    'makeThrows', 'startThrows', 'drawThrows', 'advanceThrows']) {
    const h = harness({ [option]: true })
    const { attach, surfaces, events } = h.host()
    attach()
    await flush()
    if (option === 'drawThrows') {
      h.renderers[0].draw()
      h.renderers[0].draw()
    }
    if (option === 'advanceThrows') h.renderers[0].advance(0)
    await flush()
    surfaces.visibility(false)
    surfaces.visibility(true)
    surfaces.destroy()
    assert.deepEqual(events, [{ token: -7, event: 81, value: '' }], option)
    if (option === 'makeThrows') {
      assert.ok(!h.calls.includes('renderer:cppMarkDisposing'))
      assert.ok(!h.calls.includes('renderer:release'))
    }
    assert.equal(h.calls.filter(c => c === 'release:FakeLoader').length,
      ['initThrows', 'loadThrows'].includes(option) ? 0 : 1, option)
    assert.equal(h.calls.filter(c => c === 'release:FakeFile').length,
      ['initThrows', 'loadThrows', 'importThrows'].includes(option) ? 0 : 1, option)
  }
})
