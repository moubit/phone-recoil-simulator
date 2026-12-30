#!/bin/bash
set -eu
cd "$(dirname "$0")"
sdk="${ANDROID_JAR:-${ANDROID_HOME:-}/platforms/android-35/android.jar}"
test -f "$sdk" || { echo "Set ANDROID_HOME or ANDROID_JAR"; exit 1; }
mkdir -p out
td=$(mktemp -d)
trap 'rm -rf "$td"' EXIT
mkdir -p "$td/classes"
for n in aidl api provider shared; do
  curl -fsSL "https://repo.maven.apache.org/maven2/dev/rikka/shizuku/$n/13.1.5/$n-13.1.5.aar" -o "$td/$n.aar"
done
(cd "$td" && shasum -a 256 -c -) < deps.sha256
for n in aidl api provider shared; do unzip -p "$td/$n.aar" classes.jar > "$td/$n.jar"; done
aidl -Iaidl aidl/cn/t7/pulse/IFan.aidl "$td/IFan.java"
javac -encoding UTF-8 --release 8 -cp "$sdk:$td/*" -d "$td/classes" src/*.java "$td/IFan.java"
jar cf "$td/code.jar" -C "$td/classes" .
javac -encoding UTF-8 --release 8 -cp "$td/classes" -d "$td/classes" tests/*.java
for test in TimingTest ZoneTest; do java -cp "$td/classes" cn.t7.pulse.$test; done
d8 --lib "$sdk" --min-api 29 --output "$td" "$td"/*.jar
aapt2 link -I "$sdk" --manifest AndroidManifest.xml --version-code 13 --version-name 0.7 -o "$td/base.apk"
(cd "$td" && zip -q base.apk classes.dex)
zipalign -f 4 "$td/base.apk" out/T7-unsigned.apk
