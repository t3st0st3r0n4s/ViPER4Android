# ViPER preset widget

Independent Android home-screen preset widget for ViPER4Android. Development stage P03. The application ID is `com.llsl.viperwidget`; it does not contain ViPER4Android, audio processing, its database or service. GPLv3 license retained from ViPER4Android.

Extracted from [the integrated reference](https://github.com/t3st0st3r0n4s/ViPER4Android/tree/feature/preset-widget-upstream-2.1.2). The original widget preview, settings and layouts are retained; the standalone configuration has a Material card replacement for the original shared DialogCard component. Visual parity has not been qualified.

Requires ViPER4Android with the [preset control API](https://github.com/t3st0st3r0n4s/ViPER4Android/tree/feature/preset-control-api) and the user-granted CONTROL_PRESETS permission. No change to that branch is required. The first extraction uses only get_presets, get_state and apply_preset. Matching is structural JSON 2.1 comparison excluding name and createdAt; legacy/incomplete preset normalization is not yet qualified. It refreshes after selection and system widget updates; automatic external-change refresh remains P04/P05.

## Build

JDK 21, Gradle 9.7.1 and Android SDK 37.2:

```sh
gradle :app:assembleDebug
```

CI builds an independent debug APK. A dedicated repository can be created later from this clean project tree; this staging branch contains no upstream app sources. No release or device qualification is claimed yet.
