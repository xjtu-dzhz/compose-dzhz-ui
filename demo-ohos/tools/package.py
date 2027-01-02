"""将指定架构的 libkn、公式字体和 ArkTS 外壳打成未签名 HAP。
改自 https://github.com/JimmyWang0417/dzhz 的 harmony/tools/package.sh（9b0c019，GPL-3.0）。
"""
import argparse
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile


root = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--simulator", action="store_true", help="仅打包 x86_64 模拟器版本")
parser.add_argument("--debug", action="store_true", help="打包 ARM64 Debug 版本（PR 全链路验证用）")
args = parser.parse_args()
if args.simulator and args.debug:
    raise SystemExit("不能同时指定 --simulator 和 --debug")
if args.simulator:
    target, abi, mode = "ohosX64", "x86_64", "debug"
    output = root / "build/simulator"
elif args.debug:
    target, abi, mode = "ohosArm64", "arm64-v8a", "debug"
    output = root / "build/artifacts"
else:
    target, abi, mode = "ohosArm64", "arm64-v8a", "release"
    output = root / "build/artifacts"

native = root / "client/build/bin" / target / f"{mode}Shared"
fonts = root / "client/build/latexFonts" / target / "composeResources"
if not fonts.is_dir():
    raise SystemExit(f"缺少 {fonts}，请先为 {abi} 链接公式渲染器和字体")
for file in (native / "libkn.so", native / "libkn_api.h"):
    if not file.is_file():
        raise SystemExit(f"缺少 {file}，请先为 {abi} 编译并链接")
gradle = (root.parent / "build.gradle.kts").read_text(encoding="utf-8")
version = re.search(r'(?m)^ *version = "([^"]+)"', gradle)[1]
build = int(os.environ.get("BUILD_NUMBER", "1"))
output.mkdir(parents=True, exist_ok=True)

# Windows 上使用较短的临时目录，避免 ArkTS 缓存文件超过路径长度限制。
# 模拟器的调试配置和原生库不会写回外壳或进入发版目录。
work = None if os.name == "nt" else root / "build"
with tempfile.TemporaryDirectory(dir=work, prefix="host.") as folder:
    stage = Path(folder)
    shutil.copytree(root / "host", stage, dirs_exist_ok=True,
                    ignore=shutil.ignore_patterns("build", ".hvigor", "oh_modules", ".cxx",
                                                  "local.properties", "libs", "include", "rawfile"))
    manifest = stage / "AppScope/app.json5"
    info = json.loads(manifest.read_text(encoding="utf-8"))
    info["app"].update(versionName=version, versionCode=build)
    manifest.write_text(json.dumps(info), encoding="utf-8")
    entry = stage / "entry"
    if args.simulator:
        profile = entry / "build-profile.json5"
        config = json.loads(profile.read_text(encoding="utf-8"))
        options = config["buildOption"]
        options["externalNativeOptions"]["abiFilters"] = [abi]
        options["nativeLib"]["filter"]["excludes"] = ["**/arm64-v8a/*.so", "arm64-v8a/*.so"]
        profile.write_text(json.dumps(config), encoding="utf-8")

    main = entry / "src/main"
    raw = main / "resources/rawfile"
    libs = entry / "libs" / abi
    include = main / "cpp/include"
    for directory in (libs, include, raw / "NOTICE"):
        directory.mkdir(parents=True)
    shutil.copy2(native / "libkn.so", libs)
    shutil.copy2(native / "libkn_api.h", include)
    shutil.copytree(fonts, raw / "composeResources", dirs_exist_ok=True)
    for file in ("LICENSE", "THIRD_PARTY_NOTICES.md"):
        shutil.copy2(root.parent / file, raw / "NOTICE")
    for directory in (root.parent / "licenses", root / "notice"):
        shutil.copytree(directory, raw / "NOTICE" / directory.name)

    suffix = ".bat" if os.name == "nt" else ""
    subprocess.run(["ohpm" + suffix, "install", "--all"], cwd=stage, check=True)
    subprocess.run(["hvigorw" + suffix, "--mode", "module", "-p", "product=default", "-p", "module=entry@default",
                    "-p", f"buildMode={mode}", "clean", "assembleHap", "--no-daemon"], cwd=stage, check=True)
    hap = entry / "build/default/outputs/default/entry-default-unsigned.hap"
    check = [sys.executable, root / "tools/verify.py", hap, version, str(build)]
    if args.simulator:
        check.append("--simulator")
    subprocess.run(check, check=True)
    name = "x86_64" if args.simulator else ("arm64-debug" if args.debug else "arm64")
    destination = output / f"dzhz-ui-{version}-ohos-{name}-unsigned.hap"
    shutil.copy2(hap, destination)
    print(destination, destination.stat().st_size)
