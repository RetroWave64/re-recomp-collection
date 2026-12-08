# re-recomp-collection

One Android app for the AYN Thor that holds the games of the recomp projects:

- [re2-recomp](https://github.com/RetroWave64/re2-recomp): Resident Evil 2 (Leon, Claire)
- [re3-recomp](https://github.com/RetroWave64/re3-recomp): Resident Evil 3 and The Mercenaries

The app opens on a list of the games. Each game then has the same start screen, tracker
(on the Thor's bottom screen) and controls as in its own app.

This repository contains the launcher and the packaging only. Each game's code stays in its own
repository and is built there. Neither this repository nor the games' contain game code or
data. Not affiliated with or endorsed by Capcom. Resident Evil is a trademark of Capcom. MIT
license (LICENSE).

## How it fits together

- This build takes each game's Java from its repository as it is, and its native libraries
  from that repository's `build/jniLibs`. Only one copy of SDL2 goes in: both games build the
  same SDL 2.32.10.
- Each game runs in its own process (`:re2`, `:re3`), because a process holds one SDL and one
  game.
- Each game keeps its files, saves and settings in its own subfolder of the app's folder:
  `Android/data/com.rethor.collection/files/re2` and `.../re3`. The game repositories support
  this through `GameFiles` and `BuildConfig.GAME_SUBDIR`, which their own apps leave empty, and
  `RE2_DIR` / `RE3_DIR` for the native side.

## Building

The APK holds the games' code, recompiled from your own exes, so it is for your own devices only.

1. Clone this repository next to `re2-recomp` and `re3-recomp`, or set `RECOMP_PROJECTS` to the
   folder that holds them.
2. In each game's repository, follow its README up to its native libraries:
   `sh tools/build_android.sh`, after lifting its exes with `tools/lift.py`.
3. In `android/`, with `JAVA_HOME` (JDK 17) and `ANDROID_HOME` set, run `gradle assembleDebug`.
   The APK is `android/app/build/outputs/apk/debug/app-debug.apk`.

## Putting the games on the device

Open a game from the list. The first time, its setup screen asks for that game's GOG folder, as
in its own app. If a game's own app already holds the files, you can copy them over with adb
instead:

    adb shell cp -r /sdcard/Android/data/com.re2thor.game/files/<file or folder> /sdcard/Android/data/com.rethor.collection/files/re2/

Use `re3` and `com.re3thor.game` for Resident Evil 3. Saves are only in a game's `Saves`
(RE2) or `saves` (RE3) folder, so copy those too if you want them.

Don't share the APK, or anything in `build/`: they contain the games.
