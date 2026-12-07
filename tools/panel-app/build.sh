#!/bin/bash
# Đóng gói NRO Panel.apk bằng Android SDK (không cần Gradle).
#   bash build.sh <khoá.p12 hoặc .jks> <mật khẩu khoá> [thư mục ra]
# Cần: javac (JDK 8+), và trong Android SDK: platforms/android-34/android.jar, build-tools (aapt2, d8, zipalign, apksigner).
# Tìm SDK theo ANDROID_HOME / ANDROID_SDK_ROOT. Trên Termux: pkg install aapt2 d8 apksigner zipalign (tự tìm trong PATH).
set -e
cd "$(dirname "$0")"
KEY="$1"; PASS="$2"; OUT="${3:-out}"
[ -f "$KEY" ] && [ -n "$PASS" ] || { echo "Dùng: bash build.sh <khoá.p12> <mật khẩu> [thư mục ra]"; exit 1; }
SDK="${ANDROID_HOME:-$ANDROID_SDK_ROOT}"
BT=""; [ -n "$SDK" ] && BT="$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1)"
tool() { if [ -n "$BT" ] && [ -x "$BT/$1" ]; then echo "$BT/$1"; else command -v "$1" || { echo "Thiếu $1" >&2; exit 1; }; fi; }
JAR="${ANDROID_JAR:-$SDK/platforms/android-34/android.jar}"
[ -f "$JAR" ] || JAR="$(ls "$SDK"/platforms/android-*/android.jar 2>/dev/null | sort -V | tail -1)"
[ -f "$JAR" ] || { echo "Thiếu android.jar (đặt ANDROID_JAR=...)"; exit 1; }
AAPT2=$(tool aapt2); D8=$(tool d8); ZIPALIGN=$(tool zipalign); APKSIGNER=$(tool apksigner)

B="$OUT/build"; rm -rf "$B"; mkdir -p "$B/cls" "$B/dex"
"$AAPT2" compile --dir res -o "$B/res.zip"
"$AAPT2" link -I "$JAR" --manifest AndroidManifest.xml -o "$B/base.apk" "$B/res.zip" --min-sdk-version 21 --target-sdk-version 34
javac -source 8 -target 8 -encoding UTF-8 -bootclasspath "$JAR" -d "$B/cls" $(find src -name '*.java')
"$D8" --release --min-api 21 --lib "$JAR" --output "$B/dex" $(find "$B/cls" -name '*.class')
cp "$B/base.apk" "$B/unsigned.apk"
(cd "$B/dex" && zip -q -j ../unsigned.apk classes.dex)
"$ZIPALIGN" -f -p 4 "$B/unsigned.apk" "$B/aligned.apk"
"$APKSIGNER" sign --v4-signing-enabled false --ks "$KEY" --ks-pass "pass:$PASS" --out "$OUT/NRO_Panel.apk" "$B/aligned.apk"
"$APKSIGNER" verify "$OUT/NRO_Panel.apk"
rm -rf "$B"
echo "Xong: $OUT/NRO_Panel.apk"
