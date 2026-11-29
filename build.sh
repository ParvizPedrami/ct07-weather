#!/usr/bin/env bash
# Сборка CT07Weather.apk без Gradle: aapt + javac + d8/dx + zipalign + apksigner.
# Нужны: JDK 8+, Android SDK (platform 23..25 и build-tools) ИЛИ пакеты Debian/Ubuntu:
#   sudo apt install android-sdk-platform-23 android-sdk-build-tools dalvik-exchange apksigner zipalign aapt
# Ключ подписи: $CT07_KEYSTORE (по умолчанию ~/.ct07/ct07-weather.jks) и $CT07_KEYSTORE_PASS. Релизы подписываются
# одним постоянным ключом: иначе телефон не примет обновление. Если ключа нет, создаётся новый (только для проб).
set -euo pipefail
cd "$(dirname "$0")"
ROOT=$PWD
OUT=$ROOT/out
SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/lib/android-sdk}}

JAR=""
for api in 25 24 23; do
  if [ -f "$SDK/platforms/android-$api/android.jar" ]; then JAR=$SDK/platforms/android-$api/android.jar; break; fi
done
[ -n "$JAR" ] || { echo "Нет android.jar (platforms/android-23..25) в $SDK" >&2; exit 1; }

BT=$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1 || true)
tool() { if [ -n "$BT" ] && [ -x "$BT/$1" ]; then echo "$BT/$1"; else command -v "$1"; fi; }
AAPT=$(tool aapt); ZIPALIGN=$(tool zipalign); APKSIGNER=$(tool apksigner)
D8=$(tool d8 || true); DX=$(command -v dalvik-exchange || tool dx || true)

VERSION_NAME=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' app/AndroidManifest.xml)
echo "android.jar: $JAR"; echo "версия: $VERSION_NAME"

rm -rf "$OUT"; mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

"$AAPT" package -f -m -J "$OUT/gen" -M app/AndroidManifest.xml -S app/res -I "$JAR" \
  --min-sdk-version 23 --target-sdk-version 25 -F "$OUT/unsigned.apk"

find app/src "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -nowarn -Xlint:-options \
  -bootclasspath "$JAR" -classpath "$JAR" -d "$OUT/classes" @"$OUT/sources.txt"

if [ -n "$D8" ]; then
  "$D8" --release --min-api 23 --lib "$JAR" --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
else
  "$DX" --dex --min-sdk-version=23 --output="$OUT/dex/classes.dex" "$OUT/classes"
fi

(cd "$OUT/dex" && zip -q -j "$OUT/unsigned.apk" classes.dex)
"$ZIPALIGN" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

KS=${CT07_KEYSTORE:-$HOME/.ct07/ct07-weather.jks}
KS_PASS=${CT07_KEYSTORE_PASS:-ct07weather}
if [ ! -f "$KS" ]; then
  mkdir -p "$(dirname "$KS")"
  keytool -genkeypair -keystore "$KS" -storepass "$KS_PASS" -keypass "$KS_PASS" -alias ct07 \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=CT07" >/dev/null 2>&1
  echo "Создан ключ подписи $KS (храните его: обновления должны быть подписаны тем же ключом)"
fi
"$APKSIGNER" sign --ks "$KS" --ks-pass "pass:$KS_PASS" --ks-key-alias ct07 --out "$OUT/CT07Weather-$VERSION_NAME.apk" "$OUT/aligned.apk"
"$APKSIGNER" verify "$OUT/CT07Weather-$VERSION_NAME.apk"
echo "APK: $OUT/CT07Weather-$VERSION_NAME.apk ($(du -k "$OUT/CT07Weather-$VERSION_NAME.apk" | cut -f1) КБ)"
