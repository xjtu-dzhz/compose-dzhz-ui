#!/usr/bin/env bash
# 编出 libkn.so。每次都交给 Gradle 判断要不要重编，不直接用磁盘上现成的，免得装进旧界面。
set -euo pipefail
cd "$(dirname "$0")/../.."
target=OhosArm64
mode=Release
extra=()
if [[ $# == 1 && $1 == --simulator ]]; then
    target=OhosX64
    mode=Debug
    extra+=(-PohosSimulator=true)
elif [[ $# == 1 && $1 == --debug ]]; then
    target=OhosArm64
    mode=Debug
    extra+=(-PohosBuildType=debug)
elif [[ $# != 0 ]]; then
    echo "用法: $0 [--simulator|--debug]" >&2
    exit 2
fi
source demo-ohos/tools/konan.sh
if [[ -z ${ORG_GRADLE_PROJECT_teamRepository:-} && ! -d demo-ohos/build/team-maven ]]; then
    python3 demo-ohos/tools/team-libs.py
fi
args=(-p demo-ohos --console=plain "-Pkotlin.native.home=$CPF_KOTLIN_NATIVE_HOME"
    -Dorg.gradle.internal.http.socketTimeout=180000
    -Dorg.gradle.internal.http.connectionTimeout=120000)
if [[ ${CI:-} == true ]]; then args+=(--no-daemon); fi
args+=("${extra[@]}")
# 编译和链接分两个进程，编译占的内存先还回去，链接才够用
compile=(":client:compileKotlin$target")
if [[ ${CI:-} == true ]]; then compile+=(":rive:compileKotlin$target"); fi
bash ./gradlew "${args[@]}" "${compile[@]}"
bash ./gradlew "${args[@]}" ":client:link${mode}Shared$target"
