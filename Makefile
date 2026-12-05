.PHONY: dev test lint android phone phone-test release catalog catalog-scan clean

## Run the desktop app
dev:
	./gradlew :composeApp:run

## Run all tests (common + desktop)
test:
	./gradlew :composeApp:desktopTest

lint:
	./gradlew ktlintCheck

format:
	./gradlew ktlintFormat

## Build the Android debug APK
android:
	./gradlew :composeApp:assembleDebug

APK := composeApp/build/outputs/apk/release/composeApp-release.apk

## Build the release APK and install it on the connected phone (over the installed copy).
phone:
	./gradlew :composeApp:assembleRelease $(if $(SIGN),-Pfasaha.signing=$(SIGN))
	adb install -r $(APK)

## On-device tests (installs the separate app.fasaha.debug build)
phone-test:
	./gradlew :composeApp:connectedDebugAndroidTest

## Publish the current commit as an in-app update, one line per change:
##   scripts/release.sh "First change" "Second change"   (make release NOTES="One change" for one line)
release:
	scripts/release.sh "$(NOTES)"

## Rebuild the downloadable stories from stories/*.txt: catalog/index.json, packs and covers
catalog:
	python3 scripts/catalog/covers.py
	./gradlew :composeApp:exportCatalog

## Ask the AI once for each new or changed story's hard words, level and summaries (stories/scans/),
## so phones get them with the story. Needs ANTHROPIC_API_KEY. Then run `make catalog`.
catalog-scan:
	./gradlew :composeApp:scanCatalog

clean:
	./gradlew clean
