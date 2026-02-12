#!/usr/bin/env bash
set -euo pipefail

# 1. 参数校验
if [ $# -lt 1 ]; then
    echo "用法: $0 <out目录路径> [目标libs目录]"
    echo "示例: $0 out/arm"
    echo "示例: $0 /path/to/src/out/arm ~/awChromium/aw_chromium/libs"
    exit 1
fi

# 去掉传入路径末尾可能存在的斜杠
OUT_DIR="${1%/}"
OBJ_DIR="$OUT_DIR/obj"
DEST_DIR="${2:-$HOME/awChromium/aw_chromium/libs}"

if [ ! -d "$OBJ_DIR" ]; then
    echo "错误: 找不到目录 '$OBJ_DIR'，请确认传入的路径是否正确。"
    exit 1
fi

# 2. 清理并重建目标目录（防止旧的带层级文件残留）
rm -rf "$DEST_DIR"
mkdir -p "$DEST_DIR"

echo "正在从 $OBJ_DIR 提取 JAR 到 $DEST_DIR ..."

# 3. 递归查找并剥离 obj/ 前缀平铺拷贝
find "$OBJ_DIR" -type f \( -name "*.javac.jar" -o -name "*.rewritten.jar" \) -exec bash -c '
  obj_prefix="$1/"
  dest="$2"
  shift 2
  for f; do
    rel_path="${f#"$obj_prefix"}"
    cp "$f" "$dest/${rel_path//\//_}"
  done
' _ "$OBJ_DIR" "$DEST_DIR" {} +

COUNT=$(find "$DEST_DIR" -maxdepth 1 -type f -name "*.jar" | wc -l)
echo "完成！共成功拷贝 $COUNT 个 JAR 文件到 $DEST_DIR"

