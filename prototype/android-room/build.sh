#!/bin/bash
set -eu
cd "$(dirname "$0")"
sdk=${ANDROID_HOME:-/root/aegis-android-sdk}
android="$sdk/platforms/android-36/android.jar"
tools="$sdk/build-tools/35.0.0/lib"
framework=${ANDROID_FRAMEWORK_RES:-/usr/share/android-framework-res/framework-res.apk}
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/classes" "$work/assets"
archive=${ROOM_ARCHIVE:-/mnt/sdcard/Download/RainWorld-dados.zip}
python3 prepare_link.py "$archive" "$work/assets"
for room in wora_start wora_desert11 wora_desert3x; do
    count=$(python3 -c 'import json,sys; print(len(json.load(open(sys.argv[1]))["cameras"]))' "$work/assets/$room.json")
    java -Djava.awt.headless=true BakeRoom.java "$archive" "$work/assets" "$room" "$count"
done
java -cp /usr/share/java/eclipse-jdt-core-compiler-batch.jar org.eclipse.jdt.internal.compiler.batch.Main -proc:none -1.8 -bootclasspath "$android" -d "$work/classes" RoomActivity.java RoomMotion.java
(cd "$work/classes" && python3 -c 'import pathlib,sys,zipfile; z=zipfile.ZipFile(sys.argv[1],"w"); [z.write(p) for p in pathlib.Path(".").rglob("*.class")]; z.close()' "$work/classes.jar")
java -cp "$tools/d8.jar" com.android.tools.r8.D8 --min-api 24 --lib "$android" --output "$work" "$work/classes.jar"
aapt package -f -M AndroidManifest.xml -I "$framework" -A "$work/assets" -F "$work/unsigned.apk"
(cd "$work" && python3 -c 'import zipfile; z=zipfile.ZipFile("unsigned.apk","a"); z.write("classes.dex",compress_type=zipfile.ZIP_DEFLATED); z.close()')
java -jar "$tools/apksigner.jar" sign --ks ~/.android/debug.keystore --ks-pass pass:android --ks-key-alias androiddebugkey --out "$work/WORA_START.apk" "$work/unsigned.apk"
java -jar "$tools/apksigner.jar" verify --verbose "$work/WORA_START.apk"
cp "$work/WORA_START.apk" "${APK_OUTPUT:-WORA_START-0.6.apk}"
