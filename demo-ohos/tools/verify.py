"""检查打好的 HAP：版本、动态库架构、ArkTS 字节码、Compose 资源。用法：verify.py 包 版本名 版本号
改自 https://github.com/JimmyWang0417/dzhz 的 harmony/tools/verify.py（9b0c019，许可见 THIRD_PARTY_NOTICES.md）。"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import zipfile

FONTS = "resources/rawfile/composeResources/latex.latex_renderer.generated.resources/font/"


def check(ok, message):
    if not ok:
        raise SystemExit(f"HAP 不对：{message}")


parser = argparse.ArgumentParser()
parser.add_argument("path")
parser.add_argument("version")
parser.add_argument("build", type=int)
parser.add_argument("--simulator", action="store_true")
args = parser.parse_args()
abi, machine = ("x86_64", 62) if args.simulator else ("arm64-v8a", 183)
LIBS = f"libs/{abi}/"
with zipfile.ZipFile(args.path) as hap:
    names = hap.namelist()
    check(hap.testzip() is None and len(names) == len(set(names)), "压缩包损坏或有重复文件")

    info = json.loads(hap.read("module.json"))
    app, module = info["app"], info["module"]
    check(app["bundleName"] == "io.github.dzhz.ui.demo" and module["mainElement"] == "EntryAbility", "包名或入口")
    check((app["versionName"], app["versionCode"]) == (args.version, args.build), f"版本是 {app['versionName']} ({app['versionCode']})")
    permissions = [item["name"] for item in module.get("requestPermissions", [])]
    check(permissions == ["ohos.permission.VIBRATE"], f"只应申请振动权限，实际为 {permissions}")

    libs = [name for name in names if name.endswith(".so")]
    for name in ("libkn.so", "libentry.so", "libskikobridge.so", "libc++_shared.so"):
        check(LIBS + name in libs, f"缺 {name}")
    for name in libs:
        with hap.open(name) as file:
            head = file.read(20)
        # 目录和 ELF 头必须同时匹配目标架构。
        check(name.startswith(LIBS) and head[:6] == b"\x7fELF\x02\x01"
              and int.from_bytes(head[18:20], "little") == machine, f"{name} 架构应为 {abi}")

    # Kotlin/Native 在 Compose 创建窗口时才调用系统资源接口，漏链也能打出 HAP。
    sdk = os.environ.get("OHOS_SDK_HOME")
    readelf = shutil.which("llvm-readelf", path=str(Path(sdk) / "native/llvm/bin") if sdk else None)
    check(readelf, "请设置 OHOS_SDK_HOME 或将 llvm-readelf 加入 PATH")
    entry = hap.read(LIBS + "libentry.so")
    dynamic = subprocess.check_output([readelf, "-d", "-"], input=entry)
    needed = [line for line in dynamic.splitlines() if b"(NEEDED)" in line]
    check(any(b"[librawfile.z.so]" in line for line in needed), "libentry.so 缺少 librawfile.z.so 依赖")

    check("ets/modules.abc" in names and hap.read("ets/modules.abc")[:5] == b"PANDA", "没有 ArkTS 字节码")
    check("resources.index" in names, "没有资源索引")

    # CPF LaTeX 1.4.7 包含 20 个 KaTeX 字体和默认的 Latin Modern Math。
    fonts = sorted(name for name in names if name.startswith(FONTS) and name.endswith((".ttf", ".otf")))
    digest = hashlib.sha256()
    for name in fonts:
        digest.update(name.removeprefix("resources/rawfile/").encode() + hashlib.sha256(hap.read(name)).digest())
    check(len(fonts) == 21 and digest.hexdigest() == "009d2cea59e461d2599938473a6bc99e9e40846013da2c07b894ba48a863bbd2",
          f"公式字体不全或内容不同，找到 {len(fonts)} 个")
print(f"HAP 检查通过：{args.version} ({args.build})，{abi}，{len(libs)} 个动态库")
