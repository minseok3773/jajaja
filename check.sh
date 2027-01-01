#!/bin/bash
set -eu
cd "$(dirname "$0")"
rm -rf out/tests;mkdir -p out/tests out/checks
src=src/kr/matchpilot/app
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d out/tests \
 $src/{Logic,Shapes,PlayLog,Ingest,PairStatus,LinkStep,Locator,ScreenSize,MouseFormat,Pace,Moments,Pad,UpdateInfo}.java \
 tests/{Checks,ShapeCheck,PlaySim,ReceiveCheck,PairCheck,LinkCheck,GridCheck,ScreenCheck,MouseCheck,PaceCheck,MomentCheck,PadCheck,UpdateCheck}.java
run(){ java -cp out/tests "kr.matchpilot.app.$@"; }
receive(){
 run ReceiveCheck
 ffmpeg -v error -xerror -i out/check.h264 -f null -
 test "$(ffprobe -v error -count_frames -select_streams v -show_entries stream=nb_read_frames -of csv=p=0 out/check.h264)" = 90
}
screen(){
 for size in 720x1280 720x1560 1080x1920 1170x2532 540x1170 586x1266;do
  profile=high
  if [ "$size" = 540x1170 ];then profile=baseline;fi
  if [ "$size" = 720x1280 ];then profile=main;fi
  ffmpeg -v error -y -f lavfi -i color=c=red:s="$size" -frames:v 1 -pix_fmt yuv420p -c:v libx264 -profile:v "$profile" -f h264 "out/test-$size.h264"
 done
 run ScreenCheck out/test-*.h264
}
# Timing is measured alone, the rest runs side by side.
run PaceCheck
names=();pids=()
start(){ name="$1";shift;(set -eu;"$@") > "out/checks/$name.log" 2>&1 & names+=("$name");pids+=($!); }
start receive receive
start screen screen
start sim run PlaySim 200
for t in Checks ShapeCheck PairCheck LinkCheck GridCheck MouseCheck MomentCheck PadCheck UpdateCheck;do start "$t" run "$t";done
bad=0
for i in "${!pids[@]}";do
 if wait "${pids[$i]}";then state=ok;else state=FAILED;bad=1;fi
 echo "== ${names[$i]} $state";cat "out/checks/${names[$i]}.log"
done
exit $bad
