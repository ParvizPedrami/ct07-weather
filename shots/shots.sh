#!/usr/bin/env bash
# Проверки логики и скриншоты «Погоды» без телефона (Robolectric, native graphics).
# DEP=путь к deps/ из ct07-screens.zip (/mnt/project-files/ct07/screenshots/tool/), как у CT07 Home и браузера.
set -euo pipefail
HERE=$(cd "$(dirname "$0")" && pwd); REPO=$(cd "$HERE/.." && pwd)
DEP=${DEP:?путь к deps из ct07-screens}
JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
CP=$(ls "$DEP"/lib/*.jar | tr '\n' ':')$DEP/clib/android-all-14-robolectric-10818077.jar
O=$HERE/build; rm -rf "$O" "$HERE/raw"; mkdir -p "$O/gen" "$O/classes/com/android/tools" "$O/mf" "$HERE/raw"
cp "$REPO/app/AndroidManifest.xml" "$O/mf/AndroidManifest.xml"
aapt package -f -m -J "$O/gen" -M "$O/mf/AndroidManifest.xml" -S "$REPO/app/res" -I "$JAR" -F "$O/res.apk" \
  --min-sdk-version 23 --target-sdk-version 25
printf 'android_merged_manifest=%s\nandroid_resource_apk=%s\nandroid_custom_package=%s\n' \
  "$O/mf/AndroidManifest.xml" "$O/res.apk" ru.ct07.weather > "$O/classes/com/android/tools/test_config.properties"
python3 "$HERE/fixture.py" > "$O/fixture.json"
find "$REPO/app/src" "$O/gen" "$HERE/tests" -name '*.java' > "$O/src.txt"
javac -encoding UTF-8 -nowarn -Xlint:none -cp "$CP" -d "$O/classes" @"$O/src.txt"
java -Xmx3g -cp "$O/classes:$CP" -Drobolectric.offline=true -Drobolectric.dependency.dir="$DEP/rdeps" \
  -Drobolectric.graphicsMode=NATIVE -Dshots.out="$HERE/raw" -Dshots.fixture="$O/fixture.json" \
  org.junit.runner.JUnitCore ru.ct07.weather.LogicTest ru.ct07.weather.WeatherShots 2>&1 \
  | grep -E "saved|OK|Tests run|Failures|^[0-9]+\) |Exception|Error|at ru\.ct07|expected" | head -60 || true
