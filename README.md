# ![](./img/readme-icon.png) Unit Converter

Exact unit conversions with converters you can edit. One app for Android and for the browser.

**[Open the web app](https://adam-zielonka.github.io/unit-converter/)** ·
**[Download for Android](https://github.com/adam-zielonka/unit-converter/releases)** ·
[Changelog](CHANGELOG.md)

<p>
  <img src="./img/readme/converter.png" alt="Converting kilometers to miles" width="24%">
  <img src="./img/readme/units.png" alt="List of units with search" width="24%">
  <img src="./img/readme/dark.png" alt="Temperature converter in the dark theme" width="24%">
  <img src="./img/readme/editor.png" alt="Editing a unit with a formula" width="24%">
</p>

![The wide layout: converters, the conversion and the value in every unit](./img/readme/desktop.png)

## What it does

- **Exact results.** Numbers are fractions of arbitrary size, not floating point: 1 ft is 12 in, not 12.000000000000002. A result is rounded only for display, and then it is marked with `≈`.
- **16 converters, 193 units**: length, area, volume, mass, temperature, speed, time, data, data transfer rate, power, energy, pressure, force, angle, frequency and fuel consumption.
- **16 languages**: Czech, German, English, Spanish, French, Italian, Dutch, Polish, Portuguese, Slovak, Swedish, Turkish, Ukrainian, Japanese, Simplified Chinese and Korean, for the interface and for every unit name. See [Translating](docs/translating.md).
- **Your own converters.** Add a unit by its factor ("1 ft in m: 0.3048") or by a formula as you would write it (`°C = (°F - 32) * 5/9`). The app checks it while you type. Converters are plain [JSON files](docs/converter-format.md) that can be exported and imported; the editor shows them with colored syntax, as JSON or as YAML.
- **Type on either side**, see the value in every unit at once, search units, copy results, use a hardware keyboard.
- **Light and dark themes**, wallpaper colors on Android 12 and newer, layouts from phones to desktop browsers.
- **Private.** No accounts, nothing leaves the device. The Android app has no permissions and no network access; the web version loads only its own files, except that characters its font lacks (Japanese, Chinese, Korean, emoji) are fetched from Google Fonts when first shown.

## Install

- **Browser:** https://adam-zielonka.github.io/unit-converter/ (needs WebAssembly GC: a browser from 2024 or newer).
- **Android 7.0 or newer:** download the APK from [GitHub Releases](https://github.com/adam-zielonka/unit-converter/releases) and verify it with the attached `SHA256SUMS`.

Version 2 updates version 1.1.28 from GitHub Releases in place and carries its settings and your own
converters over. An older installation from Google Play was signed with a different key: export your
converters there, uninstall it, then install version 2 and import them.

## Project structure

| Path | Contents |
|---|---|
| [`core`](core) | The engine, without any interface: exact arithmetic, the expression parser, the converter model and file format, number formatting, import from version 1. Kotlin Multiplatform (JVM, WebAssembly). |
| [`shared`](shared) | The interface in Compose Multiplatform, the application state and what differs per platform (storage, files, system colors). |
| [`androidApp`](androidApp) | The Android application: an activity, the launcher icon and the reader of version 1 data. |
| [`webApp`](webApp) | The web application: the page that hosts the WebAssembly build. |
| [`converters`](converters) | The built-in converters, in the same format as user files. They are embedded at build time. |
| [`legacy/v1-converters`](legacy/v1-converters) | The converters of version 1, kept as test data for the import. |
| [`docs`](docs) | The [converter file format](docs/converter-format.md) and the [audit of version 1](docs/audit-v1.md). |
| [`tools`](tools) | Generators for the icons and color palettes, and the device smoke test. |

To add or correct a built-in unit, edit the file in `converters/` and add its reference value to
`CatalogReferenceTest`; a test fails for every unit without one.

## Build

Requirements: JDK 21 and the Android SDK (Platform 37.1, Build Tools 37.0.0) with `ANDROID_HOME` set
or `sdk.dir` in `local.properties`. Gradle comes with the wrapper.

```sh
# Every test: the engine on JVM and WebAssembly, the interface on JVM
./gradlew :core:jvmTest :core:wasmJsNodeTest :shared:jvmTest

# Android: debug APK in androidApp/build/outputs/apk/debug
./gradlew :androidApp:assembleDebug

# Web: development server with live reload
./gradlew :webApp:wasmJsBrowserDevelopmentRun

# Web: static site in webApp/build/dist/wasmJs/productionExecutable
./gradlew :webApp:wasmJsBrowserDistribution
```

The interface tests draw with Skia and need `libGL` (`apt install libgl1`) even without a display.

`tools/smoke-test.sh <directory with an APK>` installs the app on a connected device or emulator
and checks a conversion end to end. CI runs it on Android 7.0 and Android 15.

## Releases

The version is `app.version` in [`gradle.properties`](gradle.properties), for example `2.0.0`, `2.0.0-beta.4` or `2.0.0-rc.1`.
To publish it:

1. Set `app.version` and add a section for it to [`CHANGELOG.md`](CHANGELOG.md).
2. Merge to `main`. CI publishes the web app to GitHub Pages.
3. Push the tag `v<version>`. CI builds the signed APK, checks that the tag matches the version and that the
   APK carries the release signature, runs the smoke test (including an update from 1.1.28) and creates the
   GitHub Release with the APK, `SHA256SUMS` and the changelog section. A version with a suffix is published as a pre-release.

Release builds use these repository Actions secrets:

- `ANDROID_KEYSTORE_BASE64`: base64-encoded release keystore (PKCS12).
- `ANDROID_KEYSTORE_PASSWORD`: keystore password.
- `ANDROID_KEY_ALIAS`: signing key alias.
- `ANDROID_KEY_PASSWORD`: signing key password.

Keep a secure backup of the keystore and passwords. Reuse the same key for future releases so Android can
install updates. Signing secrets are only used for tag builds; other builds sign with the debug key.

## Credits

Icons are [Material Symbols](https://fonts.google.com/icons) by Google, licensed under the
[Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0). The color palettes are generated with
[Material Color Utilities](https://github.com/material-foundation/material-color-utilities).
YAML is read and written by [snakeyaml-engine-kmp](https://github.com/krzema12/snakeyaml-engine-kmp) (Apache License 2.0).

## License

MIT
