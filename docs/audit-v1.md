# Audit of Unit Converter 1.1.28

This is the review that preceded version 2. It lists what was found in 1.1.28 and what version 2
does about it. Findings marked **wrong result** changed what the app displays.

## Conversions

| # | Finding | In 1.1.28 | In 2.0 |
|---|---|---|---|
| 1 | **Wrong result.** The knot was defined as 5.1444 m/s, ten times too large and rounded. | 1 kn = 18.52 km/h | 1 kn = 1.852 km/h, defined exactly as 1852/3600 m/s |
| 2 | **Wrong result.** The ounce was 28.34952981 g, inconsistent with the pound (453.59237 g). | 1 lb = 15.99999622709792 oz | 1 lb = 16 oz; the ounce is exactly 1/16 lb |
| 3 | **Wrong result.** Boiler horsepower, hp(S), was 9812.5 W; its defining value is 9809.5 W. | hp(S) off by 3 W | 9809.5 W; metric and mechanical horsepower are written as their definitions (75 kgf·m/s, 550 ft·lbf/s) |
| 4 | **Wrong result.** All arithmetic was done in `double`, so exact relations came out with noise. | 1 ft = 12.000000000000002 in; 3 ft = 1.0000000000000002 yd; 1 l = 1000.0000000000001 ml; 300 K = 26.850000000000023 °C | Exact rational arithmetic: 12 in, 1 yd, 1000 ml, 26.85 °C |
| 5 | **Wrong result.** KB, MB, GB were powers of 1024 but named kilo-, mega-, gigabyte. | 1 MB = 1024 KB | kB, MB, GB are powers of 1000; KiB, MiB, GiB powers of 1024, as in IEC 80000-13 |
| 6 | The only year was 365 days, and there was no month. | no average year | A 365-day year, the average (Gregorian) year of 365.2425 days and the average month |
| 7 | Symbol collisions: `mi` for miles per hour, `m` for minute. | ambiguous lists | `mph`, `min` |
| 8 | Two different characters were used for micro (`µ` U+00B5 and `μ` U+03BC). | the same prefix under two symbols | One micro sign; both spellings are read |
| 9 | Polish names: "stopa sześcienny" (wrong gender); the Power converter had no Polish names at all. | mixed languages | Every built-in unit has an English and a Polish name; a test enforces it |
| 10 | Changing the sign and deleting a digit parsed the typed number into a `double` and printed it again. | typed digits could change | The typed text is edited as text |
| 11 | The decimal separator setting was not applied consistently. | mixed separators | One setting for the input, the results and the keypad |

The exactness of version 2 is checked by tests: every built-in unit is compared against a published
reference value (about 240 values computed independently), and every pair of units of every converter
converts there and back to exactly the starting number.

## Data safety

| # | Finding | In 2.0 |
|---|---|---|
| 12 | On start, if a preference flag was missing, the app deleted every file in its storage, including the user's own converters, and recreated the defaults. | Nothing is deleted on start. Built-in converters are part of the app; only the user's changes are stored. |
| 13 | The order of converters depended on the order in which the file system listed files. | The order is stored and can be changed. |
| 14 | The app requested read and write access to all shared storage to import and export files. | No permissions. Files are opened and saved through the system file picker. |
| 15 | Imported converter files were not validated. | Files are validated on import and in the editor, and each problem is named. Files over 1 MB are refused. |

## Platform

| # | Finding | In 2.0 |
|---|---|---|
| 16 | Java 8, Android support libraries 28, Android Gradle Plugin 4.2.2, Gradle 6.7.1, target SDK 28 (Android 9). | Kotlin 2.5, Compose Multiplatform 1.13, Android Gradle Plugin 9.5, Gradle 9.9, target SDK 37 |
| 17 | Minimum Android 4.0.3 (API 15). | Minimum Android 7.0 (API 24), which current libraries require |
| 18 | No dark theme and no edge-to-edge layout; one layout for every screen size. | Light and dark themes, wallpaper colors on Android 12+, layouts for phones, landscape, tablets and desktop browsers |
| 19 | Five Gradle modules, one test file. | Two library modules and two thin app modules; 124 engine tests on JVM and WebAssembly and 21 interface tests |

## Editing converters

| # | Finding | In 2.0 |
|---|---|---|
| 20 | Ten screens to edit a converter. A unit was described by `one`, `shift`, `shift2` and `expBase` (α, Δ₁, Δ₂ in the old README), a prefix by an exponent and a `position` offset that moved it in the list. | One screen. A unit is a symbol, a name and either a factor ("1 ft in m") or a formula written as it is in a textbook: `°C = (°F - 32) * 5/9`. Standard prefixes are picked from a list. |
| 21 | Mistakes in a formula showed up only as wrong results. | The factor or formula is checked while it is typed and previewed as "1 ft = 0.3048 m". |
| 22 | Changing the base unit meant recalculating every other unit by hand. | Choosing another base unit rewrites the other units, exactly. |
| 23 | Translations were edited in a separate tree of screens. | A language switch in the editor; names fall back to English. |

## Carried over

Version 2 installs over 1.1.28 from GitHub Releases. On its first start it reads the settings
(theme color, decimal separator, language) and the converters of version 1. Converters that
were never changed are replaced by the corrected built-in ones; converters the user created
or edited are kept as their own, next to the built-in ones.
