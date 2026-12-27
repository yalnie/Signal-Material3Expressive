# Project instructions

- This repository is a fork of Signal Android. Keep all Signal functionality, encryption, protocol, storage and networking behaviour untouched. UI work only.
- The UI must use Material Design 3 Expressive libraries: Material Components for Android `Theme.Material3Expressive.*` themes/widgets, Compose Material 3 `MaterialExpressiveTheme` with expressive motion, shapes, colors and typography, and Material Symbols Rounded icons from Google Fonts.
- Do not add a separate test app, component gallery, fake chat client or KMP shell. The real Signal Android app is the product.
- User-facing copy must not contain "Expressive" branding.
- Do not add comments to code. Keep code idiomatic and consistent with the surrounding project.
- Make commits human readable and focused. Do not rewrite or reset existing history.
- Ask the user when something is ambiguous instead of guessing.
- Build and verify through GitHub Actions (`.github/workflows/build.yml`); keep the application id `org.thoughtcrime.securesms`.
