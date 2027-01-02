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
# 编译和链接分两个进程，编译占的内存先还回去，链接才够用；镜像跨海偶发超时时有限重试，复用已有缓存
run_gradle() {
    local attempt rc=0
    for attempt in 1 2 3; do
        if bash ./gradlew "${args[@]}" "$@"; then
            return 0
        fi
        rc=$?
        if [[ $attempt -lt 3 ]]; then
            echo "Gradle 任务 $* 第 $attempt/3 次失败（退出码 $rc），$((5 * attempt))s 后重试..." >&2
            sleep "$((5 * attempt))"
        fi
    done
    return "$rc"
}
compile=(":client:compileKotlin$target")
if [[ ${CI:-} == true ]]; then compile+=(":rive:compileKotlin$target"); fi
run_gradle "${compile[@]}"
run_gradle ":client:link${mode}Shared$target"
