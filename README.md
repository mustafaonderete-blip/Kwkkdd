# Totally Not Fake Gilla Mobile

An original, offline Android locomotion prototype made with Kotlin and Jetpack Compose. It uses two touch joysticks as virtual hands, with momentum, drag, jumping, a simple perspective arena, and basic obstacle collisions.

## Open and build
1. Install Android Studio (a current stable release) and its Android SDK Platform 35.
2. Open this folder in Android Studio.
3. Allow Gradle to sync. Use JDK 17 (Android Studio's embedded JDK is suitable).
4. Connect an Android phone or create an emulator with API 23 or newer. Landscape orientation is requested automatically.
5. Press Run, or use **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

Command-line build (after installing Gradle and Android SDK):

```bash
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Controls
- Drag the left joystick to move the left virtual hand.
- Drag the right joystick to move the right virtual hand.
- While a hand is held out, it pushes the player in the opposite direction and momentum carries after release.
- Push both sticks down to jump.
- Tap PAUSE / RESUME. Android Back also toggles pause while playing.

## Compatibility
- Minimum Android: 6.0 (API 23).
- Compile / target SDK: 35.
- Kotlin: 2.0.21.
- Android Gradle Plugin: 8.7.3.
- Java bytecode target: 17.
- Intended for landscape phones and tablets.

## Prototype scope
This is a playable starting point, not a full online GILLA port. It has no multiplayer, accounts, store, official GILLA assets, or network services. The movement and collision model is deliberately self-contained and can be tuned in `MainActivity.kt`.
