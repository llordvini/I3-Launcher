# Commands

Input is checked in this order: app name, alias, command. Anything else is ignored.

| Command | Usage | What it does |
|---------|-------|--------------|
| `apps` | `-ls`, `-lsh`, `-hide`, `-show`, `-l`, `-ps`, `-st`, `-frc`, `-default_app`, `-file`, `-reset` | List, hide and show apps; app details, Play Store and settings |
| `apps` (groups) | `-mkgp`, `-rmgp`, `-lsgp`, `-addtogp`, `-rmfromgp`, `-gp_bg_color`, `-gp_fore_color` | Manage app groups |
| `uninstall` | `uninstall <app>` | Ask Android to uninstall an app |
| `search` | `-gg`, `-yt`, `-ps`, `-dd`, `-u` | Google, YouTube, Play Store, DuckDuckGo or open a URL |
| `translate` | `translate` | Open Google Translate in the browser |
| `wallpaper` | `wallpaper on` / `off` | Device wallpaper or solid background |
| `ui` | `ui -light` / `-dark` | Light or dark elements |
| `opacity` | `opacity 0.0`–`2.0` | Shade over the background: 0 black, 1 none, 2 white |
| `i3` | `i3` | Set I3 Launcher as the default launcher |
| `notifications` | `notifications` | Open the notification access screen |
| `status` | `status` | Battery, Wi-Fi, mobile data and Bluetooth |
| `time` | `time [index]` | Time in the configured format |
| `volume` | `-get [stream]`, `-set <stream> <0-100>`, `-profile <mode>` | Streams: 0 call, 1 system, 2 ring, 3 media, 4 alarm, 5 notifications. Modes: 0 silent, 1 vibrate, 2 normal |
| `vibrate` | `vibrate <ms>` or a pattern | Vibrate |
| `clear` | `clear` | Clear the screen |
| `restart` | `restart` | Reload the launcher and its settings |
| `exit` | `exit` | Reset the default launcher |
| `help` | `help [command]` | Help |
