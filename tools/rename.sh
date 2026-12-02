#!/bin/sh
# Makes the kit yours:  tools/rename.sh com.yourname.app "Your App"
set -e
PKG="$1"; NAME="$2"
echo "$PKG" | grep -Eq '^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$' && [ -n "$NAME" ] || { echo 'Use: tools/rename.sh com.yourname.app "Your App"'; exit 1; }
echo "$NAME" | grep -Eq "^[A-Za-z0-9 ._-]+$" || { echo "Use only letters, numbers, spaces, dots and dashes in the name."; exit 1; }
cd "$(dirname "$0")/.."
[ -d app/src/main/java/com/example/dapp ] || { echo "Already renamed."; exit 1; }
DIR="$(echo "$PKG" | tr . /)"
grep -rl "com\.example\.dapp" app | grep -v "/build/" | while read -r f; do sed "s/com\.example\.dapp/$PKG/g" "$f" > "$f.new" && cat "$f.new" > "$f" && unlink "$f.new"; done
for s in main test; do mkdir -p "app/src/$s/java/$(dirname "$DIR")"; mv "app/src/$s/java/com/example/dapp" "app/src/$s/java/$DIR"; rmdir "app/src/$s/java/com/example" 2>/dev/null || true; done
sed "s/My dApp/$NAME/" app/src/main/res/values/strings.xml > s.new && cat s.new > app/src/main/res/values/strings.xml && unlink s.new
echo "Renamed to $PKG ($NAME). Now run: ./gradlew :app:testDebugUnitTest"
