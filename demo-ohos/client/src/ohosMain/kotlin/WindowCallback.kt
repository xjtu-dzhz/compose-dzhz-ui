@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package io.github.dzhz.ui.demo

import kotlinx.cinterop.*
import platform.ArkTS.ArkTS_Napi_NativeModule.*

// 触觉与首绘各持有一份独立引用。ArkTS 回调仅由 Compose 所在的 UI 线程调用，窗口离开时释放对回调的引用。
internal class WindowCallback(private val env: napi_env, action: napi_value) {
    private var ref: napi_ref? = memScoped {
        val result = alloc<napi_refVar>()
        if (napi_create_reference(env, action, 1u, result.ptr) == napi_ok) result.value else null
    }

    fun close() {
        ref?.let { napi_delete_reference(env, it) }
        ref = null
    }

    fun call(kind: Int? = null): Boolean {
        val callback = ref ?: return false
        return memScoped {
            val scope = alloc<napi_handle_scopeVar>()
            if (napi_open_handle_scope(env, scope.ptr) != napi_ok) return false
            defer { napi_close_handle_scope(env, scope.value) }
            val fn = alloc<napi_valueVar>()
            val receiver = alloc<napi_valueVar>()
            val arg = alloc<napi_valueVar>()
            napi_get_reference_value(env, callback, fn.ptr) == napi_ok &&
                napi_get_undefined(env, receiver.ptr) == napi_ok &&
                (kind == null || napi_create_int32(env, kind, arg.ptr) == napi_ok) &&
                napi_call_function(env, receiver.value, fn.value, if (kind == null) 0uL else 1uL,
                    if (kind == null) null else arg.ptr, null) == napi_ok
        }
    }
}
