#!/usr/bin/env bash
# 使用固定版本的 Linux SDK。在已配置 DevEco 工具链的环境中可直接运行 package.py。
set -euo pipefail
cd "$(dirname "$0")/.."
source tools/sdk.sh
python3 tools/package.py "$@"
