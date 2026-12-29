# ChibiCharge

[![Download the latest signed Android APK](docs/download.svg)](https://github.com/Nandik1710/ChibiCharge/releases/latest/download/ChibiCharge-release.apk)

**Android 9 or newer** · [Release notes and SHA-256 checksum](https://github.com/Nandik1710/ChibiCharge/releases/latest)

ChibiCharge puts a tiny character above a live battery gauge. Kid Goku snacks on meat while charging, Kid Naruto eats ramen, and both fall asleep below 10%. Choose a character, position the sticker, then carry on using your phone.

**Android 9+ · Kotlin · Jetpack Compose · Native Canvas · Fully offline**

The sticker sits just below the status bar and lets taps pass through. Android keeps control of its battery icon and can hide the overlay on protected screens. No root, accessibility service, account or network connection is needed.

## Screenshots

| Live battery | Character packs | Style controls | Charging preview |
| :---: | :---: | :---: | :---: |
| ![Naruto celebrating at full charge](docs/screenshots/home.png) | ![Goku's seven battery states](docs/screenshots/heroes.png) | ![Size, position and opacity sliders](docs/screenshots/style.png) | ![Naruto eating ramen at a simulated 65 percent](docs/screenshots/preview.png) |

Captured on an Android 14 emulator. In Preview, the small sticker at the top right still shows the live 100% reading while the large character simulates charging at 65%.

## Battery states

| Reading | Character | Default fill |
| --- | --- | --- |
| 100% or Android reports full | Celebrating | Bright green |
| Actively charging | Eating | Cyan with a lightning bolt |
| 80–99% | Energetic | Green |
| 50–79% | Relaxed | Mint |
| 20–49% | Tired | Yellow |
| 10–19% | Sleepy | Orange |
| 0–9% | Sleeping | Red |

Full takes priority over charging. When the phone pauses charging, the sticker returns to the current percentage band.

## Install on Android

1. Tap **Download Android APK** on your phone. Open `ChibiCharge-release.apk` from Downloads.
2. If Android asks, allow installation from the browser or file manager you used. Tap **Install**, then turn that permission back off.
3. Open ChibiCharge and follow the steps below. No Android Studio or computer is required.

If you installed a debug build from Android Studio, Android may reject the update because the signatures differ. Uninstalling that build clears your settings. Save your preferred values first.

## Use the overlay

1. On Home tap **Overlay access**, choose ChibiCharge from Android's list, allow display over other apps, return and switch on **Floating overlay**. Notification permission is optional. Allow it for quick access to Stop overlay. Otherwise stop from Home or Settings.
2. Choose **Heroes**, tap a character and apply it. **Style** adjusts size, distances from the right and top edges as a percentage of available travel, opacity, colour, labels, motion and landscape visibility. Release each slider to save. Reset affects style only.
3. **Preview** is isolated from the live overlay. Change level, charging or hero, tap Full or run the ten-second sequence. The preview always shows artwork and numbers. Leaving the screen cancels the demo. The sticker continues using actual device readings.
4. **Settings** offers a static saver mode and optional boot restoration. System Battery Saver disables reactions too. Boot restoration is off by default and only attempted for a previously enabled overlay with access. Android can refuse background starts. Re-enable manually after a force-stop or OS termination. Removing the task from Recents does not itself stop the service.

## Build

Clone the source and open the project root in Android Studio. Install SDK Platform 36.1 and the required build tools. Select an emulator or Android device and run **app**. Gradle may need internet for dependency downloads. The installed app runs offline.

```sh
git clone https://github.com/Nandik1710/ChibiCharge.git
cd ChibiCharge
```

From the project root in PowerShell, with Android Studio's JBR configured as JAVA_HOME:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

Use the second command with a dedicated test emulator. Reports are under app/build/reports. After dependencies are cached, add --offline for a disconnected build.

For a distributable release use **Build → Generate Signed App Bundle or APK → APK → app**. Choose or create a private keystore outside the project, keep a secure backup of the key and password, choose release, and finish. Keep the same key for updates. The command below builds an unsigned release for signing separately. No signing secrets are stored in this project.

```powershell
.\gradlew.bat :app:assembleRelease
```

## Permissions and boundaries

| Permission | Reason |
| --- | --- |
| SYSTEM_ALERT_WINDOW | Android's explicit special access for the sticker |
| FOREGROUND_SERVICE | User-controlled ongoing service with a silent notification |
| FOREGROUND_SERVICE_SPECIAL_USE | Describes the user-visible persistent battery sticker on Android 14+ |
| POST_NOTIFICATIONS | Optional notification drawer controls on Android 13+ |
| RECEIVE_BOOT_COMPLETED | User-selected resume after reboot |

AndroidX declares a private signature permission for dynamic receiver compatibility. The service and boot receiver are internal. AndroidX's profile installer receiver requires the platform DUMP permission from the sender. Cloud backup is disabled and extraction rules exclude app files. No internet, network state, storage, camera, microphone, location, accessibility, usage access, screen capture or wake lock permissions. Battery readings come from Android's sticky battery broadcast. The window cannot focus or handle touches. Its alpha is capped at 80% or the platform maximum if lower. Other overlapping windows and sensitive apps can still cause Android to block touches or hide the overlay.

## Implementation

- MainActivity and MainModel bind Compose controls to lifecycle-aware state. Preferences DataStore serializes local edits. Service running state is separate from boot preference.
- battery/Battery.kt validates scaled readings. FULL or 100% wins, then actual CHARGING status, then levels 80–99, 50–79, 20–49, 10–19 and 0–9. Plugged but paused uses the percentage band. Unknown readings show a dash.
- overlay/OverlayService.kt watches battery, saver, visibility, configuration and access changes. Screen-off removes the view. No polling, restart loop, periodic work or wake locks. The service uses START_NOT_STICKY.
- BatteryOverlayView shares Canvas rendering with previews. Paint, clipping path and geometry are reused. The bounded sprite cache holds at most 14 decoded bitmaps. A transition can trigger one 360 ms bounce. Only the explicit demo schedules a finite sequence.
- The sticker sheets were sliced into transparent 344 × 248 character regions, aligned at the battery seam. These are crops of the provided artwork. Hands overlapping the old battery may end at that seam. No sample numbers or video files are required at runtime.

## Add a pack

Put seven transparent, consistently padded PNGs or lossless WebPs in app/src/main/res/drawable-nodpi. Match the existing dimensions and baseline. Use a lowercase prefix and suffixes high, normal, medium, low, critical, charging, full. Append a Pack entry in characters/Pack.kt mapping the seven resource IDs in that order. Existing selections use enum order, so preserve earlier entries. Update the pack-count tests and adapt the two-column picker for more packs. Check all seven previews, charging, 0% and 100% at minimum and maximum sizes. Use artwork you have permission to distribute.

## Artwork

This personal fan project is unaffiliated with the creators of Dragon Ball and Naruto. The characters belong to their respective rights holders. No rights to reuse or redistribute the artwork are granted here.

## Physical OnePlus checklist

- [ ] Install, launch in airplane mode, test denied access and notification denial, grant access, verify immediate stop and revoke while running.
- [ ] Compare values with Android during charge, discharge, charge protection pause, full and unplug. Confirm both packs and saved settings survive relaunch.
- [ ] Test portrait, landscape, display scaling, camera cutout, keyboard, notification shade, edge gestures, pass-through taps and protected screens.
- [ ] Lock with a PIN, check screen-off, always-on display, wake while locked and unlock. Confirm no sticker appears before unlock.
- [ ] Test swipe from Recents, battery saver, process termination and reboot with automatic resume disabled and enabled. Check OxygenOS background restrictions only if necessary.
- [ ] Compare several matched idle runs with and without the sticker. Inspect Android Studio Profiler memory after repeated starts, stops and rotations. Check wakeups and display power on the physical phone. Emulator figures cannot establish real battery drain.

The OnePlus_13s emulator uses stock Android 14 with a 1216 × 2640 display at 460 dpi. It cannot reproduce OxygenOS power management, physical cutouts, secure lock behaviour or OLED energy use.

## Verification record

- Debug Gradle build passed with the existing Gradle, Kotlin, AGP, target 36 and compile 36.1. Lint reported 0 errors and 12 warnings, comprising version notices and two launcher XML/bitmap fallback warnings.
- Six JVM tests passed, covering all 101 values, priorities, invalid input, paused charging and mapping changes. Two Android instrumentation tests passed on API 34, checking the permission and backup configuration, sprite changes, cache reuse, transparency and fill widths.
- Manual SDK-driven emulator checks included no-grant routing, granting and revoking overlay access, 47% discharge and charging over the launcher, paused charging at 8%, full battery, persisted Naruto selection, repeated start/stop, silent notification stop, screen off/on, landscape placement, demo completion and airplane-mode launch with no active default network. Test grants and battery overrides were reset. The app never issues these SDK commands.
- The debug process with the activity retained measured about 70 MiB PSS after rotation. Activity count returned from two to one. A five-second stationary launcher observation with overlay active recorded zero new app frames. A development sample reported 0% CPU, but short samples and stale process entries are insufficient for sustained CPU estimates. No package match appeared in the power and alarm snapshots. These observations cannot rule out leaks or measure battery cost. No physical-device tests have run. Secure keyguard, boot restoration, OEM process handling, long-running energy use and OS versions beyond the API 34 emulator remain to be checked.
- APK audit used the merged manifest and Android build-tools aapt dump permissions. The debug APK is debuggable. Use a privately signed release for regular installation.
