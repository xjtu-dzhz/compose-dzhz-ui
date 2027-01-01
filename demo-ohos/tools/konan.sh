#!/usr/bin/env bash
# 装 CPF 的 Kotlin/Native。直接运行只安装，source 则另外设好 CPF_KOTLIN_NATIVE_HOME。
# 改自 https://github.com/JimmyWang0417/dzhz 的 harmony/tools/build.sh（9b0c019，许可见 THIRD_PARTY_NOTICES.md）。
if [[ "${BASH_SOURCE[0]}" != "$0" ]]; then
    CPF_KOTLIN_NATIVE_HOME="$(bash "${BASH_SOURCE[0]}")" || return 1
    export CPF_KOTLIN_NATIVE_HOME
    return 0
fi

set -euo pipefail
version=2.4.21-0.1.0
sha=1567a545e421a84aac32104d4c4933f38583f1626350f7b0008ae133451bd716
file="kotlin-native-prebuilt-$version-linux-x86_64.tar.gz"
url="https://maven.eazytec-cloud.com/nexus/repository/maven-public/org/jetbrains/kotlin/kotlin-native-prebuilt/$version/$file"
cache="$HOME/.cache/cpf-konan"
home="$cache/kotlin-native-prebuilt-linux-x86_64-$version"
mkdir -p "$cache"

if [[ ! -x "$home/bin/konanc" ]]; then
    if ! printf '%s  %s\n' "$sha" "$cache/$file" | sha256sum -c >/dev/null 2>&1; then
        curl --fail --silent --show-error --location --proto '=https' --connect-timeout 30 \
            --retry 5 --retry-all-errors --retry-max-time 900 -o "$cache/$file.part" "$url"
        printf '%s  %s\n' "$sha" "$cache/$file.part" | sha256sum -c - >&2
        mv "$cache/$file.part" "$cache/$file"
    fi
    stage="$(mktemp -d "$cache/.install.XXXXXXXX")"
    trap 'rm -rf -- "$stage"' EXIT
    tar -xzf "$cache/$file" -C "$stage"
    test -x "$stage/${home##*/}/bin/konanc"
    rm -rf -- "$home"
    mv -T "$stage/${home##*/}" "$home"
fi
printf '%s\n' "$home"
