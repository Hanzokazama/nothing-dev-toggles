# Dev Toggles — a Nothing OS style widget

A home-screen widget with three one-tap toggles, designed to match the Nothing OS look
(dot-matrix lettering, light/dark cards, red accent):

| Tile | What it does | Needs |
|------|--------------|-------|
| **5G / 4G** | Switches preferred network between 5G and 4G | [Shizuku](https://github.com/RikkaApps/Shizuku) running |
| **USB** | USB debugging on/off | one-time permission grant |
| **WIFI** | Wireless debugging on/off | one-time permission grant |

![widget](docs/widget.png)

> Unofficial community project. Not affiliated with or endorsed by Nothing Technology.

Tested on Nothing Phone (2a), Android 17. Requires Android 12+.

## Setup

1. Install the APK from [Releases](../../releases).
2. Grant the debug-toggle permission once, either:
   - from a PC: `adb shell pm grant dev.dotwidget android.permission.WRITE_SECURE_SETTINGS`
   - or with Shizuku running: open **Dev Widget** → *Allow Shizuku access* → *Grant debug-toggle permission*.
3. For the 5G/4G tile, install Shizuku from the Play Store and start it via Wireless debugging.
   Without Shizuku, the tile opens *Mobile network* settings instead.
4. Long-press the home screen → **Widgets** → **Dev Widget**.

The red dot in the widget's header is filled when Shizuku is connected, and an empty ring when it is not.

## How it works

- **Debugging toggles** write `Settings.Global.adb_enabled` / `adb_wifi_enabled`, which an app may do once it holds
  `WRITE_SECURE_SETTINGS` (a development permission that `adb`/Shizuku can grant).
- **5G/4G** reads the allowed-network-types bitmask through `ITelephony` and writes it with
  `cmd phone set-allowed-network-types-for-users`, run via Shizuku as the shell user. Only the NR (5G) bit is
  toggled, so 3G/2G fallback is untouched; switching to 5G also makes sure LTE is allowed.
- **Fonts** are loaded from the phone's own `/system/fonts` (Ndot-57, LetteraMono) and drawn into bitmaps, because
  widgets can't use custom fonts. They are not bundled. Other phones fall back to monospace.
- Colours are resolved by the launcher, so the widget follows the system light/dark theme.

## Privacy & safety

- The app has **no internet permission**. It cannot send data anywhere.
- Turning off USB debugging also stops wireless debugging and Shizuku; the 5G tile then falls back to Settings.
- Keep debugging off when you aren't using it, especially on public Wi-Fi.

## Build

```
./gradlew assembleDebug
```

For a signed release, create a keystore and a `keystore.properties` file (both git-ignored):

```
storeFile=release.jks
storePassword=...
keyAlias=devtoggles
keyPassword=...
```

then run `./gradlew assembleRelease`.

## License

MIT
