#!/usr/bin/env bash
set -euo pipefail
: "${ANDROID_HOME:?Set ANDROID_HOME to your SDK}"
bt="$ANDROID_HOME/build-tools/${BUILD_TOOLS:-35.0.0}"
android="$ANDROID_HOME/platforms/android-35/android.jar"
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
mkdir "$out/classes" "$out/tests"
mkdir "$out/deps"
while read -r digest file url; do
  curl -fsSL --retry 2 "$url" -o "$out/deps/$file"
  echo "$digest  $out/deps/$file" | sha256sum -c -
  if [[ "$file" == *.aar ]]; then
    unzip -p "$out/deps/$file" classes.jar > "$out/deps/${file%.aar}.jar"
  fi
done < player.lock
javac --release 8 -encoding UTF-8 -cp "$android:$out/deps/*" -d "$out/classes" src/app/tfibanisa/*.java
javac --release 8 -encoding UTF-8 -cp "$out/classes:$android" -d "$out/tests" tests/*.java
java -ea -cp "$out/classes:$out/tests" app.tfibanisa.ScoutTest
java -ea -cp "$out/classes:$out/tests" app.tfibanisa.CatalogTest
java -ea -cp "$out/classes:$out/tests" app.tfibanisa.LoginTest
java -ea -cp "$out/classes:$out/tests" app.tfibanisa.FailoverTest
"$bt/aapt2" compile --dir res -o "$out/res.zip"
mkdir "$out/art"
cp PLAYER-LICENSE.txt "$out/art/"
cp platforms.txt "$out/art/"
cp narration/credits.txt "$out/art/"
python3 narration/mix.py "$out/art/voices.m4a"
while read -r digest filename url; do
  curl --fail --silent --show-error --location --retry 2 "$url" -o "$out/art/$filename"
  echo "$digest  $out/art/$filename" | sha256sum -c -
done < artwork.lock
manifest=AndroidManifest.xml
name=TFI-Banisa
digest=6d3429304baf8e759733d6470d8a66d3390ef6f7234f59fec44941b99cf2612a
if [[ "${TFI_PREVIEW:-0}" == 1 ]]; then
  manifest="$out/AndroidManifest.xml"
  bash preview-manifest.sh > "$manifest"
  name=TFI-Banisa-Preview-0.8.0
  digest=dade82e3d7a0607a77a86c33a1c30c6616f73ec682d7d8e977d82a21405a6541
fi
"$bt/aapt2" link -A "$out/art" -I "$android" --manifest "$manifest" -o "$out/raw.apk" "$out/res.zip"
"$bt/d8" --min-api 26 --lib "$android" --output "$out" "$out"/classes/app/tfibanisa/*.class "$out"/deps/*.jar
(cd "$out" && zip -q raw.apk classes*.dex)
"$bt/zipalign" -f 4 "$out/raw.apk" "$out/aligned.apk"
if [[ -z "${TFI_KEYSTORE:-}" ]]; then
  cp "$out/aligned.apk" "$name-unsigned.apk"
  echo "Unsigned build only. No update generated."
  exit 0
fi
: "${TFI_STORE_PASS:?Supply the original keystore password via environment}"
"$bt/apksigner" sign --ks "$TFI_KEYSTORE" --ks-pass env:TFI_STORE_PASS --out "$out/update.apk" "$out/aligned.apk"
"$bt/apksigner" verify --verbose --print-certs "$out/update.apk" > "$out/report"
grep -ix "Signer #1 certificate SHA-256 digest: $digest" "$out/report" || { echo "Signer mismatch for $name"; exit 1; }
cp "$out/update.apk" "$name.apk"
sha256sum "$name.apk"
