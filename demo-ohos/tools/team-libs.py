"""从团队仓库的固定提交构建鸿蒙依赖，只发布到本工程的独立 Maven 目录。"""
import os
from pathlib import Path
import subprocess
import tempfile
import time


root = Path(__file__).resolve().parents[1]
repo = root / "build/team-maven"
konan = Path(os.environ["CPF_KOTLIN_NATIVE_HOME"]).resolve()
if not (konan / "konan").is_dir():
    raise SystemExit("CPF_KOTLIN_NATIVE_HOME 需要指向 CPF Kotlin/Native 工具链")

projects = [
    ("material-color-utilities-ohos", "3a8f0a7fe34d6e9ad4ec01e2b5ec63d7f3eadb6d",
     ["material-color-utilities"]),
    ("miuix-ohos", "92c24e224920736d0bb9805f5eb9396f57c92dc0",
     ["miuix-core", "miuix-material", "miuix-squircle", "miuix-nav"]),
]

for name, commit, modules in projects:
    print(f"{name} @ {commit}", flush=True)
    with tempfile.TemporaryDirectory(prefix="dzhz-") as folder:
        checkout = Path(folder)
        remote = f"https://github.com/xjtu-dzhz/{name}.git"
        subprocess.run(["git", "init", "-q"], cwd=checkout, check=True)
        subprocess.run(["git", "fetch", "--depth=1", "--no-tags", remote, commit], cwd=checkout, check=True)
        subprocess.run(["git", "checkout", "-q", "--detach", commit], cwd=checkout, check=True)
        project = checkout / "harmony"
        wrapper = project / ("gradlew.bat" if os.name == "nt" else "gradlew")
        cmd = [
            str(wrapper), "--no-daemon", "--console=plain", "--max-workers=2",
            "-Dorg.gradle.internal.http.socketTimeout=180000",
            "-Dorg.gradle.internal.http.connectionTimeout=120000",
            f"-Pkotlin.native.home={konan.as_posix()}", f"-Dmaven.repo.local={repo.as_posix()}",
            *(f":{module}:publishToMavenLocal" for module in modules),
        ]
        # 跨海访问 maven.eazytec-cloud.com 偶发单次超时，复用同一 checkout 与缓存有限重试。
        for attempt in range(1, 5):
            result = subprocess.run(cmd, cwd=project)
            if result.returncode == 0:
                break
            if attempt == 4:
                raise subprocess.CalledProcessError(result.returncode, cmd)
            wait = 5 * attempt
            print(f"{name} 第 {attempt}/4 次构建失败（退出码 {result.returncode}），{wait}s 后重试...", flush=True)
            time.sleep(wait)
print(repo)
