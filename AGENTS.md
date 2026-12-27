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
- Keep the Chats, Calls, and Stories tabs visible in bottom navigation. Small screens use `ShortNavigationBarSample` in portrait and `ShortNavigationBarWithHorizontalItemsSample` in landscape; medium screens use the horizontal sample; large screens keep `NavigationRail`; selected destination icons must be filled.
- Donation frequency and similar toggles use `SegmentedButtonSingleSelectSample` (`SingleChoiceSegmentedButtonRow` + `SegmentedButton`).
- Loading indicators use `LoadingIndicatorSample`/`ContainedLoadingIndicatorSample`; pull-to-refresh uses `PullToRefreshWithLoadingIndicatorSample`; the message-search loading indicator uses `ContainedLoadingIndicator`.
- "Auto" chat color follows the active Material theme primary (dynamic primary when Dynamic Colors is enabled and supported, otherwise baseline M3E purple `#6750A4` light / `#D0BCFF` dark), including chat, calls, and similar UI.
- Restore/replace the unwanted Signal Connections logo still used on the Information tab.
- Every custom Compose host/view must be wrapped in `SignalTheme`; do not leave default Material purple in recipient search, member labels, call controls, or other Compose surfaces when Dynamic Colors is on.
- Off switches must show the cross thumb icon by default (visible icon color, not the thumb color).
- The New Message search field must be a normal text field that allows the soft keyboard to open; `SearchBar` disables platform text input, so do not wrap it in `SearchBar` when using a raw `TextField`.
- The username discriminator field must be wide enough to tap and edit its digits.
- Automatic chat bubble color uses Dynamic Colors when enabled and supported; with Dynamic Colors off it uses default M3 purple, using readable dark containers in dark mode.
- Changing Dynamic Colors must refresh colors like a light/dark theme change across all open activities, not only settings.
- Message delivery status icons use the original Signal check-circle and double check-circle artwork, not Material Symbols done/done_all.
- Add a Push service row/menu at the bottom of the notifications settings screen with three choices: Firebase Cloud Messaging (default if usable), UnifiedPush (MollySocket-backed, register with a distributor; show an install alert if no distributor is installed), and Signal Background Connection (enable staying connected in background and request battery optimization exemption). Use an install alert for unavailable FCM instead of an unavailable label. Keep original Signal FCM support working when Google Play Services is installed. Do not keep Signal background connection running while UnifiedPush is active.
- GIF loading states use `ContainedLoadingIndicator`.
- Show the username discriminator (`00` placeholder) from first launch in both username screens. Keep Chats, Calls, and Stories visible in the bottom navigation.
- Bottom navigation uses `ShortNavigationBarSample` on small portrait screens, `ShortNavigationBarWithHorizontalItemsSample` on small landscape and medium screens, with `NavigationRail` on large screens.
- Commit changes in small, focused commits; no code comments; do not touch app functionality or encryption.
