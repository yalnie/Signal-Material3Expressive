# Signal — Material 3 Expressive

A fork of [Signal Android](https://github.com/signalapp/Signal-Android) whose interface is built
with **Material Design 3 Expressive**. All messaging, calling, encryption, storage and networking
code stays Signal's own; this fork only changes the UI layer.

## What is themed

- Material Components for Android `Theme.Material3Expressive.Light` / `.Dark` themes with the
  expressive widget set (buttons, FABs, toolbars, navigation, search, bottom sheets, dialogs,
  sliders, progress and loading indicators, snackbars).
- Compose `MaterialExpressiveTheme` with `MotionScheme.expressive()`, the expanded expressive
  shape scale, emphasized typography and a Material 3 Expressive color scheme based on Signal blue.
- Material Symbols Rounded icons from Google Fonts across the app chrome, navigation, actions and
  Compose screens.
- Signal's existing screens, routes, activities and features are kept as-is.

## Build

The project is the standard Signal Android Gradle build. CI (`.github/workflows/build.yml`) builds
and signs the `githubProdRelease` variant and publishes the APKs to the rolling `release` tag and
GitHub Pages update manifest.

```
./gradlew :android:assembleGithubProdRelease
```

Application id: `org.thoughtcrime.securesms`.
