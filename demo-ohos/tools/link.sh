#!/usr/bin/env bash
# 编出 libkn.so。每次都交给 Gradle 判断要不要重编，不直接用磁盘上现成的，免得装进旧界面。
set -euo pipefail
cd "$(dirname "$0")/../.."
bash demo-ohos/tools/sources.sh
source demo-ohos/tools/konan.sh
args=(-p demo-ohos --console=plain "-Pkotlin.native.home=$CPF_KOTLIN_NATIVE_HOME")
if [[ ${CI:-} == true ]]; then args+=(--no-daemon); fi
# 编译和链接分两个进程，编译占的内存先还回去，链接才够用
bash ./gradlew "${args[@]}" :client:compileKotlinOhosArm64
bash ./gradlew "${args[@]}" :client:linkReleaseSharedOhosArm64
