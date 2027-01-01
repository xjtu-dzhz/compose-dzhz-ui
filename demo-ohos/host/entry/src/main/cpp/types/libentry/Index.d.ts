import { ArkUIViewController } from '@cpf-kmp-cmp/compose/src/main/cpp/types/libcompose_arkui_utils'
export const enableDriverCache: (cacheDir: string, version: string) => void
export const create: (windowId: number, hasVibrator: boolean, play: (kind: number) => void, onFirstDraw: () => void) => ArkUIViewController
export const updateWindowMotion: (windowId: number, cornerPx: number, reduced: boolean,
  refreshRate: number, shortSideDp: number, touchExploration: boolean) => void
export const updateWindowEnvironment: (windowId: number, seed: number, left: number, top: number,
  right: number, bottom: number, pointer: boolean, weight: number) => void
export const disposeWindow: (windowId: number, destroyed: boolean) => void
export const setMemoryPressure: (low: boolean) => void
