# Signal — Material 3 Expressive (Kotlin Multiplatform)

A **Kotlin Multiplatform (KMP) + Compose Multiplatform** Signal client themed with **Material 3
Expressive** and extended with features ported from **Signal Desktop**. All platforms (Android,
Desktop and iOS) share the same UI in `:common`; the Android app is a thin Compose shell like
nwc-app.

The repository follows the same multi-platform folder layout as
[`nwc-app`](../reference/nwc-app) and [`Bifrost`](../reference/Bifrost) and is built exclusively
through **GitHub Actions** (`.github/workflows/build.yml`).

## Project layout

```
.
├── android/          Thin Android app hosting :common (res/ contains only mipmap launcher icons)
├── common/           Kotlin Multiplatform shared module (Android, JVM/Desktop, iOS)
│   └── src/
│       ├── commonMain/   Compose Multiplatform UI, Material 3 Expressive theme, ported features
│       ├── androidMain/  Android actuals
│       ├── jvmMain/      Desktop actuals
│       ├── iosMain/      iOS actuals + MainViewController
│       └── commonTest/   Reducer / chat folder / account key tests
├── desktop/          Compose Desktop (JVM) application packaged with Conveyor
├── iosApp/           Xcode project embedding the :common "SignalShared" framework
├── core/ lib/ feature/   Legacy Signal Android modules (kept in the repo, excluded from the build)
├── gradle/libs.versions.toml   Single dependency catalog (latest versions)
├── conveyor.conf     Desktop packaging configuration
└── .github/workflows/build.yml Unified CI for Android, Desktop, iOS and GitHub Releases
```

## What changed in this fork

### Material 3 Expressive

Following [m3.material.io/blog/building-with-m3-expressive](https://m3.material.io/blog/building-with-m3-expressive):

* `SignalExpressiveTheme` uses `MaterialExpressiveTheme` with `MotionScheme.expressive()`,
  the extended `Shapes` scale (`largeIncreased`, `extraLargeIncreased`, `extraExtraLarge`) and
  the emphasized typography styles (`headlineSmallEmphasized`, `titleLargeEmphasized`, ...).
* Android, Desktop and iOS all render the shared `SignalExpressiveTheme`; the legacy
  `core/ui` `SignalTheme` (unused by the thin Android shell) was updated to the same theme.
* The shared client showcases expressive components: `ButtonGroup`, `SplitButtonLayout`,
  `ToggleButton`, `LoadingIndicator`, contained loading indicators,
  `LinearWavyProgressIndicator` / `CircularWavyProgressIndicator`, `HorizontalFloatingToolbar`,
  `ShortNavigationBar`, `MaterialShapes` (cookie, clover, heart, burst, sunny, ...) and
  morphing `ButtonDefaults.shapes()` / `IconButtonDefaults.shapes()`.
* Material 3 updated to `1.5.0` on Android (Compose BOM `2026.12.00`) and `1.13.0` on Compose
  Multiplatform.
* The expressive styling lives purely in the UI layer — user-facing copy stays plain and neutral
  like upstream Signal (no "Expressive" wording in app strings).

### Icons from fonts.google.com/icons

All shared UI icons are current **Material Symbols** vector drawables fetched from Google Fonts
(`fonts.gstatic.com/s/i/short-term/release/materialsymbolsoutlined/...`) and stored as Compose
resources in `common/src/commonMain/composeResources/drawable` — the same approach `nwc-app`
uses. Naming follows the repository convention:

* `ic_outline_<name>_24.xml` — outlined style
* `ic_baseline_<name>_24.xml` — filled (baseline) style

### Features ported from Signal Desktop

| Feature | Desktop reference | KMP implementation |
| --- | --- | --- |
| Chat folders (rules, presets, editor, reordering) | `ts/types/ChatFolder.std.ts`, `PreferencesChatFoldersPage`, `PreferencesEditChatFolderPage` | `common/.../feature/chatfolders`, `FoldersScreen`, `ChatFolderEditorScreen` |
| Standalone registration | `ts/components/standaloneRegistration/*` (`PhoneNumber`, `Captcha`, `VerificationCode`, `CreatePIN`, `VerifyPIN`, `ProfileEntry`, `AccountLocked`) | `common/.../feature/registration`, `StandaloneRegistrationScreen` |
| Signal account keys + recovery key formatting | `SignalAccountKeys.dom.tsx`, `formatBackupKeyForDisplay.std.ts` | `common/.../feature/accountkeys`, `AccountKeysScreen` |
| **Sticker Tools** (sticker pack creator + library) | `sticker-creator/` (`DropStage`, `EmojiStage`, `MetaStage`, `UploadStage`, `ShareStage`) | `common/.../feature/stickertools`, `StickerToolsScreen` |
| **Windows push notifications** (native WinRT toasts) | `app/WindowsNotifications.main.ts`, `app/renderWindowsToast.std.tsx` | `common/.../notifications` (`WindowsToastRenderer`, `PlatformNotifications`) + desktop AWT tray fallback |
| Pinned message bar, split send button, message actions toolbar | `PinnedMessagesBar`, `CompositionArea` | `ChatScreen` |
| Material 3 Expressive component gallery | Signal Desktop Storybook fixtures | `ExpressiveShowcaseScreen` |

#### Sticker Tools

Settings -> **Sticker Tools** (or the "Create pack" / "My packs" tabs) opens the sticker pack
creator ported from Signal Desktop's `sticker-creator`:

* Five stages with an expressive wavy progress bar: add stickers, pick an emoji for every
  sticker, set pack title/author, review, upload (simulated with `LinearWavyProgressIndicator`)
  and share.
* Validation matches the Desktop tool: 1-200 stickers, 512x512 artwork under 300 KB, title and
  author required, max 50 characters each.
* Publishing generates deterministic Signal sticker pack ids / keys and a
  `https://signal.art/addstickers/#pack_id=...&pack_key=...` share link (copy to clipboard),
  and the pack can be installed, hidden, shared or deleted from **My packs**.

#### Push notifications on Windows (and macOS/Linux/iOS)

* Incoming messages that arrive while a chat is closed and notifications are enabled raise a
  native notification (`SignalExpressiveApp` watches the conversations `StateFlow`).
* On **Windows** the desktop client renders Signal Desktop's `ToastText02` toast XML
  (`WindowsToastRenderer.renderToastXml`) with the `Notification.IM` sound and displays it
  through WinRT `ToastNotificationManager` from PowerShell, using the same template as
  `renderWindowsToast.std.tsx`.
* On macOS/Linux the AWT tray notification is used, and on iOS `UNUserNotificationCenter`.
* Settings -> Notifications -> **Send test notification** sends a toast on demand; the bell
  icon in the Chats toolbar simulates an incoming message so you can verify delivery.

### Android shell (nwc-app layout)

* `android/` is a minimal Compose Multiplatform launcher module — `MainActivity` simply calls
  `SignalExpressiveApp()` from `:common`, and its manifest only declares the launcher activity.
* `android/src/main/res` contains **only** `mipmap-*` launcher icons: legacy round
  `ic_launcher.png`, adaptive layers (`ic_launcher_background/foreground/monochrome.png`) and
  `mipmap-anydpi-v26/ic_launcher.xml`, generated from the shared `icons/` artwork.
* The legacy Signal Android app code, resources, benchmark/test modules and library modules are
  no longer part of the Gradle build (`settings.gradle.kts` only includes `:android`, `:common`
  and `:desktop`); the old module folders remain on disk untouched.

### Billing and Google removal

* **Google Play Billing is gone**: the `lib/billing` module and the
  `com.android.billingclient:billing-ktx` dependency were deleted, `BillingApi.Empty` /
  `OneTimePurchaseApi.Empty` are returned at the dependency-provider call sites, and the
  Play Store subscription helper is a no-op.
* Google Play Services' `ProviderInstaller` and Play Core `SplitCompat` startup hooks were
  removed, `PlayServicesUtil` now reports Play Services as unavailable without importing GMS,
  and Google Pay environment constants / Firebase Installations usage were dropped from the
  privacy and environment helpers.
* The shared KMP client (`common`, `desktop`, `iosApp`) has **zero** Google Play, Firebase,
  billing or payment dependencies.
* Remaining upstream Android integrations that still need a larger migration before they can
  be removed without breaking Signal Android: FCM push (WebSocket-only mode is already supported
  by the app), Google Maps/Places for location sharing, Play Core language splits in
  `lib/locale`, Google Password Manager (`lib/password-manager`), Google Pay/Stripe checkout UI
  and MobileCoin payments. The Gradle catalog keeps their entries only because the upstream
  Android sources still compile against them.

### Latest dependencies

`gradle/libs.versions.toml` (plus `gradle/lint-libs.versions.toml`) has been refreshed to
current releases, including:

* Kotlin `2.5.0`, Android Gradle Plugin `9.5.3`, build tools `37.0.0`, NDK `31.0.16996043`
* Compose Multiplatform `1.13.0`, Material 3 `1.13.0` (Android Material 3 `1.5.0`), Compose BOM
  `2026.12.00`
* libsignal `0.110.0`, RingRTC `2.79.0`, MobileCoin SDK `6.1.7`, Glide `5.0.10`
* AndroidX (Activity `1.13.1`, Lifecycle `2.11.1`, Media3 `1.11.2`, Navigation `2.10.2`,
  Navigation 3 `1.2.2`, Paging `3.5.3`, Window `1.5.1`, ...), CameraX `1.7.0`
* OkHttp `5.5.1`, Okio `3.19.0`, kotlinx-coroutines `1.11.0`, kotlinx-serialization `1.13.0`
* ktlint `15.0.1`, KSP `2.3.16`, Robolectric `4.18.1`, MockK `1.14.13`

### Tests & benchmarks removed

All benchmark, baseline-profile, screenshot, instrumentation and unit-test infrastructure was
removed from the Signal Android project to keep the fork lean:

* Deleted modules: `benchmark`, `baseline-profile`, `microbenchmark`, `language-split-tests`,
  `screener`, `demo/*`, `fast-lint`.
* Deleted every `src/test`, `src/androidTest`, `src/testFixtures`, `src/screenshotTest*`,
  `src/testShared` and `src/benchmarkShared` directory, plus the `test-libs` /
  `benchmark-libs` Gradle catalogs, screenshot/benchmark plugins, Firebase Test Lab tasks,
  benchmark build types and test-only dependencies.
* The only remaining tests are `common/src/commonTest` (pure Kotlin state machines for chat
  folders, standalone registration, account keys, Sticker Tools and Windows toast rendering),
  run with `./gradlew :common:jvmTest`.

> Dependency verification metadata (`gradle/verification-metadata.xml`) is intentionally not
> shipped while dependencies are being upgraded. Regenerate it before enabling strict
> verification: `./gradlew updateVerificationMetadata`.

### KMP targets and app icons

* `:common` targets `androidLibrary`, `jvm` (desktop) and `iosArm64` / `iosSimulatorArm64`
  (static framework `SignalShared`).
* `desktop/src/jvmMain/resources/icon.icns` (macOS), `icon.ico` (Windows) and `icon.png`
  (Linux/window icon) are taken from the repository-level `icons/` folder.
* `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset` contains the complete `icons/ios` icon set.

## Building

```bash
# Shared module tests (JVM)
./gradlew :common:jvmTest

# Desktop application (runs on JVM)
./gradlew :desktop:run
./gradlew :desktop:packageDistributionForCurrentOS

# Signal Android (github distribution, prod environment, release)
./gradlew :android:assembleRelease
```

On Android the shared Material 3 Expressive client can be launched directly:

```bash
adb shell am start -a android.intent.action.VIEW -d "sgnl://expressive"
```

### CI / Releases

`.github/workflows/build.yml` builds all three platforms on GitHub Actions:

1. **android** — runs `:common:jvmTest`, assembles and signs `:android:assembleRelease`.
2. **desktop** — builds `:desktop:build` and packages installers with Conveyor
   (`conveyor.conf`, icons for Windows/macOS/Linux).
3. **ios** — builds the unsigned `Signal-ios.ipa` with `xcodebuild`.
4. **release** — publishes the `release` GitHub Release, generates `update.json` and deploys
   GitHub Pages.

Signing secrets: `KEYSTORE_FILE` (base64), `KEYSTORE_PASSWORD`, `KEYSTORE_ALIAS` for Android and
`SIGNING_KEY` for Conveyor.

## Contributing
Signal Android source remains the authoritative implementation of the Signal protocol on
Android. The `:common` client is designed so `SignalRepository` can be backed by the real
Signal database / libsignal stack without changing the screens. See [CONTRIBUTING.md](CONTRIBUTING.md).

# Legal things
## Cryptography Notice

This distribution includes cryptographic software. The country in which you currently reside may have restrictions on the import, possession, use, and/or re-export to another country, of encryption software.
BEFORE using any encryption software, please check your country's laws, regulations and policies concerning the import, possession, or use, and re-export of encryption software, to see if this is permitted.
See <http://www.wassenaar.org/> for more information.

The U.S. Government Department of Commerce, Bureau of Industry and Security (BIS), has classified this software as Export Commodity Control Number (ECCN) 5D002.C.1, which includes information security software using or performing cryptographic functions with asymmetric algorithms.
The form and manner of this distribution makes it eligible for export under the License Exception ENC Technology Software Unrestricted (TSU) exception (see the BIS Export Administration Regulations, Section 740.13) for both object code and source code.

## License

Copyright 2013 Signal Messenger, LLC

Licensed under the GNU AGPLv3: https://www.gnu.org/licenses/agpl-3.0.html

Google Play and the Google Play logo are trademarks of Google LLC.
Material Symbols icons are provided by Google under the Apache License 2.0.
