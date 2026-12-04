#!/bin/bash
# Build 20.jar từ src (thư viện lấy từ lib/, file không phải class trong jar cũ giữ nguyên) rồi ký nếu có khóa.
# Cách dùng: bash tools/build_jar.sh [noxbyte-codesign.p12] [mat_khau]
set -e
cd "$(dirname "$0")/.."
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT
CP=$(ls lib/*.jar | tr '\n' ':')
find src -name '*.java' > "$W/files"
javac -nowarn -encoding UTF-8 -proc:full -cp "$CP" -processorpath lib/lombok.jar -d "$W/out" @"$W/files" 2> "$W/err" || { grep -B2 -A3 error "$W/err" | head -40; exit 1; }
mkdir "$W/fat"
(cd "$W/fat" && for j in "$OLDPWD"/lib/*.jar; do case "$j" in *lombok*) ;; *) unzip -qo "$j" -x 'META-INF/*.SF' 'META-INF/*.RSA' 'META-INF/*.DSA' 'META-INF/*.EC' 'META-INF/MANIFEST.MF' 'META-INF/versions/*' 'module-info.class' 2>/dev/null ;; esac; done)
cp -r "$W/out/." "$W/fat/"
TZ=Asia/Ho_Chi_Minh date "+%d/%m/%Y %H:%M" > "$W/fat/nro/build.txt"
printf 'Manifest-Version: 1.0\nMain-Class: nro.models.server.ServerManager\nBuilt-By: noxbyte\n' > "$W/manifest"
rm -f 20.jar && jar cfm 20.jar "$W/manifest" -C "$W/fat" .
echo "jar ok $(stat -c %s 20.jar)"
[ -n "$1" ] && sh tools/codesign/sign_jar.sh 20.jar "$1" "$2" >/dev/null && jarsigner -verify 20.jar | grep "jar verified"
exit 0
