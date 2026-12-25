#!/bin/bash
set -eu
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-../sdk}"
BT="${TOOLS_DIR:-$SDK/build-tools/35.0.0}"
PLAT="${PLATFORM_JAR:-$SDK/platforms/android-35/android.jar}"
test -f "$PLAT" || PLAT="$SDK/android-35/android.jar"
test -x "$BT/aapt2" || BT="$SDK/android-15"
mkdir -p out/classes out/dex
"$BT/aapt2" compile --dir res -o out/res.zip
"$BT/aapt2" link -I "$PLAT" --manifest AndroidManifest.xml -o out/app.apk out/res.zip
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -source 8 -target 8 -bootclasspath "$PLAT:$BT/core-lambda-stubs.jar" -d out/classes src/kr/matchpilot/app/*.java
"$BT/d8" --min-api 28 --lib "$PLAT" --output out/dex out/classes/kr/matchpilot/app/*.class
(cd out/dex && zip -q -u ../app.apk classes.dex)
"$BT/zipalign" -f 4 out/app.apk out/unsigned.apk
if [ ! -e local.p12 ]; then
 keytool -genkeypair -keystore local.p12 -alias pilot -keyalg RSA -keysize 3072 -storepass:env PILOT_PASS -validity 5000 -dname "CN=MatchPilot local test" -storetype PKCS12
fi
"$BT/apksigner" sign --ks local.p12 --ks-pass env:PILOT_PASS --out out/MatchPilot-0.3.15.apk out/unsigned.apk
"$BT/apksigner" verify --verbose out/MatchPilot-0.3.15.apk
"$BT/aapt" dump badging out/MatchPilot-0.3.15.apk
