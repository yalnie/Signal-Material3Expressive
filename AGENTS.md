# Project instructions

- This repository is a fork of Signal Android. Keep all Signal functionality, encryption, protocol, storage and networking behaviour untouched. UI work only.
- The UI must use Material Design 3 Expressive libraries: Material Components for Android `Theme.Material3Expressive.*` themes/widgets, Compose Material 3 `MaterialExpressiveTheme` with expressive motion, shapes, colors and typography, and Material Symbols Rounded icons from Google Fonts.
- Do not add a separate test app, component gallery, fake chat client or KMP shell. The real Signal Android app is the product.
- User-facing copy must not contain "Expressive" branding.
- Do not add comments to code. Keep code idiomatic and consistent with the surrounding project.
- Make commits human readable and focused. Do not rewrite or reset existing history.
- Ask the user when something is ambiguous instead of guessing.
- Build and verify through GitHub Actions (`.github/workflows/build.yml`); keep the application id `org.thoughtcrime.securesms`.

## Active UI follow-up

- Icon overrides: `enhanced_encryption` -> `send`; `fingerprint` -> `verified_user`.
- Restore the original pre-M3E `ic_signal_connections` artwork, then make only that logo bolder so it matches the weight of the other icons without otherwise changing it.
- Main Menu New Message and Camera buttons: rounded-rectangle expressive shapes instead of circular.
- New Message flow: use the Material 3 `FullScreenSearchBarScaffoldSample` pattern; keyboard must open automatically and launching must work like pre-M3E; fix the three-dot menu overlap.
- Use the Material 3 `SwitchWithThumbIconSample` pattern for app toggles.
- Default colors: official Material Design 3 Expressive purple-ish baseline scheme.
- Add a Dynamic Colors / Monet toggle: visible and on by default on supported devices; completely hidden when the device does not support dynamic colors.
- Commit changes in small, focused commits; no code comments; do not touch app functionality or encryption.
