cmake_minimum_required(VERSION 3.16)
project(dzhz_ui)
set(CMAKE_CXX_STANDARD 17)
# hvigor 传进来的，里面是各个 HAR 的查找路径
if(DEFINED PACKAGE_FIND_FILE)
    include(${PACKAGE_FIND_FILE})
endif()
set(ENTRY "${CMAKE_CURRENT_SOURCE_DIR}/../../..")
list(APPEND CMAKE_PREFIX_PATH "${ENTRY}/oh_modules/@cpf-kmp-cmp/compose")
find_package(compose REQUIRED CONFIG)
add_library(entry SHARED bridge.cpp DriverCache.cpp)
# 依赖随 HAP 安装，不写入打包机器的临时目录。
set_target_properties(entry PROPERTIES SKIP_BUILD_RPATH TRUE)
# libkn.so 和 libkn_api.h 由 tools/package.py 放进来
target_include_directories(entry PRIVATE include)
# Compose 初始化时从 libkn.so 调用 OH_ResourceManager_*。入口本身没有直接引用，
# 需要保留 librawfile 的加载依赖，否则窗口还没绘制就会在 setContext 中崩溃。
target_link_libraries(entry PRIVATE libace_napi.z.so libace_ndk.z.so libEGL.so libGLESv3.so libhilog_ndk.z.so
    -Wl,--push-state,--no-as-needed librawfile.z.so -Wl,--pop-state
    "${ENTRY}/libs/${CMAKE_OHOS_ARCH_ABI}/libkn.so" compose::skikobridge libc++_shared.so)
