#!/usr/bin/env bash
# Offline build. The last stdout line names the private output directory.
set -euo pipefail
umask 077
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK}"
out=$(mktemp -d "${TMPDIR:-/tmp}/cueparcel.XXXXXXXX")
export TMPDIR="$out" GOCACHE="$out/go-cache" GOPATH="$out/go" GOENV=off GOTOOLCHAIN=local GOPROXY=off CGO_ENABLED=0
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -XX:-UsePerfData -Djava.io.tmpdir='$out' -Duser.home='$out'"
mkdir -p "$out"/{classes,tests,android,dex,gen}
compiler=(javac -encoding UTF-8 -Xlint:-options)
"${compiler[@]}" --release 8 -d "$out/classes" shared/cueparcel/*.java desktop/cueparcel/*.java
"${compiler[@]}" --release 8 -cp "$out/classes" -d "$out/tests" tests/cueparcel/*.java
for test in CoreTest SwingTest; do
    java -ea -Djava.awt.headless=true -cp "$out/classes:$out/tests" "cueparcel.$test"
done
jar cfe "$out/CueParcel.jar" cueparcel.CueParcel -C "$out/classes" .

sdk="$ANDROID_HOME/platforms/android-36/android.jar"
bt="$ANDROID_HOME/build-tools/36.0.0"
"$bt/aapt2" compile --dir android/res -o "$out/res.zip"
"$bt/aapt2" link --java "$out/gen" -o "$out/base.apk" -I "$sdk" --manifest android/AndroidManifest.xml "$out/res.zip"
"${compiler[@]}" -source 8 -target 8 -bootclasspath "$sdk" -cp "$bt/core-lambda-stubs.jar" \
    -d "$out/android" shared/cueparcel/*.java android/src/cueparcel/*.java "$out/gen/com/xinlym/cueparcel/R.java"
"${compiler[@]}" --release 8 -cp "$sdk:$out/android" -d "$out/tests" tests/android/AndroidCheck.java
java -ea -cp "$sdk:$out/android:$out/tests" cueparcel.AndroidCheck
jar cf "$out/android.jar" -C "$out/android" .
"$bt/d8" --min-api 26 --lib "$sdk" --output "$out/dex" "$out/android.jar"
jar uf "$out/base.apk" -C "$out/dex" classes.dex
apk="$out/CueParcel-unsigned.apk"
"$bt/zipalign" 4 "$out/base.apk" "$apk"
"$bt/zipalign" -c 4 "$apk"
"$bt/aapt2" dump badging "$apk" > "$out/badging.txt"
grep -E "package: name='com.xinlym.cueparcel'.*versionName='1.0.0'" "$out/badging.txt"
grep -E "(minS|s)dkVersion:'26'" "$out/badging.txt"
grep "targetSdkVersion:'36'" "$out/badging.txt"
if grep 'uses-permission' "$out/badging.txt"; then exit 1; fi

go test launcher/*.go
GOOS=windows GOARCH=amd64 go build -trimpath -ldflags='-s -w -H=windowsgui' -o "$out/CueParcel.exe" launcher/main.go
for arch in arm64 amd64; do
    GOOS=darwin GOARCH="$arch" go build -trimpath -ldflags='-s -w' -o "$out/CueParcel-$arch" launcher/main.go
done
printf '%s\n' "$out"
