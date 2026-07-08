#!/bin/bash
# 用法: ./convert-hls.sh <input.mp4> <output-dir>
# 将 MP4 转为多码率 HLS (480p + 720p)
set -e

INPUT="$1"
OUTDIR="$2"

if [ -z "$INPUT" ] || [ -z "$OUTDIR" ]; then
  echo "用法: $0 <input.mp4> <output-dir>"
  exit 1
fi

if [ ! -f "$INPUT" ]; then
  echo "❌ 文件不存在: $INPUT"
  exit 1
fi

mkdir -p "$OUTDIR/stream_0" "$OUTDIR/stream_1"

ffmpeg -y -i "$INPUT" \
  -filter_complex "[0:v]split=2[v1][v2]; \
    [v1]scale=w=854:h=480:vflags=lanczos[v480]; \
    [v2]scale=w=1280:h=720:vflags=lanczos[v720]" \
  -map "[v480]" -map 0:a -c:v:0 libx264 -b:v:0 800k -s 854x480 \
  -map "[v720]" -map 0:a -c:v:1 libx264 -b:v:1 2500k -s 1280x720 \
  -c:a aac -b:a 128k -ac 2 \
  -var_stream_map "v:0,a:0 v:1,a:1" \
  -master_pl_name master.m3u8 \
  -hls_time 10 \
  -hls_playlist_type vod \
  -hls_segment_filename "$OUTDIR/stream_%v/seg%05d.ts" \
  "$OUTDIR/stream_%v/index.m3u8" 2>&1 | tail -5

echo "✅ HLS完成: $OUTDIR/master.m3u8"
