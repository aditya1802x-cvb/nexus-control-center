# NEXUS Control Centre

Native Android control centre (Kotlin, Compose, Material 3) with five Quick Settings tiles.
Package `com.nexus.control`. minSdk 29, targetSdk 34 (Android 14), compileSdk 35.
No root, Shizuku, ADB hacks or private Xiaomi APIs.

**Verification status:** the source has passed a Kotlin syntax check and the pure-logic unit
tests. It has **not** been compiled against the Android SDK or run on a device.

## Get the APK

### Option A: GitHub Actions (no computer tools needed)
1. Create a GitHub repository (a computer browser is easiest).
2. Upload the *contents* of this folder, including the hidden `.github` folder. If it is
   skipped, use "Add file > Create new file", name it `.github/workflows/build-apk.yml`
   and paste in that file's contents.
3. Open **Actions > Build debug APK**. It runs on each push, or use "Run workflow".
4. Download the `nexus-debug-apk` artifact and unzip it to get `app-debug.apk`.

### Option B: Android Studio
1. Open this folder in a current Android Studio (JDK 17 or newer) and let it sync.
   Install Android SDK Platform 35 if prompted.
2. Run `./gradlew testDebugUnitTest assembleDebug` (Windows: `gradlew.bat ...`).
3. APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Install on the POCO C55
- Over USB: enable Developer options (tap *MIUI/OS version* seven times), turn on USB
  debugging and Install via USB, then `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
- From the file: copy the APK to the phone, open it, and allow "Install unknown apps" for
  the file manager or browser.
- Each CI run signs with a new debug key, so uninstall the old copy before installing a
  newer CI build.

## Special permissions
| Access | Used for | How to grant |
|---|---|---|
| Modify system settings | Brightness slider | NEXUS > Settings > Modify system settings > Continue > turn on |
| Notification access | Media card and media tile | NEXUS > Settings > Notification access > Continue > turn on |
| Nearby devices (optional) | Live Bluetooth on/off updates | NEXUS > Settings > Nearby devices |

If the notification access switch is greyed out (usual for apps installed from an APK file):
long-press the NEXUS icon > App info > ⋮ > **Allow restricted settings**, then retry.

The torch needs no permission; `CameraManager.setTorchMode()` does not require CAMERA, so
CAMERA is not declared.

## Add the Quick Settings tiles
- In the app: Settings > Quick Settings tiles > "Add Nexus ...".
- Manually: pull down Control centre / Quick Settings, tap the edit button, and drag the
  Nexus tiles into the active area. Xiaomi's layout and button names vary by OS version.

| Tile | Tap | Active when |
|---|---|---|
| Torch | Toggles the torch | Torch is on |
| Wi-Fi | Opens Wi-Fi settings | Wi-Fi is on |
| Bluetooth | Opens Bluetooth settings | Bluetooth is on |
| Battery | Opens the battery section | Charging or full |
| Media | Play/pause, or opens the media section | Playing |

Long-pressing a tile should open the matching dashboard section, if the system UI supports it.
"Needs access" is shown as inactive rather than unavailable, because Android ignores taps on
unavailable tiles.

## Architecture
MVVM with repositories where state is shared or filtered.

```
NexusApplication (AppContainer: manual dependency injection)
MainActivity -> DashboardViewModel (StateFlow<DashboardState>) -> Compose screens
TileServices ------------------------------^ same managers
ui/{dashboard,components,theme,animations}  tiles/  media/  data/
system/: Torch, Brightness, Volume, Battery, Network, Permission managers
```
Observers are Flows that register on collection and unregister when collection stops. The
only app-lifetime listener is the torch callback. There is no polling and no foreground service.

## Known Android and Xiaomi restrictions
- Apps cannot toggle Wi-Fi, Bluetooth, mobile data or airplane mode; NEXUS opens settings.
- Wi-Fi network name is not shown: it would need location permission.
- Brightness uses an approximate perceptual curve and reads the device maximum from a
  framework resource, so the percentage may not match Xiaomi's slider. Moving it switches
  auto brightness off.
- Ringtone and notification volumes may be linked. Changes that would enter silent mode can
  be refused; NEXUS reports this and does not ask for Do Not Disturb access.
- Volume changes made elsewhere may only appear once the app regains focus.
- Battery health is Android's coarse status (for example "Good"), not capacity percentage.
- Artwork appears only when the media app supplies a bitmap (URI-only artwork is skipped).
- HyperOS/MIUI may kill background apps. If the torch or a tile misbehaves, set the app's
  battery saver to "No restrictions" and allow Autostart. If the process is killed, Android
  turns off a torch that NEXUS switched on.
- After a reboot, added tiles stay in place and re-read state when the shade opens.
- Battery, Wi-Fi and other tiles update while Quick Settings is open.
- Xiaomi's Control Centre may draw third-party tiles differently (icon only, no subtitle).

## Device test checklist
- [ ] Installs and opens; header time, date and battery are correct
- [ ] Each connectivity tile and quick action opens the right screen
- [ ] Wi-Fi, Bluetooth, airplane states are right after returning from settings
- [ ] Brightness: denied state explains itself; after granting, the slider works end to end
- [ ] Media, ringtone, notification sliders and mute; try again with Do Not Disturb on
- [ ] Volume keys update the sliders
- [ ] Charger in/out updates the ring and tile; battery saver state is right
- [ ] Torch from app, Nexus tile and system tile stay in sync; open the camera while on
- [ ] Media: no access, nothing playing, Spotify/YouTube Music playing, previous/next, artwork
- [ ] All five tiles add, show correct states, and work from the lock screen
- [ ] Reboot, then check every tile
- [ ] Swipe the app from recents, then check tiles
- [ ] Settings toggles persist; TalkBack reads tiles and sliders; large font still fits
