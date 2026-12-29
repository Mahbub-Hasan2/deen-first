#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Signs the APK and the bundle: tools/sign.sh <folder with the unsigned files> <folder for the signed ones>
# SIGNING_KEY is the file duljah.jks in base64, SIGNING_PASSWORD its password.
set -euo pipefail
from=$1 to=$2
for name in SIGNING_KEY SIGNING_PASSWORD; do
  if [ -z "${!name:-}" ]; then echo "::error::The secret $name is missing. See docs/RELEASING.md."; exit 1; fi
done
export SIGNING_PASSWORD
key=$(mktemp); trap 'rm -f "$key"' EXIT; chmod 600 "$key"
printf %s "$SIGNING_KEY" | tr -d '\r\n ' | base64 -d > "$key"
unset SIGNING_KEY
tools=$(ls -d "$ANDROID_HOME"/build-tools/*/ | sort -V | tail -1)
mkdir -p "$to"

certificate=$(keytool -list -v -keystore "$key" -storepass:env SIGNING_PASSWORD -alias duljah)
# The key that everybody knows would let anybody publish an update.
if grep -qi "CN=Android Debug" <<< "$certificate"; then echo "::error::This is a debug key."; exit 1; fi

"$tools/zipalign" -f -P 16 4 "$from"/apk/play/release/duljah-play-release-unsigned.apk "$to/duljah.apk"
"$tools/apksigner" sign --ks "$key" --ks-key-alias duljah --ks-pass env:SIGNING_PASSWORD "$to/duljah.apk"
"$tools/apksigner" verify --print-certs "$to/duljah.apk"
"$tools/aapt2" dump badging "$to/duljah.apk" | grep "^package: name='com.duljah.app' "

jarsigner -keystore "$key" -storepass:env SIGNING_PASSWORD -sigalg SHA256withRSA -digestalg SHA-256 \
  -signedjar "$to/duljah.aab" "$from"/bundle/playRelease/duljah-play-release.aab duljah > /dev/null
jarsigner -verify "$to/duljah.aab" | grep "jar verified"
rm -f "$to"/*.idsig
