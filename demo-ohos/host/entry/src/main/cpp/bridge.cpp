// 必须最先包含：里面有叫 EOF、HUGE 的枚举，放在系统头文件后面会被宏替换掉。
#include "libkn_api.h"
#include <napi/native_api.h>
#include <string>

void StartDriverCache(std::string dir, std::string version) noexcept;
void TrimDriverCache(bool low);
void ReportDriverCache();

namespace {
napi_value enableDriverCache(napi_env env, napi_callback_info info) {
    size_t count = 2;
    napi_value args[2];
    char dir[1024], version[512];
    size_t dirSize, versionSize;
    if (napi_get_cb_info(env, info, &count, args, nullptr, nullptr) == napi_ok && count == 2 &&
        napi_get_value_string_utf8(env, args[0], dir, sizeof(dir), &dirSize) == napi_ok && dirSize < sizeof(dir) - 1 &&
        napi_get_value_string_utf8(env, args[1], version, sizeof(version), &versionSize) == napi_ok &&
        versionSize < sizeof(version) - 1) {
        StartDriverCache(dir, version);
    }
    return nullptr;
}

napi_value create(napi_env env, napi_callback_info info) {
    size_t count = 4;
    napi_value args[4];
    napi_valuetype type;
    int32_t windowId;
    bool hasVibrator;
    if (napi_get_cb_info(env, info, &count, args, nullptr, nullptr) != napi_ok || count != 4 ||
        napi_typeof(env, args[3], &type) != napi_ok || type != napi_function ||
        napi_typeof(env, args[2], &type) != napi_ok || type != napi_function ||
        napi_get_value_int32(env, args[0], &windowId) != napi_ok ||
        napi_get_value_bool(env, args[1], &hasVibrator) != napi_ok) {
        napi_throw_type_error(env, nullptr, "Expected a window ID, vibrator availability and touch and first draw callbacks");
        return nullptr;
    }
    return reinterpret_cast<napi_value>(MainArkUIViewController(env, windowId, hasVibrator, args[2], args[3]));
}

napi_value updateWindowEnvironment(napi_env env, napi_callback_info info) {
    size_t count = 8;
    napi_value args[8];
    int32_t id, left, top, right, bottom;
    uint32_t seed;
    bool pointer;
    double weight;
    if (napi_get_cb_info(env, info, &count, args, nullptr, nullptr) != napi_ok || count != 8 ||
        napi_get_value_int32(env, args[0], &id) != napi_ok ||
        napi_get_value_uint32(env, args[1], &seed) != napi_ok ||
        napi_get_value_int32(env, args[2], &left) != napi_ok ||
        napi_get_value_int32(env, args[3], &top) != napi_ok ||
        napi_get_value_int32(env, args[4], &right) != napi_ok ||
        napi_get_value_int32(env, args[5], &bottom) != napi_ok ||
        napi_get_value_bool(env, args[6], &pointer) != napi_ok ||
        napi_get_value_double(env, args[7], &weight) != napi_ok) {
        napi_throw_type_error(env, nullptr, "Invalid window environment");
        return nullptr;
    }
    UpdateWindowEnvironment(id, static_cast<int32_t>(seed), left, top, right, bottom, pointer, static_cast<float>(weight));
    return nullptr;
}

napi_value disposeWindow(napi_env env, napi_callback_info info) {
    size_t count = 2;
    napi_value args[2];
    int32_t id;
    bool destroyed;
    if (napi_get_cb_info(env, info, &count, args, nullptr, nullptr) == napi_ok && count == 2 &&
        napi_get_value_int32(env, args[0], &id) == napi_ok &&
        napi_get_value_bool(env, args[1], &destroyed) == napi_ok) {
        ReportDriverCache();
        DisposeHostWindow(id, destroyed);
    }
    return nullptr;
}

napi_value setMemoryPressure(napi_env env, napi_callback_info info) {
    size_t count = 1;
    napi_value arg;
    bool low;
    if (napi_get_cb_info(env, info, &count, &arg, nullptr, nullptr) == napi_ok && count == 1 &&
        napi_get_value_bool(env, arg, &low) == napi_ok) {
        TrimDriverCache(low);
        SetHostMemoryPressure(low);
    }
    return nullptr;
}

napi_value updateWindowMotion(napi_env env, napi_callback_info info) {
    size_t count = 6;
    napi_value args[6];
    int32_t windowId;
    double cornerPx;
    bool reduced;
    double refreshRate, shortSideDp;
    bool touchExploration;
    if (napi_get_cb_info(env, info, &count, args, nullptr, nullptr) != napi_ok || count != 6 ||
        napi_get_value_int32(env, args[0], &windowId) != napi_ok ||
        napi_get_value_double(env, args[1], &cornerPx) != napi_ok ||
        napi_get_value_bool(env, args[2], &reduced) != napi_ok ||
        napi_get_value_double(env, args[3], &refreshRate) != napi_ok ||
        napi_get_value_double(env, args[4], &shortSideDp) != napi_ok ||
        napi_get_value_bool(env, args[5], &touchExploration) != napi_ok) {
        napi_throw_type_error(env, nullptr, "Invalid window metrics or accessibility flags");
        return nullptr;
    }
    UpdateWindowMotion(windowId, static_cast<float>(cornerPx), reduced,
        static_cast<float>(refreshRate), static_cast<float>(shortSideDp), touchExploration);
    napi_value result;
    napi_get_undefined(env, &result);
    return result;
}

napi_value init(napi_env env, napi_value exports) {
    androidx_compose_ui_arkui_init(env, exports);
    napi_property_descriptor methods[] = {
        {"enableDriverCache", nullptr, enableDriverCache, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"create", nullptr, create, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"updateWindowMotion", nullptr, updateWindowMotion, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"updateWindowEnvironment", nullptr, updateWindowEnvironment, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"disposeWindow", nullptr, disposeWindow, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"setMemoryPressure", nullptr, setMemoryPressure, nullptr, nullptr, nullptr, napi_default, nullptr},
    };
    napi_define_properties(env, exports, sizeof(methods) / sizeof(methods[0]), methods);
    return exports;
}

napi_module entry = {1, 0, nullptr, init, "entry", nullptr, {nullptr}};
}

extern "C" __attribute__((constructor)) void registerModule() { napi_module_register(&entry); }
