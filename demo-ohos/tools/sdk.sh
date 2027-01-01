#!/usr/bin/env bash
# 装鸿蒙命令行工具。直接运行只安装，source 则另外设好环境变量。只支持 Linux x64。
# 改自 https://github.com/JimmyWang0417/dzhz 的 harmony/tools/sdk.sh（9b0c019，许可见 THIRD_PARTY_NOTICES.md）。
if [[ "${BASH_SOURCE[0]}" != "$0" ]]; then
    DEVECO_HOME="$(bash "${BASH_SOURCE[0]}")" || return 1
    export DEVECO_HOME
    export COMMANDLINE_TOOL_DIR="${DEVECO_HOME%/*}"
    export NODE_HOME="$DEVECO_HOME/tool/node" DEVECO_NODE_HOME="$DEVECO_HOME/tool/node"
    export OHPM_HOME="$DEVECO_HOME/ohpm"
    export HOS_SDK_HOME="$DEVECO_HOME/sdk" DEVECO_SDK_HOME="$DEVECO_HOME/sdk"
    export OHOS_SDK_HOME="$HOS_SDK_HOME/default/openharmony"
    export OHOS_NDK_HOME="$OHOS_SDK_HOME/native" HDC_HOME="$OHOS_SDK_HOME/toolchains"
    export PATH="$NODE_HOME/bin:$DEVECO_HOME/bin:$PATH"
    return 0
fi

set -euo pipefail
export LC_ALL=C
umask 022
[[ "$(uname -sm)" == "Linux x86_64" ]] || { echo "只能在 Linux x64 上打包" >&2; exit 1; }
version=26.0.1.450
base="$HOME/.cache/ohos-sdk/$version"
home="$base/command-line-tools"
mkdir -p "$base"

# 哈希按官方压缩包解开后的内容算：路径、文件内容、软链接、可执行位。
verify_tree() (
    cd "$1" || exit 1
    digest=$({
        find . -type f -print0 | sort -z | xargs -0 -r sha256sum -z
        find . -type l -printf '%p -> %l\0' | sort -z
        find . -type f -perm -100 -print0 | sort -z
    } | sha256sum)
    [[ "${digest%% *}" == 4cce0777f571e9eb3f842c3dc5f50ed48da6ca48c1c5296bea171a4e58b024e5 ]]
)

# 缓存取回来的也要核对，坏了就重新下
if [[ -d "$home" ]] && ! verify_tree "$home"; then
    echo "已有的 SDK 和官方内容不一致，重新下载" >&2
    rm -rf -- "$home"
fi
if [[ ! -d "$home" ]]; then
    stage="$(mktemp -d "$base/.install.XXXXXXXX")"
    trap 'rm -rf -- "$stage"' EXIT
    # 华为官网的下载链接会过期，用 GitHub 上的转存，解开前后各核对一次。
    url="https://github.com/ErBWs/ohos-sdk/releases/download/$version/ohos-sdk-linux-amd64.tar.gz"
    for part in aa ab; do
        curl --fail --silent --show-error --location --proto '=https' \
            --connect-timeout 30 --retry 5 --retry-all-errors --retry-max-time 900 -o "$stage/$part" "$url.$part"
    done
    (
        cd "$stage"
        sha256sum -c - >&2 <<'DIGESTS'
55a490dcdea26ad51a6cc2522bd4ab1bde6bac0bfcea61bf3f010e0368ae3806  aa
d815f5a154ffe989dc260bf6fdb4a0c26e701a81402a242834f8f3b0fa0a85f0  ab
DIGESTS
        cat aa ab | tar --no-same-owner -xzf - \
            command-line-tools/{bin,tool,hvigor,ohpm,sdk,LICENSE.txt,NOTICE.txt,version.txt}
        rm aa ab
    )
    verify_tree "$stage/command-line-tools" || { echo "SDK 和官方内容不一致，停止" >&2; exit 1; }
    mv -T "$stage/command-line-tools" "$home"
fi
printf '%s\n' "$home"
