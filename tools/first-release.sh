#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Makes the signing key, hands it to GitHub and starts the release: bash tools/first-release.sh
# To be run by the owner on a computer of their own. On Windows: in Git Bash.
# The key is written to ~/duljah-key and never into this repository. An existing key is used again, never replaced.
set -euo pipefail
export MSYS_NO_PATHCONV=1
repo=Mahbub-Hasan2/duljah
dir=$HOME/duljah-key
key=$dir/duljah.jks

keytool=$(command -v keytool || true)
for k in "${JAVA_HOME:-}/bin/keytool" "/c/Program Files/Android/Android Studio/jbr/bin/keytool.exe" \
  "/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/keytool" "$HOME/android-studio/jbr/bin/keytool" /opt/android-studio/jbr/bin/keytool; do
  [ -n "$keytool" ] || { [ -x "$k" ] && keytool=$k; } || true
done
[ -n "$keytool" ] || { echo "Java পাওয়া যায়নি। Android Studio ইনস্টল করে আবার চালান।"; exit 1; }

ask() { local v; read -rsp "$1: " v < /dev/tty; echo > /dev/tty; printf %s "$v"; }
umask 077
mkdir -p "$dir"
# Java for Windows does not know paths like /c/Users.
file=$key; command -v cygpath > /dev/null && file=$(cygpath -w "$key")
if [ -e "$key" ]; then
  echo "আগের key পাওয়া গেছে: $key। সেটিই ব্যবহার হবে।"
  PASSWORD=$(ask "key-র পাসওয়ার্ড"); export PASSWORD
else
  echo "একটি নতুন পাসওয়ার্ড দিন, অন্তত ১২ অক্ষর। টাইপ করলে লেখা দেখা যাবে না। এখনই কাগজে লিখে রাখুন।"
  PASSWORD=$(ask "পাসওয়ার্ড"); export PASSWORD
  [ "${#PASSWORD}" -ge 12 ] || { echo "পাসওয়ার্ড ছোট হয়েছে, আবার চালান।"; exit 1; }
  [ "$PASSWORD" = "$(ask "আবার দিন")" ] || { echo "দুটি পাসওয়ার্ড মেলেনি, আবার চালান।"; exit 1; }
  "$keytool" -genkeypair -keystore "$file" -storetype PKCS12 -alias duljah -keyalg RSA -keysize 4096 -validity 10000 \
    -dname "CN=Duljah" -storepass:env PASSWORD
  echo "key তৈরি হয়েছে: $key"
fi
"$keytool" -list -keystore "$file" -alias duljah -storepass:env PASSWORD > /dev/null || { echo "পাসওয়ার্ড ঠিক নয়।"; exit 1; }

if command -v gh > /dev/null && gh auth status > /dev/null 2>&1 &&
  base64 < "$key" | tr -d '\r\n' | gh secret set SIGNING_KEY --repo "$repo" &&
  printf %s "$PASSWORD" | gh secret set SIGNING_PASSWORD --repo "$repo"; then
  if [ -n "$(gh release view --repo "$repo" --json tagName --jq .tagName 2> /dev/null || true)" ]; then
    echo "Secret বসানো হয়েছে। রিলিজ আগেই আছে, তাই নতুন রিলিজ চালানো হয়নি।"
  elif gh workflow run release.yml --repo "$repo" --ref main; then
    echo "রিলিজ শুরু হয়েছে, প্রায় ১৫ মিনিট লাগবে: https://github.com/$repo/actions"
  else
    echo "Secret বসানো হয়েছে। এখন এখানে Run workflow চাপুন: https://github.com/$repo/actions/workflows/release.yml"
  fi
else
  base64 < "$key" | tr -d '\r\n' > "$dir/SIGNING_KEY.txt"
  cat << T

GitHub-এ নিজে থেকে বসানো যায়নি। হাতে করুন:
১. খুলুন: https://github.com/$repo/settings/secrets/actions
২. New repository secret: নাম SIGNING_KEY, আর ঘরে এই ফাইলের পুরো লেখা: $dir/SIGNING_KEY.txt
৩. আরেকটি: নাম SIGNING_PASSWORD, আর ঘরে key-র পাসওয়ার্ড
৪. SIGNING_KEY.txt মুছে দিন, তারপর Run workflow চাপুন: https://github.com/$repo/actions/workflows/release.yml
T
fi
cat << T

সবচেয়ে জরুরি: $key ফাইলটির আরেকটি কপি অন্য জায়গায় রাখুন (পেনড্রাইভ বা নিজের ড্রাইভ), আর পাসওয়ার্ড আলাদা করে লিখে রাখুন।
এটি হারালে মানুষের ফোনের অ্যাপে আর কখনো আপডেট দেওয়া যাবে না।
T
