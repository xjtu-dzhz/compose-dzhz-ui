"""核对 ipa：架构、版本号、字体，以及界面代码真的编进去了（链接时可能被整块删掉而不报错）。用法：verify.py 文件 版本"""
import plistlib
import sys
import zipfile

path, version = sys.argv[1:]
with zipfile.ZipFile(path) as ipa:
    assert ipa.testzip() is None, "压缩包损坏"
    names = ipa.namelist()
    info_path = next(n for n in names if n.count("/") == 2 and n.endswith(".app/Info.plist"))
    info = plistlib.loads(ipa.read(info_path))
    binary = ipa.read(info_path.removesuffix("Info.plist") + info["CFBundleExecutable"])

assert info["CFBundleShortVersionString"] == version, f"版本号是 {info['CFBundleShortVersionString']}，应为 {version}"
assert binary[:8] == bytes.fromhex("cffaedfe0c000001"), "不是 arm64 程序"
assert sum(n.endswith(".ttf") for n in names) >= 20, "缺公式字体"
# 类名和界面文字在程序里存成 UTF-16
missing = [w for w in ("ShowApp", "AppSlider", "NavDisplay", "滑杆", "按钮") if w.encode("utf-16-le") not in binary]
assert not missing, f"程序里没有这些内容，界面代码没编进去：{missing}"
print(f"{path}：{len(binary) >> 20} MB，{version}（{info['CFBundleVersion']}），内容齐全")
