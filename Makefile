.PHONY: lint test snapshots record-snapshots ci ios apk

lint:
	./gradlew ktlintCheck detekt :androidApp:lintDebug

test:
	./gradlew :shared:testAndroidHostTest :androidApp:testDebugUnitTest

# Paparazzi stills of every screen. Record after a UI change and commit the PNGs.
snapshots:
	./gradlew :androidApp:verifyPaparazziDebug

record-snapshots:
	./gradlew :androidApp:recordPaparazziDebug

ci: lint test snapshots

apk:
	./gradlew :androidApp:assembleDebug

# macOS with Xcode only: shared tests on the iOS simulator, then a simulator build of the app.
ios:
	./gradlew :shared:iosSimulatorArm64Test
	cd iosApp && xcodebuild -project iosApp.xcodeproj -scheme iosApp -configuration Debug \
		-sdk iphonesimulator -destination 'generic/platform=iOS Simulator' \
		ARCHS=arm64 ONLY_ACTIVE_ARCH=YES CODE_SIGNING_ALLOWED=NO build
