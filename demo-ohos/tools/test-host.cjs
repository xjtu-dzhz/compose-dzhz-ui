// 配置 OHOS_SDK_HOME 后运行 node --test demo-ohos/tools/test-host.cjs。
// 用 SDK 自带的 TypeScript 编译不含 ArkUI 布局语法的宿主类，注入可控的设备事件。
const { test } = require('node:test')
const assert = require('node:assert/strict')
const { readFileSync } = require('node:fs')
const { join } = require('node:path')
const { compileFunction } = require('node:vm')
const { setImmediate: tick } = require('node:timers/promises')
const ts = require(join(process.env.OHOS_SDK_HOME, 'ets/build-tools/ets-loader/node_modules/typescript'))

function host(name, kits) {
  const src = readFileSync(join(__dirname, '../host/entry/src/main/ets/pages', name + '.ets'), 'utf8')
  const js = ts.transpileModule(src, {
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2021 },
    reportDiagnostics: true,
  })
  assert.deepEqual(js.diagnostics, [])
  const out = {}
  const load = compileFunction(js.outputText, ['require', 'exports', 'canIUse', '$r'])
  load(id => kits[id], out, () => true, key => key)
  return new out[name]()
}

function listeners() {
  const events = new Map()
  return {
    events,
    on: (event, fn) => {
      assert.ok(!events.has(event))
      events.set(event, fn)
    },
    off: (event, fn) => {
      assert.equal(events.get(event), fn)
      events.delete(event)
    },
  }
}

for (const api of [17, 19, 20, 24]) {
  test('API ' + api + ' · 系统主题、折痕方向和窗口偏移', () => {
    const hooks = listeners()
    const rect = { left: 400, top: 250, width: 1200, height: 900 }
    const win = { ...hooks, getWindowProperties: () => ({ windowRect: rect, displayId: 13 }) }
    let live = [{ left: 1150, top: 0, width: 100, height: 1600 }]
    let liveReads = 0
    const panel = {
      id: 13, width: 2400, height: 1600,
      getLiveCreaseRegion: () => {
        liveReads++
        return { displayId: 13, creaseRects: live }
      },
    }
    const display = {
      ...hooks, isFoldable: () => true, getDisplayByIdSync: () => panel,
      getFoldDisplayMode: () => 1, FoldDisplayMode: { FOLD_DISPLAY_MODE_FULL: 1 },
      getCurrentFoldCreaseRegion: () => ({
        displayId: 13, creaseRects: [{ left: 0, top: 1150, width: 1600, height: 100 }],
      }),
    }
    const ColorMetrics = {
      resourceColor: name => ({ alpha: 255, red: name === 'sys.color.brand' ? 1 : 4, green: 2, blue: 3 }),
    }
    const watcher = host('WindowEnvironment', {
      '@kit.ArkUI': { display, ColorMetrics },
      '@kit.BasicServicesKit': { deviceInfo: { sdkApiVersion: api } },
    })
    const values = []
    watcher.start(win, (...args) => values.push(args))
    assert.deepEqual(values.at(-1), [0xff010203, 750, 0, 850, 900])
    watcher.setBrand('next')
    rect.left = 1200
    hooks.events.get('windowRectChange')()
    assert.deepEqual(values.at(-1), [0xff040203, 0, 0, 50, 900])
    live = []
    hooks.events.get('foldDisplayModeChange')()
    assert.equal(liveReads > 0, api >= 20)
    assert.equal(values.at(-1)[3], api >= 20 ? 0 : 50)
    const late = hooks.events.get('change')
    watcher.stop()
    assert.equal(hooks.events.size, 0)
    late()
    assert.deepEqual(values.at(-1), [0, 0, 0, 0, 0])
  })
}

test('全屏圆角、触摸探索、刷新率和监听释放', () => {
  const hooks = listeners()
  const rect = { left: 0, top: 0, width: 1320, height: 2856 }
  const win = { ...hooks, getWindowProperties: () => ({ windowRect: rect, displayId: 12 }) }
  const panel = {
    ...rect, densityPixels: 3, refreshRate: 120,
    getRoundedCorner: () => [28, 67, -1, NaN, Infinity, 2000].map(radius => ({ radius })),
  }
  const accessibility = {
    ...hooks, isOpenTouchGuideSync: () => true, isAnimationReduceEnabledSync: () => true,
    onAnimationReduceStateChange: fn => hooks.on('reduce', fn),
    offAnimationReduceStateChange: fn => hooks.off('reduce', fn),
  }
  const motion = host('WindowMotion', {
    '@kit.BasicServicesKit': { deviceInfo: { sdkApiVersion: 24 } },
    '@kit.ArkUI': { display: { ...hooks, getDisplayByIdSync: () => panel } },
    '@kit.AccessibilityKit': { accessibility },
  })
  const values = []
  motion.start(win, (...args) => values.push(args))
  assert.deepEqual(values.at(-1), [67, true, 120, 440, true])
  hooks.events.get('reduce')(false)
  hooks.events.get('touchGuideStateChange')(false)
  rect.width = 640
  panel.refreshRate = 60
  hooks.events.get('windowRectChange')()
  assert.deepEqual(values.at(-1), [0, false, 60, 440, false])
  motion.stop()
  assert.equal(hooks.events.size, 0)
})

test('外设乱序返回、配置变更和内存通知', async () => {
  const hooks = listeners()
  let config
  let lowMemory = 0
  let released = false
  const app = {
    on: (_, fn) => { config = fn; return 0 },
    off: async (_, id) => { released = id === 0 },
  }
  const devices = [{ sources: ['mouse'], isVirtual: true }, { sources: ['keyboard'] }]
  const inputDevice = {
    ...hooks, KeyboardType: { ALPHABETIC_KEYBOARD: 2 },
    getDeviceList: async () => [0, 1], getDeviceInfo: async i => devices[i],
    getKeyboardType: async () => 3,
  }
  const receiver = host('InteractionSettings', { '@kit.InputKit': { inputDevice } })
  const values = []
  receiver.start({ config: {}, getApplicationContext: () => app }, (...v) => values.push(v), () => lowMemory++)
  await tick()
  assert.deepEqual(values, [[false, 1]])
  let finish
  inputDevice.getDeviceList = () => new Promise(resolve => { finish = resolve })
  hooks.events.get('change')()
  inputDevice.getDeviceList = async () => [1]
  inputDevice.getKeyboardType = async () => 2
  hooks.events.get('change')()
  await tick()
  finish([])
  await tick()
  config.onConfigurationUpdated({ fontWeightScale: 1.45 })
  assert.deepEqual(values, [[false, 1], [true, 1], [true, 1.45]])
  config.onMemoryLevel(2)
  receiver.stop()
  config.onMemoryLevel(2)
  assert.equal(lowMemory, 1)
  assert.ok(released)
  assert.equal(hooks.events.size, 0)
})

test('触感预设、能力缓存、短振动回退、静音和转入后台', async () => {
  let silent = false
  let lookups = 0
  const played = []
  const group = { getRingerModeSync: () => silent ? 1 : 0 }
  const audio = {
    AudioRingMode: { RINGER_MODE_SILENT: 1 },
    getAudioManager: () => ({ getVolumeManager: () => ({ getVolumeGroupManagerSync: () => group }) }),
  }
  const vibrator = {
    isSupportEffect: async name => { lookups++; return !name.endsWith('.soft') },
    startVibration: async (effect, options) => played.push([options.usage, effect.effectId ?? effect.duration]),
  }
  const feedback = host('TouchFeedback', { '@kit.AudioKit': { audio }, '@kit.SensorServiceKit': { vibrator } })
  feedback.setVisible(true)
  for (const kind of [0, 1, 2, 3, 4, 2]) await feedback.play(kind)
  assert.equal(lookups, 5)
  silent = true
  await feedback.play(3)
  silent = false
  const pending = feedback.play(3)
  feedback.setVisible(false)
  await pending
  assert.deepEqual(played, [
    'haptic.effect.sharp', 7, 'haptic.effect.hard', 'haptic.notice.success', 'haptic.notice.fail', 'haptic.effect.hard',
  ].map(value => ['touch', value]))
})

test('连续改选只播放最新触感，切到后台再回来不补播旧触感', async () => {
  const played = []
  const pending = new Map()
  const vibrator = {
    isSupportEffect: name => new Promise(resolve => pending.set(name, resolve)),
    startVibration: async effect => played.push(effect.effectId ?? effect.duration),
  }
  const group = { getRingerModeSync: () => 0 }
  const audio = {
    AudioRingMode: { RINGER_MODE_SILENT: 1 },
    getAudioManager: () => ({ getVolumeManager: () => ({ getVolumeGroupManagerSync: () => group }) }),
  }
  const feedback = host('TouchFeedback', { '@kit.AudioKit': { audio }, '@kit.SensorServiceKit': { vibrator } })
  feedback.setVisible(true)
  const on = feedback.play(0)
  const off = feedback.play(1)
  pending.get('haptic.effect.soft')(true)
  await off
  pending.get('haptic.effect.sharp')(false)
  await on
  const hold = feedback.play(2)
  feedback.setVisible(false)
  feedback.setVisible(true)
  pending.get('haptic.effect.hard')(true)
  await hold
  assert.deepEqual(played, ['haptic.effect.soft'])
})

test('XComponentFrameRate 设置与恢复期望帧率，低 API 及多节点安全跳过', () => {
  function makeNode(type, id, children = []) {
    return {
      getNodeType: () => type,
      getUniqueId: () => id,
      isAttached: () => true,
      getChildrenCount: () => children.length,
      getChild: i => children[i],
    }
  }
  const calls = []
  const native = {
    setXComponentFrameRate: (node, min, max, exp) => { calls.push([node.getUniqueId(), min, max, exp]); return 0 },
  }
  const xcomp = makeNode('XComponent', 42)
  const root = makeNode('Stack', 1, [xcomp])
  const ctx = { getAttachedFrameNodeById: id => id === 'composeHostRoot' ? root : null }
  const vote = host('XComponentFrameRate', {
    '@kit.BasicServicesKit': { deviceInfo: { sdkApiVersion: 26 } },
    'libentry.so': { default: native },
  })
  vote.begin(ctx)
  assert.deepEqual(calls, [[42, 0, 120, 120]])
  vote.end(ctx)
  assert.deepEqual(calls, [[42, 0, 120, 120], [42, 0, 0, 0]])

  // 多 XComponent 节点必须放弃设置，防止误改错目标。
  const multiCalls = []
  const multiRoot = makeNode('Stack', 1, [makeNode('XComponent', 1), makeNode('XComponent', 2)])
  const multiVote = host('XComponentFrameRate', {
    '@kit.BasicServicesKit': { deviceInfo: { sdkApiVersion: 26 } },
    'libentry.so': { default: { setXComponentFrameRate: (...a) => { multiCalls.push(a); return 0 } } },
  })
  multiVote.begin({ getAttachedFrameNodeById: () => multiRoot })
  assert.deepEqual(multiCalls, [])

  // API < 12 跳过；API 17 与 26 均生效。
  const oldCalls = []
  const oldVote = host('XComponentFrameRate', {
    '@kit.BasicServicesKit': { deviceInfo: { sdkApiVersion: 11 } },
    'libentry.so': { default: { setXComponentFrameRate: (...a) => { oldCalls.push(a); return 0 } } },
  })
  oldVote.begin(ctx)
  assert.deepEqual(oldCalls, [])

  const api17Calls = []
  const api17Vote = host('XComponentFrameRate', {
    '@kit.BasicServicesKit': { deviceInfo: { sdkApiVersion: 17 } },
    'libentry.so': { default: { setXComponentFrameRate: (node, min, max, exp) => { api17Calls.push([node.getUniqueId(), min, max, exp]); return 0 } } },
  })
  api17Vote.begin(ctx)
  api17Vote.end(ctx)
  assert.deepEqual(api17Calls, [[42, 0, 120, 120], [42, 0, 0, 0]])
})
