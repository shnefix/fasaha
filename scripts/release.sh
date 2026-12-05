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
# Signed with this computer's debug key, the same key Mnemo's releases use, so the Mnemo inbox's
# signature permission lets Fasaha in. Keep ~/.android/debug.keystore backed up: without it,
# new versions can't install over the copy on the phone.
./gradlew -q :composeApp:assembleRelease -Pfasaha.signing=debug
mkdir -p build
apk=composeApp/build/outputs/apk/release/composeApp-release.apk
cp "$apk" "build/fasaha-$code.apk"
git push -q origin HEAD
gh release create "v$code" "build/fasaha-$code.apk" --title "Fasaha 0.1.$code" --notes "${notes:-Fasaha 0.1.$code}" --target "$(git rev-parse HEAD)"
echo "Published v$code"
