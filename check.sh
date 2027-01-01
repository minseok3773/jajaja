#!/bin/bash
set -eu
cd "$(dirname "$0")"
mkdir -p out/tests
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d out/tests src/kr/matchpilot/app/Logic.java src/kr/matchpilot/app/Shapes.java src/kr/matchpilot/app/PlayLog.java tests/Checks.java tests/ShapeCheck.java tests/PlaySim.java
java -cp out/tests kr.matchpilot.app.Checks
java -cp out/tests kr.matchpilot.app.ShapeCheck
java -cp out/tests kr.matchpilot.app.PlaySim 200
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d out/tests src/kr/matchpilot/app/Ingest.java tests/ReceiveCheck.java
java -cp out/tests kr.matchpilot.app.ReceiveCheck
ffmpeg -v error -xerror -i out/check.h264 -f null -
test "$(ffprobe -v error -count_frames -select_streams v -show_entries stream=nb_read_frames -of csv=p=0 out/check.h264)" = 90
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d out/tests src/kr/matchpilot/app/PairStatus.java tests/PairCheck.java
java -cp out/tests kr.matchpilot.app.PairCheck
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d out/tests src/kr/matchpilot/app/LinkStep.java tests/LinkCheck.java
java -cp out/tests kr.matchpilot.app.LinkCheck
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d out/tests src/kr/matchpilot/app/Logic.java src/kr/matchpilot/app/Shapes.java src/kr/matchpilot/app/Locator.java tests/GridCheck.java
java -cp out/tests kr.matchpilot.app.GridCheck
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d out/tests src/kr/matchpilot/app/ScreenSize.java tests/ScreenCheck.java
for size in 720x1280 720x1560 1080x1920 1170x2532 540x1170 586x1266;do
  profile=high
  if [ "$size" = 540x1170 ];then profile=baseline;fi
  if [ "$size" = 720x1280 ];then profile=main;fi
  ffmpeg -v error -y -f lavfi -i color=c=red:s="$size" -frames:v 1 -pix_fmt yuv420p -c:v libx264 -profile:v "$profile" -f h264 "out/test-$size.h264"
done
java -cp out/tests kr.matchpilot.app.ScreenCheck out/test-*.h264
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d out/tests src/kr/matchpilot/app/MouseFormat.java tests/MouseCheck.java
java -cp out/tests kr.matchpilot.app.MouseCheck
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d out/tests src/kr/matchpilot/app/Pace.java tests/PaceCheck.java
java -cp out/tests kr.matchpilot.app.PaceCheck
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d out/tests src/kr/matchpilot/app/Moments.java tests/MomentCheck.java
java -cp out/tests kr.matchpilot.app.MomentCheck
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d out/tests src/kr/matchpilot/app/Pad.java tests/PadCheck.java
java -cp out/tests kr.matchpilot.app.PadCheck
