#!/usr/bin/env bash
# Publishes the current commit as a GitHub release; phones offer it as an in-app update.
# Usage: scripts/release.sh "First change, in plain words" "Second change" ...
# Each argument is one line under "What's new" in the app's update sheet.
set -euo pipefail
cd "$(dirname "$0")/.."
notes=""
for change in "$@"; do [ -n "$change" ] && notes+="- $change"$'\n'; done
[ -n "$(git status --porcelain)" ] && { echo "Commit your changes first."; exit 1; }
code=$(git rev-list --count HEAD)

# The version code is the commit count, so it must be above the last release, or phones
# would refuse the update (a rewritten or shallow history lowers the count).
last=$(git ls-remote --tags origin 'v*' | sed -n 's#.*refs/tags/v\([0-9]*\)$#\1#p' | sort -n | tail -1)
if [ -n "$last" ] && [ "$code" -le "$last" ]; then
  echo "Version $code is not above the last release v$last. Phones would not install it."; exit 1
fi

# Signed with this computer's debug key, the same key Mnemo's releases use, so the Mnemo inbox's
# signature permission lets Fasaha in. Keep ~/.android/debug.keystore backed up: without it,
# new versions can't install over the copy on the phone. A different key would need an
# uninstall (losing everything on the phone), so refuse to build with one.
keystore="$HOME/.android/debug.keystore"
[ -f "$keystore" ] || { echo "Missing $keystore. Restore it from the backup; a new key can't update the phones."; exit 1; }
want=$(tr -d '[:space:]' < scripts/signing-sha256.txt)
have=$(keytool -list -v -keystore "$keystore" -storepass android -alias androiddebugkey 2>/dev/null | sed -n 's/.*SHA256: *//p' | tr -d '[:space:]')
[ "$have" = "$want" ] || { echo "$keystore is not the key the phones have (SHA-256 $have). Restore the right one."; exit 1; }

# Nothing ships without the tests passing.
make -s test

./gradlew -q :composeApp:assembleRelease -Pfasaha.signing=debug
mkdir -p build
apk=composeApp/build/outputs/apk/release/composeApp-release.apk
cp "$apk" "build/fasaha-$code.apk"
git push -q origin HEAD
gh release create "v$code" "build/fasaha-$code.apk" --title "Fasaha 0.1.$code" --notes "${notes:-Fasaha 0.1.$code}" --target "$(git rev-parse HEAD)"
echo "Published v$code"
