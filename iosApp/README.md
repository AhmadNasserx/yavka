# Yavka for iPhone

The iPhone app is a thin SwiftUI shell around the shared Compose Multiplatform UI in the `:shared` Gradle module. Swift creates the Kotlin view controller with `MainViewControllerKt.MainViewController()`, and the Kotlin code draws the screens.

On iPhone the app opens directly on the cover identity screen. It has no intro, personal details or decode quiz. Only the cover step is built here, so the iPhone build can be checked end to end before the other screens are converted.

## Open and run on a Mac

Requirements: a Mac with Xcode 27 (or the version matching the Kotlin release), a JDK 21, and the Android SDK, because the Gradle project also includes Android modules.

1. Open `iosApp/iosApp.xcodeproj`.
2. Pick an iPhone simulator and press Run. The Run Script phase builds the Kotlin framework with `./gradlew :shared:embedAndSignAppleFrameworkForXcode`. Do not disable that phase.
3. To run the UI tests, press Test, or run `xcodebuild test -scheme iosApp` with an iPhone simulator destination.

The shared framework is built for the simulator (arm64) and for devices (arm64). The x86_64 simulator is excluded.

Bundled fonts and the legend are not copied here. The project refers to the original files:

- `core/design/src/androidMain/res/font/rubik.ttf`, `oswald.ttf` and `marck_script.ttf`
- `content/extras/legend.json`

## The UI tests

`iosAppUITests/CoverScreenTests.swift` covers the cover step:

- The screen loads within 60 seconds, showing "Shuffle the cover" and "Step 4 of 7". Screenshot `cover-start`.
- Shuffling several times changes the card text. Screenshot `cover-shuffled`.
- Tapping "Female cover" changes the card label to "Female cover". The card label and the gender button share the text, so the test picks each by position: the card is above the shuffle button, the gender buttons are below it. Screenshot `cover-female`.
- Tapping "This cover" shows the confirmation with "Choose again", and the cover controls are gone. Screenshot `cover-chosen`. Tapping "Choose again" returns to the cover step.

Failures attach the accessibility tree as `debug-description`.

## Continuous integration

`.github/workflows/ios.yml` runs on pushes to the `ios` branch that touch iPhone-related files, and on demand. It:

1. Runs the core engine tests on the simulator target.
2. Picks an available iPhone simulator with `scripts/pick-simulator.py` and boots it.
3. Runs the UI tests with `xcodebuild`.
4. Launches the app in light and dark appearance and takes screenshots. This step does not fail the job.
5. Uploads the screenshots, the xcodebuild log and, on failure, the result bundle.

## Downloads from GitHub

Each successful run on `ios` uploads workflow artifacts, kept for 90 days:

- `Yavka-iphone-unsigned`: `Yavka-<version>-iphone-unsigned.ipa`, the device build. It is unsigned and cannot be installed as it is. It must be signed with an Apple account first, for example with Xcode or a signing tool, and the signed copy then installed on a device.
- `Yavka-iphone-simulator`: `Yavka-<version>-iphone-simulator.zip`, the app built for the simulator. Unzip it and run it only in an iPhone simulator on a Mac, for example with `xcrun simctl install`. It does not run on a device.

The Android APK is published by the Android workflow as `Yavka-android`.

## What needs an Apple account

Building for the simulator needs no Apple account. Installing on a device, signing, TestFlight and App Store upload need an Apple Developer account, a team set in the project's signing settings, and a distribution certificate. None of these are set up in the project yet.
