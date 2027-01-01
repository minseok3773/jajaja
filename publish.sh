#!/bin/bash
# Put a built APK where installed apps look for updates: bash publish.sh out/MatchPilot-0.0.0.apk "what changed"
set -eu
apk="$(realpath "$1")";note="${2:-}"
cd "$(dirname "$0")"
name="$(basename "$apk" .apk)";name="${name#MatchPilot-}"
code="$(sed -n 's/.*android:versionCode="\([0-9]*\)".*/\1/p' AndroidManifest.xml)"
grep -q "android:versionName=\"$name-wifi\"" AndroidManifest.xml || { echo "version differs from the manifest" >&2;exit 1; }
for old in downloads/MatchPilot-*.apk;do case "$old" in downloads/MatchPilot-0.3.1.apk);;*)rm -f "$old";;esac;done
cp "$apk" downloads/
printf 'code=%s\nname=%s\nfile=MatchPilot-%s.apk\nsize=%s\nsha256=%s\nnote=%s\n' "$code" "$name" "$name" "$(stat -c %s "$apk")" "$(sha256sum "$apk"|cut -d' ' -f1)" "$note" > downloads/latest.txt
sha256sum downloads/*.zip downloads/*.apk > SHA256SUMS
cat downloads/latest.txt
