# I3 Launcher

A minimal, terminal-style launcher for Android: type an app name or a command.

I3 Launcher is a slimmed-down fork of [T-UI ConsoleLauncher](https://github.com/fandreuz/TUI-ConsoleLauncher) by **Francesco Andreuzzi**. The name is inspired by [i3](https://i3wm.org), a tiling window manager for Linux, and the icon is its logo placed on a black background (see [Logo](#logo)). This project is not affiliated with or endorsed by either project.

## Screenshots

<p align="center">
  <img src="screenshots/i3-launcher-icon.png" width="100" alt="I3 Launcher icon">
</p>

<table align="center">
  <tr>
    <th>Default</th>
    <th>Light UI + wallpaper</th>
    <th>Dark UI + wallpaper</th>
  </tr>
  <tr>
    <td><img src="screenshots/default.png" width="250" alt="Default interface"></td>
    <td><img src="screenshots/ui-light.png" width="250" alt="Light UI with wallpaper"></td>
    <td><img src="screenshots/ui-dark.png" width="250" alt="Dark UI with wallpaper"></td>
  </tr>
</table>



## Project status

Feature complete. This is a personal project that I use myself: no new features are planned, but I may fix it if a newer Android version breaks something. No schedule or support is guaranteed.

## Install

Download the APK from the **Releases** page (Android 5.0 or newer). On first launch:

1. Run `i3` to set it as the default launcher.
2. Run `notifications` to allow notification access (used for notifications and the media bar). If the switch is blocked, open the app info and choose **Allow restricted settings** first.

## Usage

- Type an app name to open it. Upper case and accents are ignored.
- `help` lists the commands and `help <command>` explains one. Full list: [COMMANDS.md](COMMANDS.md).
- Anything else is ignored: this fork has no shell and no root mode.
- Long press the screen to copy the text on it.

## Appearance

| Command | Default | Effect |
|---------|---------|--------|
| `wallpaper on` / `off` | off | Device wallpaper or solid background |
| `ui -light` / `-dark` | light | Light or dark elements |
| `opacity 0.0`–`2.0` | 1 | Shade over the background: 0 black, 1 none, 2 white |

All of them work, but I prefer the defaults (`wallpaper off`, `opacity 1`, `ui -light`): cleaner and more stable.

## Configuration

Settings are XML files in `Android/data/com.i3launcher.lord/files` (`ui.xml`, `theme.xml`, `behavior.xml` and others). Edit them, then run `restart`. Aliases go in `alias.txt`. On Android 11+ that folder needs ADB, Shizuku or a file manager with special access. There is no automatic backup.

## Permissions

| Permission | Used for |
|------------|----------|
| `QUERY_ALL_PACKAGES` | Listing installed apps |
| `REQUEST_DELETE_PACKAGES` | `uninstall` |
| `ACCESS_WIFI_STATE`, `ACCESS_NETWORK_STATE`, `BLUETOOTH` | Status bar and `status` |
| `VIBRATE` | `vibrate` |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Optional keep-alive service (`tui_notification`, off by default) |

Granted by you in Android settings: notification access and, only to silence the phone with `volume`, "Do Not Disturb" access.

## Known issues

- Tested mainly on a single device running a custom ROM. Behavior may differ elsewhere.
- With the wallpaper on, some systems may stutter or have trouble with the recent apps screen. Use `wallpaper off` if that happens.
- With a custom wallpaper, some text or the output frame may be hard to see. Adjust `opacity`.

## Build

Android Studio, JDK 17 and Android SDK 34 (Android Gradle Plugin 8.2.0, Gradle 8.2).

```bash
./gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/release/app-release.apk`. The release build is signed with the local debug key, so an APK built on another computer cannot update an installed one.

## Logo

Adapted from the [i3 logo](https://github.com/i3/i3/blob/next/logo.svg) by steckdenis, with contributions by yellowiscool and farvardin, licensed under [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/). Changes: white version on a black background. The adapted icons are shared under the same license.


## License

MIT, as the original project: see [LICENSE](LICENSE). Other components: [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
