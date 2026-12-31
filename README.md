# XHalo

A lightweight, offline-first, privacy-first Android modular utilities app (**Kotlin + Jetpack Compose + Material 3**) with **zero runtime permissions** across all v1 utilities.

[![Download Latest APK](https://img.shields.io/badge/Download-Latest%20APK-3B82F6?style=for-the-badge&logo=android&logoColor=white)](https://github.com/mthanki/xHalo/releases/latest)

## How to Install on Android (Easy, No Play Store Needed)
1. **Tap the button above** (or open [**Releases**](https://github.com/mthanki/xHalo/releases/latest)) and tap **`xHalo-latest.apk`** to download it.
2. Open the downloaded file from your **Notifications** or **Downloads** folder.
3. If Android asks *"Allow installing unknown apps?"*, tap **Settings → Allow from this source**, go back, and tap **Install**. Done!

> **Note:** Android shows a standard warning for apps installed outside the Play Store — totally normal. XHalo asks for **zero** runtime permissions, zero ads, and zero trackers.
>
> **Want automatic updates?** Install [Obtainium](https://github.com/ImranR98/Obtainium) and add `https://github.com/mthanki/xHalo`.

Every push to `main` automatically builds and updates [**Releases → latest**](https://github.com/mthanki/xHalo/releases/latest) via GitHub Actions.

## Implemented Utilities

### 1. StandBy Desk Clock (`feature/standby/`)
- **Immersive landscape clock (`StandByActivity`):** `sensorLandscape`, `showWhenLocked`, `turnScreenOn`, `WindowInsetsController` fullscreen, automatic lowest refresh-rate request, pixel shifting, Red Night Mode (with 3-second asymmetric lux hysteresis), Sunrise Wake-Up Glow + preview, and opaque auto-hiding top HUD pill.
- **4 clock views + symmetric vertical swipes:** Split View has independent vertical pagers on **both** halves — swipe up/down on the left to switch clock faces (`Stacked ↕ Minimal ↕ Analog`, auto-saved) and on the right to switch widget cards (`Date ↕ Alarm ↕ Battery ↕ Focus Timer`), or swipe horizontally for Full Stacked, Full Minimal, and Full Analog. Optional **`Live battery polling (3s)`** toggle (off by default) lets you measure live W/mA/V on the Battery card while awake.
- **Large circular quick controls:** Tapping the clock reveals `48 dp` circular HUD buttons (`Exit`, `Face`, `Red Night`, `Sunrise Preview`, `Dim Now`, `Settings`) that persist face and Red Night preferences.
- **Configurable idle & tap-to-wake:** `Dimmed` (faintly readable clock, default) or pure `Blackout` (`#000000`), configurable **`Idle brightness (1%–40%)`** (also scales overlay opacity in `Dimmed` mode) separate from **`Active brightness`**, woken by screen tap or **100 Hz 3-axis accelerometer** table-tap detector (`Ultra: 0.08`, `High: 0.18`, `Med: 0.34`, `Low: 0.60`, plus fine `0.04–0.90 m/s²` slider and live peak readout).
- **System integrations:** Quick Settings tile (`StandByTileService`), opt-in **`Charge + Landscape notification`** (`StandByPromptService` — sensor off when unplugged, posts 1-tap notification when charging sideways, even with XHalo closed), physical `OrientationEventListener` Charge + Landscape auto-launch while XHalo is open (works even with system Auto-Rotate turned OFF; `650 ms` hold debounce + upright anti-loop reset), and copyable `com.xhalo.app.ACTION_LAUNCH_STANDBY` intent for Modes & Routines / Tasker / MacroDroid.

### 2. Power & Voltage (`feature/power/`)
- **Live dashboard (`PowerScreen`):** Real-time watts, %, charge rate badge, ETA, voltage (`V` / `mV`), current (`mA`), temperature (`°C` / `°F`), health/tech, charge counter (`mAh`), charger max rating, optional raw OEM debug readout, and live rolling sparkline graphs for watts, current, and temperature.
- **Home-screen AppWidget (`PowerWidgetProvider` + `PowerWidgetHistory` + `PowerWidgetUpdateService`):** 3-tier size-adaptive dark obsidian widget — **Compact (`4×2`)**: Watts, `%`, `VOLT | CURR | TEMP`, neutral `↻` refresh pill; **Medium (`4×3`)**: adds progress bar, `HEALTH | CHARGE mAh | MAX/TECH`, ETA & `Updated` timestamp; **Large (`4×4+`)**: adds **3 live Canvas sparkline graphs** (Power `W`, Current `mA`, and Temperature `°C`, `fitCenter` with min–max range labels). Plus one-tap **Pin Widget** and opt-in **`Live widget updates (3s)`** toggle (pauses automatically when screen sleeps).

### 3. Modular Material 3 App Shell
- **Home Hub (`HomeScreen`)** with general-purpose `X`-in-Halo icon and a clean list of the 2 active utilities (**StandBy Clock** and **Power & Voltage**) — no clocks, telemetry strips, or "Coming Next" clutter on Home.
- **StandBy Clock utility screen (`SettingsScreen`)** with top `Launch` button and StandBy-only settings.
- **Power & Voltage utility screen (`PowerScreen`)** with Power-only settings.
- **XHalo App Settings (`AppSettingsScreen`)** with display panel diagnostics, zero-runtime-permission summary, build info, and reset defaults.

## Real-Device Notes (`RMX5261` / realme NARZO 100 Lite 5G, Android 16)
- Panel is **LCD** (not OLED; `45 / 60 / 90 / 120 / 144 Hz`, no HDR/LTPO). StandBy requests `45 Hz`; ColorOS clamps the active app mode from `120 Hz` down to `60 Hz`.
- Accelerometer `stk8329_acc` supports up to `400 Hz`; resting noise at `100 Hz` 3-axis is `~0.04–0.06 m/s²`, which informed the tightened `0.04–0.90 m/s²` table-tap calibration range.
- Normalized ColorOS battery quirks (`EXTRA_VOLTAGE` in Volts → mV; negative `BATTERY_PROPERTY_CURRENT_NOW` while charging).
- Added normal install-time `com.android.alarm.permission.SET_ALARM` (zero runtime prompt) and `PendingIntent.isActivity` check so tapping **Open Native Clock** launches `com.coloros.alarmclock` reliably.

## Build
```powershell
.\gradlew.bat assembleRelease   # R8-minified, resource-shrunk release APK (~1.2 MB)
```
Output: `app/build/outputs/apk/release/app-release.apk` (currently signed with the local debug keystore for direct `adb` sideloading; GitHub Actions signs releases via repository secrets).

## License
Licensed under the **MIT License** — see [LICENSE](LICENSE).
