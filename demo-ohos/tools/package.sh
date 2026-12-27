#!/usr/bin/env bash
# 把 libkn.so、公式字体和外壳打成未签名的 HAP。先跑 link.sh。
# 改自 https://github.com/JimmyWang0417/dzhz 的 harmony/tools/package.sh（9b0c019，GPL-3.0）。
set -euo pipefail
cd "$(dirname "$0")/.."
root="$PWD"
native=client/build/bin/ohosArm64/releaseShared
fonts=.deps/katex-fonts.jar
for file in "$native/libkn.so" "$native/libkn_api.h" "$fonts"; do
    [[ -f $file ]] || { echo "缺 $file，先跑 tools/link.sh" >&2; exit 1; }
done
version=$(sed -n 's/^ *version = "\(.*\)".*/\1/p' ../build.gradle.kts | head -1)
[[ -n $version ]] || { echo "build.gradle.kts 里没读到版本号" >&2; exit 1; }
build=${BUILD_NUMBER:-1}
source tools/sdk.sh

# 每次在新目录里打，外壳源码不被改动，也不会混进上次的产物
mkdir -p build/artifacts
stage="$(mktemp -d "$root/build/host.XXXXXXXX")"
trap 'rm -rf -- "$stage"' EXIT
python3 - "$stage" "$version" "$build" <<'PY'
import json, pathlib, shutil, sys
stage, version, build = pathlib.Path(sys.argv[1]), sys.argv[2], int(sys.argv[3])
shutil.copytree("host", stage, dirs_exist_ok=True,
    ignore=shutil.ignore_patterns("build", ".hvigor", "oh_modules", ".cxx", "local.properties", "libs", "include", "rawfile"))
file = stage / "AppScope/app.json5"
info = json.loads(file.read_text(encoding="utf-8"))
info["app"].update(versionName=version, versionCode=build)
file.write_text(json.dumps(info), encoding="utf-8")
PY
main="$stage/entry/src/main"
raw="$main/resources/rawfile"
mkdir -p "$stage/entry/libs/arm64-v8a" "$main/cpp/include" "$raw/NOTICE"
cp "$native/libkn.so" "$stage/entry/libs/arm64-v8a/"
cp "$native/libkn_api.h" "$main/cpp/include/"
# Compose 从 rawfile/composeResources/<包名>/ 读资源；库自己没有，只有公式字体
unzip -q "$fonts" 'composeResources/com.hrm.latex.fonts.katex.resources/font/*.ttf' -d "$raw"
cp -R ../LICENSE ../THIRD_PARTY_NOTICES.md ../licenses notice "$raw/NOTICE/"

cd "$stage"
ohpm install --all
hvigorw --mode module -p product=default -p module=entry@default -p buildMode=release clean assembleHap --no-daemon
hap="$root/build/artifacts/dzhz-ui-$version-ohos-arm64-unsigned.hap"
rm -f -- "$root"/build/artifacts/*.hap
python3 "$root/tools/verify.py" entry/build/default/outputs/default/entry-default-unsigned.hap "$version" "$build"
cp entry/build/default/outputs/default/entry-default-unsigned.hap "$hap"
ls -l "$hap"
