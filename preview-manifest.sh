#!/usr/bin/env bash
set -eu
sed -e 's/package="app.tfibanisa"/package="app.tfibanisa.preview"/' \
    -e 's/android:name="\./android:name="app.tfibanisa./g' \
    -e 's/android:label="TFI Banisa"/android:label="TFI Banisa Preview"/' AndroidManifest.xml
