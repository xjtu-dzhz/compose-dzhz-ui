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
add_library(entry SHARED bridge.cpp)
# libkn.so 和 libkn_api.h 由 tools/package.sh 放进来
target_include_directories(entry PRIVATE include)
target_link_libraries(entry PRIVATE libace_napi.z.so
    "${ENTRY}/libs/arm64-v8a/libkn.so" compose::skikobridge libc++_shared.so)
