"""把演示里用到的汉字从 Noto Sans SC（OFL-1.1）里挑出来，做成一个小字体，跟网页一起带上。
浏览器里没有自带中文，不带的话刚打开几秒全是方框。演示里加了新字后重跑：python tools/demo-font.py [NotoSansSC-VF.ttf 的位置]
"""
import glob, os, sys
from fontTools import subset
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
source = sys.argv[1] if len(sys.argv) > 1 else "C:/Windows/Fonts/NotoSansSC-VF.ttf"
used = set("，。、：；？！“”‘’（）《》—…·・「」￥→←↑↓✓×")
for folder in ("demo", "demo-lite", "ui", "markdown"):
    for f in glob.glob(f"{ROOT}/{folder}/src/**/*.kt", recursive=True):
        if "Test" in f: continue
        for line in open(f, encoding="utf-8"):
            if line.lstrip().startswith(("//", "*", "/*", "import")): continue
            used |= {c for c in line if ord(c) > 0x2000 and not 0xD800 <= ord(c) <= 0xDFFF}
font = instancer.instantiateVariableFont(TTFont(source), {"wght": 420})
options = subset.Options(layout_features=["*"], notdef_outline=True, name_IDs=["*"])
cut = subset.Subsetter(options)
cut.populate(text="".join(sorted(used)))
cut.subset(font)
out = f"{ROOT}/demo/src/wasmJsMain/resources/demo-sc.ttf"
font.save(out)
print(len(used), "个字", os.path.getsize(out) // 1024, "KB")
