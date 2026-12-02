#!/bin/sh
# Makes your app's release key. Back up the file AND the password: without both you can never update your app.
set -e
umask 077
ROOT="$(cd "$(dirname "$0")/.." && pwd)"; PROPS="$ROOT/local.properties"
KS="${1:-$HOME/android-keys/$(basename "$ROOT").jks}"
[ -e "$KS" ] && { echo "Already exists: $KS"; exit 1; }
mkdir -p "$(dirname "$KS")"
trap 'stty echo 2>/dev/null' EXIT INT TERM
while :; do
  printf "New password (8+ characters, hidden): "; stty -echo; IFS= read -r P1; echo
  printf "Same password again: "; IFS= read -r P2; stty echo; echo
  [ "$P1" = "$P2" ] || { echo "They don't match."; continue; }
  [ ${#P1} -ge 8 ] || { echo "Too short."; continue; }
  case "$P1" in *\\*) echo "Please don't use a backslash."; continue;; esac
  break
done
KIT_PASS="$P1" keytool -genkeypair -keystore "$KS" -alias app -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=App" -storepass:env KIT_PASS
touch "$PROPS"
NEW="$(grep -v -E '^(store\.file|store\.password|key\.alias|key\.password)=' "$PROPS" || true)"
printf '%s\nstore.file=%s\nstore.password=%s\nkey.alias=app\nkey.password=%s\n' "$NEW" "$KS" "$P1" "$P1" > "$PROPS"
echo "Saved $KS. Settings are in local.properties (git-ignored). Back up both now."
