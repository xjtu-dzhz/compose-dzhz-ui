#!/usr/bin/env bash
# 从头打一个未签名 HAP，放在 demo-ohos/build/artifacts。需要 Linux x64 和 JDK 21。
set -euo pipefail
cd "$(dirname "$0")"
bash link.sh
bash package.sh
