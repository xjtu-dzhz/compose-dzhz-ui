import { ArkUIViewController } from '@cpf-kmp-cmp/compose/src/main/cpp/types/libcompose_arkui_utils'
export const create: (windowId: number, hasVibrator: boolean) => ArkUIViewController
export const updateWindowMotion: (windowId: number, cornerPx: number, reduced: boolean) => void
