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
- New Message flow: keep the pre-FullScreenSearch flow; keyboard must open automatically and launching must work like pre-M3E; fix the three-dot menu overlap. Do not reintroduce `FullScreenSearchBarScaffoldSample`.
- Use the Material 3 `SwitchWithThumbIconSample` pattern for app toggles, showing a check when on and a cross when off.
- Default colors: official Material Design 3 Expressive purple-ish baseline scheme.
- Add a Dynamic Colors / Monet toggle: visible and on by default on supported devices; completely hidden when the device does not support dynamic colors; toggling must update the UI live without restarting the app or activity.
- Keep the Calls and Stories tabs visible in navigation. Medium screens use `ShortNavigationBarWithHorizontalItemsSample` (centered horizontal items) and large screens keep `NavigationRail`; selected destination icons must be filled.
- Donation frequency and similar toggles use `SegmentedButtonSingleSelectSample` (`SingleChoiceSegmentedButtonRow` + `SegmentedButton`).
- Loading indicators use `LoadingIndicatorSample`/`ContainedLoadingIndicatorSample`; pull-to-refresh uses `PullToRefreshWithLoadingIndicatorSample`; the message-search loading indicator uses `ContainedLoadingIndicator`.
- "Auto" chat color follows the active Material theme primary (dynamic primary when Dynamic Colors is enabled and supported, otherwise baseline M3E purple `#6750A4` light / `#D0BCFF` dark), including chat, calls, and similar UI.
- Restore/replace the unwanted Signal Connections logo still used on the Information tab.
- Commit changes in small, focused commits; no code comments; do not touch app functionality or encryption.
