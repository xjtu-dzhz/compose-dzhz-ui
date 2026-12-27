// 必须最先包含：里面有叫 EOF、HUGE 的枚举，放在系统头文件后面会被宏替换掉。
#include "libkn_api.h"
#include <napi/native_api.h>

namespace {
napi_value create(napi_env env, napi_callback_info info) {
    size_t count = 2;
    napi_value args[2];
    int32_t windowId;
    bool hasVibrator;
    if (napi_get_cb_info(env, info, &count, args, nullptr, nullptr) != napi_ok || count != 2 ||
        napi_get_value_int32(env, args[0], &windowId) != napi_ok ||
        napi_get_value_bool(env, args[1], &hasVibrator) != napi_ok) {
        napi_throw_type_error(env, nullptr, "Expected a window ID and vibrator availability");
        return nullptr;
    }
    return reinterpret_cast<napi_value>(MainArkUIViewController(env, windowId, hasVibrator));
}

napi_value updateWindowMotion(napi_env env, napi_callback_info info) {
    size_t count = 3;
    napi_value args[3];
    int32_t windowId;
    double cornerPx;
    bool reduced;
    if (napi_get_cb_info(env, info, &count, args, nullptr, nullptr) != napi_ok || count != 3 ||
        napi_get_value_int32(env, args[0], &windowId) != napi_ok ||
        napi_get_value_double(env, args[1], &cornerPx) != napi_ok ||
        napi_get_value_bool(env, args[2], &reduced) != napi_ok) {
        napi_throw_type_error(env, nullptr, "Expected a window ID, corner radius and reduced motion flag");
        return nullptr;
    }
    UpdateWindowMotion(windowId, static_cast<float>(cornerPx), reduced);
    napi_value result;
    napi_get_undefined(env, &result);
    return result;
}

napi_value init(napi_env env, napi_value exports) {
    androidx_compose_ui_arkui_init(env, exports);
    napi_property_descriptor methods[] = {
        {"create", nullptr, create, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"updateWindowMotion", nullptr, updateWindowMotion, nullptr, nullptr, nullptr, napi_default, nullptr},
    };
    napi_define_properties(env, exports, sizeof(methods) / sizeof(methods[0]), methods);
    return exports;
}

napi_module entry = {1, 0, nullptr, init, "entry", nullptr, {nullptr}};
}

extern "C" __attribute__((constructor)) void registerModule() { napi_module_register(&entry); }
