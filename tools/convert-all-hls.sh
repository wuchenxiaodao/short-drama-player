#!/bin/bash
# 批量将 videos/ 目录下的 MP4 转为 HLS
# 用法: ./convert-all-hls.sh [videos-dir] [hls-output-dir]
set -e

VIDEOS_DIR="${1:-./videos}"
HLS_DIR="${2:-./hls}"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

if [ ! -d "$VIDEOS_DIR" ]; then
  echo "❌ 视频目录不存在: $VIDEOS_DIR"
  exit 1
fi

echo "📂 视频源: $VIDEOS_DIR"
echo "📂 HLS输出: $HLS_DIR"
echo ""

for drama_dir in "$VIDEOS_DIR"/*/; do
  [ -d "$drama_dir" ] || continue
  drama_name=$(basename "$drama_dir")
  for mp4_file in "$drama_dir"*.mp4; do
    [ -f "$mp4_file" ] || continue
    ep_name=$(basename "$mp4_file" .mp4)
    out_dir="$HLS_DIR/$drama_name/$ep_name"
    if [ -f "$out_dir/master.m3u8" ]; then
      echo "⏭ 跳过: $drama_name/$ep_name"
      continue
    fi
    echo "🎬 转码: $drama_name/$ep_name"
    bash "$SCRIPT_DIR/convert-hls.sh" "$mp4_file" "$out_dir"
  done
done

echo ""
echo "🎉 全部转码完成！"
echo "HLS 文件位于: $HLS_DIR"
