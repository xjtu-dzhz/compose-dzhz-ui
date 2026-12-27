"""演示用到的 Material 图标，从源码包里挑出来编。整包有一万多个，全编要很久。"""
import re
import shutil
import zipfile
from pathlib import Path

out = Path(".deps/icons/androidx/compose/material/icons")
shutil.rmtree(".deps/icons", ignore_errors=True)
used = {"Icons.kt"}
for module in ("ui", "markdown", "demo"):
    for file in Path("..", module, "src/commonMain").rglob("*.kt"):
        text = file.read_text(encoding="utf-8")
        used |= {name.replace(".", "/") + ".kt" for name in re.findall(r"import androidx\.compose\.material\.icons\.([\w.]+\w)", text)}
        for auto, style, name in re.findall(r"Icons\.(AutoMirrored\.)?(Default|Filled|Outlined|Rounded|Sharp|TwoTone)\.(\w+)", text):
            used.add(("automirrored/" if auto else "") + ("filled" if style == "Default" else style.lower()) + f"/{name}.kt")
prefix = "commonMain/androidx/compose/material/icons/"
found = set()
for jar in ("icons-core", "icons-extended"):
    with zipfile.ZipFile(f".deps/{jar}.jar") as z:
        for name in z.namelist():
            if name.startswith(prefix) and name.removeprefix(prefix) in used:
                file = out / name.removeprefix(prefix)
                file.parent.mkdir(parents=True, exist_ok=True)
                file.write_bytes(z.read(name))
                found.add(name.removeprefix(prefix))
missing = used - found
if missing:
    raise SystemExit(f"源码包里没有这些图标：{sorted(missing)}")
print(f"{len(found)} 个图标")
