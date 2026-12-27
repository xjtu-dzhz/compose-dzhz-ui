#!/usr/bin/env bash
# 默认打 ARM64 真机包，传 --simulator 打 x86_64 模拟器包。需要 Linux x64 和 JDK 21。
set -euo pipefail
cd "$(dirname "$0")"
bash link.sh "$@"
bash package.sh "$@"
