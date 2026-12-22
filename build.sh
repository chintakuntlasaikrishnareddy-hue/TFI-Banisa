#!/usr/bin/env bash
set -euo pipefail
: "${ANDROID_HOME:?Set ANDROID_HOME to your SDK}"
bt="$ANDROID_HOME/build-tools/${BUILD_TOOLS:-35.0.0}"
android="$ANDROID_HOME/platforms/android-35/android.jar"
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
mkdir "$out/classes" "$out/tests"
javac --release 8 -encoding UTF-8 -cp "$android" -d "$out/classes" src/app/tfibanisa/*.java
javac --release 8 -encoding UTF-8 -cp "$out/classes:$android" -d "$out/tests" tests/*.java
java -ea -cp "$out/classes:$out/tests" app.tfibanisa.ScoutTest
java -ea -cp "$out/classes:$out/tests" app.tfibanisa.CatalogTest
java -ea -cp "$out/classes:$out/tests" app.tfibanisa.LoginTest
"$bt/aapt2" compile --dir res -o "$out/res.zip"
mkdir "$out/art"
while read -r digest filename url; do
  curl --fail --silent --show-error --location --retry 2 "$url" -o "$out/art/$filename"
  echo "$digest  $out/art/$filename" | sha256sum -c -
done < artwork.lock
"$bt/aapt2" link -A "$out/art" -I "$android" --manifest AndroidManifest.xml -o "$out/raw.apk" "$out/res.zip"
"$bt/d8" --min-api 26 --lib "$android" --output "$out" "$out"/classes/app/tfibanisa/*.class
(cd "$out" && zip -q raw.apk classes.dex)
"$bt/zipalign" -f 4 "$out/raw.apk" "$out/aligned.apk"
ks="$HOME/.android/tfibanisa-debug.jks"
mkdir -p "$HOME/.android"
if [[ ! -f "$ks" ]]; then
  keytool -genkeypair -keystore "$ks" -alias test -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 3650 -dname CN=TFI-Debug
fi
"$bt/apksigner" sign --ks "$ks" --ks-pass pass:android --out TFI-Banisa.apk "$out/aligned.apk"
"$bt/apksigner" verify --verbose TFI-Banisa.apk
