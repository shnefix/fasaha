.PHONY: dev test lint android phone phone-test release clean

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

## Publish the current commit as an in-app update: make release NOTES="What changed"
release:
	scripts/release.sh "$(NOTES)"

clean:
	./gradlew clean
