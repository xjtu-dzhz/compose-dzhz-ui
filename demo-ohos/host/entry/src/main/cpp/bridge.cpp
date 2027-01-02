// 必须最先包含：里面有叫 EOF、HUGE 的枚举，放在系统头文件后面会被宏替换掉。
#include "libkn_api.h"
#include <arkui/native_node_napi.h>
#include <ace/xcomponent/native_interface_xcomponent.h>
#include <dlfcn.h>
#define LOG_DOMAIN 0x0000
#define LOG_TAG "UiPrograms"
#include <hilog/log.h>
#include <napi/native_api.h>
#include <string.h>
#include <string>
#include <vector>

void StartDriverCache(std::string dir, std::string version) noexcept;
void TrimDriverCache(bool low);
void ReportDriverCache();
void ProbeGlesCapabilities() noexcept;

namespace {
struct XComponentEntry {
    napi_env env = nullptr;
    napi_ref weakRef = nullptr;
    OH_NativeXComponent* ptr = nullptr;
    std::string id;
};

std::vector<XComponentEntry> g_xcomponents;

void recordNativeXComponent(napi_env env, napi_value exports) {
    bool hasProp = false;
    if (napi_has_named_property(env, exports, OH_NATIVE_XCOMPONENT_OBJ, &hasProp) != napi_ok || !hasProp) {
        return;
    }
    napi_value exportObj = nullptr;
    if (napi_get_named_property(env, exports, OH_NATIVE_XCOMPONENT_OBJ, &exportObj) != napi_ok || !exportObj) {
        return;
    }
    OH_NativeXComponent* xc = nullptr;
    if (napi_unwrap(env, exportObj, reinterpret_cast<void**>(&xc)) != napi_ok || !xc) {
        return;
    }
    char idBuf[OH_XCOMPONENT_ID_LEN_MAX + 1] = {};
    uint64_t idSize = sizeof(idBuf);
    std::string id;
    if (OH_NativeXComponent_GetXComponentId(xc, idBuf, &idSize) == OH_NATIVEXCOMPONENT_RESULT_SUCCESS) {
        id.assign(idBuf, strnlen(idBuf, sizeof(idBuf) - 1));
    }
    napi_ref weakRef = nullptr;
    napi_create_reference(env, exportObj, 0, &weakRef);
    for (auto& entry : g_xcomponents) {
        if (entry.env == env && entry.id == id) {
            if (entry.weakRef) napi_delete_reference(env, entry.weakRef);
            entry.weakRef = weakRef;
            entry.ptr = xc;
            return;
        }
    }
    g_xcomponents.push_back(XComponentEntry{env, weakRef, xc, std::move(id)});
}

void releaseNativeXComponents(napi_env env) {
    for (auto it = g_xcomponents.begin(); it != g_xcomponents.end();) {
        if (it->env == env) {
            if (it->weakRef) napi_delete_reference(env, it->weakRef);
            it = g_xcomponents.erase(it);
        } else {
            ++it;
        }
    }
}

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
        releaseNativeXComponents(env);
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

napi_value setXComponentFrameRate(napi_env env, napi_callback_info info) {
    auto out = [env](int32_t value) {
        napi_value res = nullptr;
        napi_create_int32(env, value, &res);
        return res;
    };
    size_t count = 4;
    napi_value args[4]{};
    int32_t minFps = 0, maxFps = 0, expectedFps = 0;
    if (napi_get_cb_info(env, info, &count, args, nullptr, nullptr) != napi_ok || count != 4 ||
        napi_get_value_int32(env, args[1], &minFps) != napi_ok ||
        napi_get_value_int32(env, args[2], &maxFps) != napi_ok ||
        napi_get_value_int32(env, args[3], &expectedFps) != napi_ok) {
        return out(-1);
    }
    if (minFps < 0 || maxFps < minFps || expectedFps < minFps || expectedFps > maxFps) {
        return out(-2);
    }
    ArkUI_NodeHandle node = nullptr;
    int32_t rc = OH_ArkUI_GetNodeHandleFromNapiValue(env, args[0], &node);
    if (rc != 0 || !node) return out(-10000 - rc);

    // 兼容 API 17：仅直接链接 API 11/12 符号，不强绑定 API 20 的 OH_ArkUI_XComponent_SetExpectedFrameRateRange。
    OH_NativeXComponent_ExpectedRateRange range{minFps, maxFps, expectedFps};
    int32_t path = 0;
    int32_t result = -20001;
    std::string idStr;

    // path 1: C-API 节点直接映射为 OH_NativeXComponent*
    if (OH_NativeXComponent* xc = OH_NativeXComponent_GetNativeXComponent(node)) {
        path = 1;
        char idBuf[OH_XCOMPONENT_ID_LEN_MAX + 1] = {};
        uint64_t idSize = sizeof(idBuf);
        if (OH_NativeXComponent_GetXComponentId(xc, idBuf, &idSize) == OH_NATIVEXCOMPONENT_RESULT_SUCCESS) {
            idStr.assign(idBuf, strnlen(idBuf, sizeof(idBuf) - 1));
        }
        result = OH_NativeXComponent_SetExpectedFrameRateRange(xc, &range);
    } else {
        // 仅当当前 env 下恰好记录了一个 OH_NativeXComponent 时才使用，避免多节点误设。
        XComponentEntry* unique = nullptr;
        size_t matches = 0;
        for (auto& entry : g_xcomponents) {
            if (entry.env == env) {
                unique = &entry;
                ++matches;
            }
        }
        if (matches == 1 && unique) {
            idStr = unique->id;
            OH_NativeXComponent* xc = nullptr;
            if (unique->weakRef) {
                napi_value obj = nullptr;
                if (napi_get_reference_value(env, unique->weakRef, &obj) == napi_ok && obj) {
                    OH_NativeXComponent* unwrapped = nullptr;
                    if (napi_unwrap(env, obj, reinterpret_cast<void**>(&unwrapped)) == napi_ok && unwrapped) {
                        xc = unwrapped;
                        path = 2;
                    }
                }
            }
            if (!xc && unique->ptr) {
                xc = unique->ptr;
                path = 3;
            }
            if (xc) {
                result = OH_NativeXComponent_SetExpectedFrameRateRange(xc, &range);
            }
        }
    }
    if (path == 0) {
        // path 4: API 20+ 符号动态兜底，避免低 API 机型 dlopen 失败。
        using SetRangeFn = int32_t (*)(ArkUI_NodeHandle, OH_NativeXComponent_ExpectedRateRange);
        auto fn = reinterpret_cast<SetRangeFn>(dlsym(RTLD_DEFAULT, "OH_ArkUI_XComponent_SetExpectedFrameRateRange"));
        if (fn) {
            path = 4;
            result = fn(node, range);
        }
    }
    OH_LOG_INFO(LOG_APP,
        "xcomp rate path=%{public}d id=%{public}s range=%{public}d/%{public}d/%{public}d rc=%{public}d",
        path, idStr.c_str(), minFps, maxFps, expectedFps, result);
    return out(result);
}

napi_value setLaunchCold(napi_env env, napi_callback_info info) {
    size_t count = 2;
    napi_value args[2]{};
    int32_t windowId = -1;
    bool cold = false;
    if (napi_get_cb_info(env, info, &count, args, nullptr, nullptr) == napi_ok && count == 2 &&
        napi_get_value_int32(env, args[0], &windowId) == napi_ok &&
        napi_get_value_bool(env, args[1], &cold) == napi_ok) {
        SetWindowColdLaunch(windowId, cold);
    }
    return nullptr;
}

napi_value isXComponentFrameRateEnabled(napi_env env, napi_callback_info info) {
    napi_value res = nullptr;
    napi_get_boolean(env, IsXComponentFrameRateEnabled(), &res);
    return res;
}

napi_value getColdLaunchHoldMs(napi_env env, napi_callback_info info) {
    napi_value res = nullptr;
    napi_create_int32(env, ColdLaunchHoldMs(), &res);
    return res;
}

napi_value probeGlesCapabilities(napi_env env, napi_callback_info info) {
    ProbeGlesCapabilities();
    OH_LOG_INFO(LOG_APP, "predraw mode_hold=%{public}d actualHoldMs=%{public}d steps=%{public}d",
        ColdLaunchHoldMs(), ColdHoldActualMs(), PreDrawCompletedSteps());
    return nullptr;
}

napi_value init(napi_env env, napi_value exports) {
    androidx_compose_ui_arkui_init(env, exports);
    // 只读记录 CPF 声明式 XComponent 导出的 OH_NativeXComponent，不注册回调、不干扰渲染路径。
    recordNativeXComponent(env, exports);
    napi_property_descriptor methods[] = {
        {"enableDriverCache", nullptr, enableDriverCache, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"create", nullptr, create, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"updateWindowMotion", nullptr, updateWindowMotion, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"updateWindowEnvironment", nullptr, updateWindowEnvironment, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"disposeWindow", nullptr, disposeWindow, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"setMemoryPressure", nullptr, setMemoryPressure, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"setXComponentFrameRate", nullptr, setXComponentFrameRate, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"setLaunchCold", nullptr, setLaunchCold, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"isXComponentFrameRateEnabled", nullptr, isXComponentFrameRateEnabled, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"getColdLaunchHoldMs", nullptr, getColdLaunchHoldMs, nullptr, nullptr, nullptr, napi_default, nullptr},
        {"probeGlesCapabilities", nullptr, probeGlesCapabilities, nullptr, nullptr, nullptr, napi_default, nullptr},
    };
    napi_define_properties(env, exports, sizeof(methods) / sizeof(methods[0]), methods);
    return exports;
}

napi_module entry = {1, 0, nullptr, init, "entry", nullptr, {nullptr}};
}

extern "C" __attribute__((constructor)) void registerModule() { napi_module_register(&entry); }
