#!/usr/bin/env bash
# 下载没有鸿蒙版的依赖的源码，核对哈希后放进 .deps。哈希对不上就停，不会拿去编。
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p .deps
while read -r name path sha; do
    [[ -z $name || $name == \#* ]] && continue
    file=.deps/$name.jar
    if [[ -f $file ]] && printf '%s  %s\n' "$sha" "$file" | sha256sum -c --status; then continue; fi
    ok=
    for base in https://repo.maven.apache.org/maven2 https://maven-central.storage-download.googleapis.com/maven2 https://repo.huaweicloud.com/repository/maven; do
        if curl -fsSL --proto '=https' --connect-timeout 20 --max-time 180 --retry 2 --retry-all-errors "$base/$path" -o "$file.part" &&
            printf '%s  %s\n' "$sha" "$file.part" | sha256sum -c --status; then mv "$file.part" "$file"; ok=1; break; fi
        echo "没取到：$base/$path" >&2
    done
    [[ -n $ok ]] || exit 1
done < sources.lock
python3 tools/icons.py
