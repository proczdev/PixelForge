#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
S="$ROOT/app/src/main"; B="$ROOT/build"
TOOLS="${ANDROID_BUILD_TOOLS:?Set ANDROID_BUILD_TOOLS}"; ANDROID="${ANDROID_JAR:?Set ANDROID_JAR}"
OUT="${APK_OUTPUT:?Set APK_OUTPUT}"
KEY="${PIXEL_FORGE_TEST_KEY:?Set PIXEL_FORGE_TEST_KEY outside the repository}"
mkdir -p "$B"/classes "$B"/gen "$B"/dex
"$TOOLS/aapt2" compile --dir "$S/res" -o "$B/resources.zip"
"$TOOLS/aapt2" link -I "$ANDROID" --manifest "$S/AndroidManifest.xml" --java "$B/gen" -A "$S/assets" -o "$B/resources.apk" "$B/resources.zip"
mapfile -t sources < <(find "$S/java" "$B/gen" -name '*.java')
if [[ -n "${ECJ_JAR:-}" ]]; then
 java -jar "$ECJ_JAR" -nowarn -proc:none -source 8 -target 8 -classpath "$ANDROID" -d "$B/classes" "${sources[@]}"
else
 javac -source 8 -target 8 -classpath "$ANDROID" -d "$B/classes" "${sources[@]}"
fi
mapfile -t classes < <(find "$B/classes" -name '*.class')
"$TOOLS/d8" --min-api 23 --lib "$ANDROID" --output "$B/dex" "${classes[@]}"
cp "$B/resources.apk" "$B/unsigned.apk"
(cd "$B/dex" && zip -q -0 "$B/unsigned.apk" classes.dex)
"$TOOLS/zipalign" -f -p 4 "$B/unsigned.apk" "$B/aligned.apk"
test -f "$KEY" || keytool -genkeypair -keystore "$KEY" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=Pixel Forge Test, O=Procz, C=IT'
"$TOOLS/apksigner" sign --v4-signing-enabled false --ks "$KEY" --ks-pass pass:android --key-pass pass:android --out "$OUT" "$B/aligned.apk"
"$TOOLS/apksigner" verify --verbose "$OUT"
