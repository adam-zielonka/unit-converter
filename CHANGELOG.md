# Changelog

## 2.0.0-beta.5 - 2027-01-01

- A conversion that divides by zero shows `∞` instead of the words "Not defined": 0 l/100 km is infinitely many miles per gallon. This is what the fuel consumption converter shows before a number is typed.

## 2.0.0-beta.4 - 2027-01-01

- The text of a converter is shown with colored syntax: keys, texts, numbers and comments are told apart at a glance.
- **Edit as JSON** has a switch to YAML. Switching rewrites the text in the other notation, and the app remembers which one you use. See [YAML](docs/converter-format.md#yaml).
- **Import from file** reads YAML files too. Files are still exported as JSON.
- A mistake in the text is reported with what the reader found, including the line in YAML.
- The keyboard no longer corrects words or capitalizes letters while the text of a converter is typed.

## 2.0.0-beta.3 - 2027-01-01

- 79 more icons for your own converters, 100 in all: electricity, light, sound, weather, travel, sport, health, money, food and more. The names are listed in [the file format](docs/converter-format.md#icons).
- The editor shows two rows of icons and the rest on request, so the list of units stays close.

## 2.0.0-beta.2 - 2026-12-31

- Fourteen more languages: Czech, German, Spanish, French, Italian, Dutch, Portuguese, Slovak, Swedish, Turkish, Ukrainian, Japanese, Simplified Chinese and Korean. The interface and the names of all 193 built-in units are translated; the language follows the system and can be changed in the settings. These translations were made with the help of an AI model, see [Translating](docs/translating.md) for how to correct them.
- A converter file can give a standard prefix another name on one unit (`{"symbol": "k", "name": {"es": "kiló"}}`), for languages where prefix + name is not the right word.
- Web: a number can be typed right after the page has loaded on a slow connection too; the page no longer has to be clicked first.

## 2.0.0-beta.1 - 2026-12-31

Version 2 is a rewrite: a new engine, a new interface and a web version.
See [the audit of version 1](docs/audit-v1.md) for the reasoning behind the changes.

### Results that change

- Conversions are exact. `1 ft` is `12 in`, not `12.000000000000002`; rounding happens only for display, and a rounded result is marked with `≈`.
- The knot is 1.852 km/h (it was ten times too large).
- The ounce is exactly 1/16 lb.
- `kB`, `MB`, `GB` are powers of 1000; the powers of 1024 are `KiB`, `MiB`, `GiB`.
- Miles per hour is `mph` (was `mi`), the minute is `min` (was `m`).

### New

- Seven more converters: pressure, energy, force, angle, frequency, data transfer rate and fuel consumption. 16 converters and 193 units in all, each with an English and a Polish name.
- A web version of the same app, at https://adam-zielonka.github.io/unit-converter/.
- Light and dark themes, colors from the wallpaper on Android 12 and newer, layouts for phones, landscape, tablets and desktops.
- Either value can be typed; the other one follows. A list shows the value in every unit at once.
- Search in the unit list, a copy button, hardware keyboard support.
- Precision from 6 to 15 significant digits, optional digit grouping.
- A new converter editor on one screen: factors and formulas as you would write them (`°C = (°F - 32) * 5/9`), checked while you type; standard prefixes from a list; changing the base unit recalculates the others.
- A simpler [file format](docs/converter-format.md) for converters. Files of version 1 are still imported.
- Converters can be reordered, hidden, duplicated and restored to the original.

### Changed

- Android 7.0 or newer is required (was 4.0.3).
- The app asks for no permissions; files are opened and saved through the system file picker.
- Settings and your own converters from version 1 are carried over on the first start. Built-in converters you never changed are replaced by the corrected ones.
- Rewritten in Kotlin with Compose Multiplatform.

## 1.1.28 - 2026-10-20

- Maintenance release from GitHub Releases with a dedicated signing key.
