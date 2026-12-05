# Rain World on Android

This independent Android prototype lets you explore three connected Rain World rooms with a touch-controlled test character. The build reads terrain, camera images and shortcut connections from your own copy of the game. Version 0.6 covers 16 camera views across three rooms.

## What works

| Feature | Verification |
| --- | --- |
| Move, jump, land and follow the fall through all five views of `WORA_START` | Tested on an Android phone. The terrain overlay can be toggled during play. |
| Travel between `WORA_START` and `WORA_DESERT11` | Confirmed on the phone. |
| Cross the tower in `WORA_DESERT11` and reach `WORA_DESERT3X` | The route and return passed a local simulation. Device verification of the third room is pending. |

Use the arrows to move and **Jump** to clear a ledge. Blue circles mark shortcuts within a room. Green circles lead to another room. Move close to a circle and tap **Enter**. **Restart fall** returns the test character to the top of the starting room.

The prototype uses its own movement physics, static lighting and precomputed room colors. The original player, creature simulation, saves and campaign progression remain future work. Full Downpour and The Watcher campaigns have yet to be validated.

## Build a debug APK

The Linux build targets Android 7 and later. It uses Bash, Python 3, JDK 17 or later, the Eclipse JDT batch compiler, a native `aapt`, `android-framework-res`, Android SDK Platform 36 and Build Tools 35.0.0. The script expects the compiler at `/usr/share/java/eclipse-jdt-core-compiler-batch.jar`. Set `ANDROID_FRAMEWORK_RES` if the framework resource APK is installed somewhere other than `/usr/share/android-framework-res/framework-res.apk`.

1. Zip the **contents** of `RainWorld_Data/StreamingAssets` from your own installation with The Watcher data. The tested data format is v1.11.8. The archive root must contain `mods/watcher/`, including palette 69, the WORA world map, room files and numbered camera images.
2. Use a local Android debug keystore with the standard debug alias and password. Android Studio normally creates one during a debug build. To create one if needed, run:

   ```sh
   mkdir -p ~/.android
   test -e ~/.android/debug.keystore || keytool -genkeypair -keystore ~/.android/debug.keystore \
     -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
     -storepass android -keypass android -dname 'CN=Android Debug'
   ```

3. From the repository root, run:

   ```sh
   export ANDROID_HOME=/path/to/android-sdk
   export ROOM_ARCHIVE=/path/to/your-game-data.zip
   bash prototype/android-room/build.sh
   ```

The script traces connections, colors the camera images, compiles Java to DEX and verifies the APK signature. The default output is `prototype/android-room/WORA_START-0.6.apk`. Set `APK_OUTPUT` to a different absolute path to keep another build. The generated APK contains assets from your local copy of the game.

## Source guide

- [Android prototype](prototype/android-room/) includes the Activity, Canvas renderer, movement physics and build script.
- [Import tools](prototype/tools/) read room data, shader sources and input axes. A comparison tool checks serialized Unity objects across versions. Each tool accepts `--help`.
- [Unity editor tools](prototype/Assets/Editor/) inspect the starting room and prepare Android shaders in Unity 2020.3.45f1. The Java prototype builds independently.
- [Unity manifest hook](unity/Assets/Editor/) and [Android activity adapter](android/controls/smali/org/) are an experimental integration that depends on a locally recovered touch overlay. Runtime testing is pending.

The repository tracks an explicit list of source and configuration files. Game installations, imported assets, the recovered overlay, comparison data, signing keys and APKs stay local.
