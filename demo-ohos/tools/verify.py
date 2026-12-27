"""检查打好的 HAP：版本、动态库架构、ArkTS 字节码、Compose 资源。用法：verify.py 包 版本名 版本号
改自 https://github.com/JimmyWang0417/dzhz 的 harmony/tools/verify.py（9b0c019，GPL-3.0）。"""
import hashlib
import json
import sys
import zipfile

LIBS = "libs/arm64-v8a/"
FONTS = "resources/rawfile/composeResources/com.hrm.latex.fonts.katex.resources/font/"


def check(ok, message):
    if not ok:
        raise SystemExit(f"HAP 不对：{message}")


path, version, build = sys.argv[1], sys.argv[2], int(sys.argv[3])
with zipfile.ZipFile(path) as hap:
    names = hap.namelist()
    check(hap.testzip() is None and len(names) == len(set(names)), "压缩包损坏或有重复文件")

    info = json.loads(hap.read("module.json"))
    app, module = info["app"], info["module"]
    check(app["bundleName"] == "io.github.dzhz.ui.demo" and module["mainElement"] == "EntryAbility", "包名或入口")
    check((app["versionName"], app["versionCode"]) == (version, build), f"版本是 {app['versionName']} ({app['versionCode']})")
    permissions = [item["name"] for item in module.get("requestPermissions", [])]
    check(permissions == ["ohos.permission.VIBRATE"], f"只应申请振动权限，实际为 {permissions}")

    libs = [name for name in names if name.endswith(".so")]
    for name in ("libkn.so", "libentry.so", "libskikobridge.so", "libc++_shared.so"):
        check(LIBS + name in libs, f"缺 {name}")
    for name in libs:
        with hap.open(name) as file:
            head = file.read(20)
        # ELF64、小端、e_machine 0xB7 是 AArch64
        check(name.startswith(LIBS) and head[:6] == b"\x7fELF\x02\x01" and head[18:20] == b"\xb7\x00", f"{name} 不是 ARM64")

    check("ets/modules.abc" in names and hap.read("ets/modules.abc")[:5] == b"PANDA", "没有 ArkTS 字节码")
    check("resources.index" in names, "没有资源索引")

    fonts = sorted(name for name in names if name.startswith(FONTS) and name.endswith(".ttf"))
    digest = hashlib.sha256()
    for name in fonts:
        digest.update(name.removeprefix("resources/rawfile/").encode() + hashlib.sha256(hap.read(name)).digest())
    check(len(fonts) == 20 and digest.hexdigest() == "f7e0a30952a60796da1d98cfdb8643be7980a66784a1db4ac6488234f0f90faf",
          f"公式字体不全或内容不同，找到 {len(fonts)} 个")
print(f"HAP 检查通过：{version} ({build})，{len(libs)} 个动态库")
