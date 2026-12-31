# Translating Unit Converter

The app speaks Czech, German, English, Spanish, French, Italian, Dutch, Polish, Portuguese, Slovak,
Swedish, Turkish, Ukrainian, Japanese, Simplified Chinese and Korean. English and Polish were written
by the author; the other languages were translated with the help of an AI model and have not all been
read by a native speaker. Corrections are welcome: every text is in one of the two files below.

## Where the texts are

| What | Where |
|---|---|
| The interface | `shared/src/commonMain/kotlin/pro/adamzielonka/converter/i18n/<Language>Strings.kt` |
| Names of the built-in converters, units and prefixes | `converters/translations/<code>.json` (English and Polish: in `converters/*.json` and `Prefixes.kt`) |
| The name under the launcher icon on Android | `androidApp/src/main/res/values-<code>/strings.xml` |

## Adding a language

1. Copy `EnglishStrings.kt` to `<Language>Strings.kt`, set `languageCode` (two letters, as the
   browser and Android report it) and `languageName` (the language's own name), and translate the
   texts. `unitCount` and `significantDigits` must be grammatical for every number.
2. Add the object to `Strings.ALL` in `Strings.kt`.
3. Copy a file in `converters/translations/` to `<code>.json`, set `"language"` and translate the names.
4. Add `values-<code>/strings.xml` with `app_name`, and the code to `localeFilters` in
   `androidApp/build.gradle.kts`.
5. Run `./gradlew :core:jvmTest :shared:jvmTest`. The tests fail when a language misses a text, a
   unit or a prefix, or names something that does not exist.

## Unit names

A name is written the way it looks in the middle of a sentence; the app raises the first letter where
it shows the name as a label.

The app builds the names of prefixed units itself: the prefix name goes in front of the unit name
(`kilo` + `meter`), or in place of `{prefix}` when the name has that placeholder
(`quadrat{prefix}meter` gives *Quadratkilometer*). So prefix names are in lower case, and so is the
first letter of a unit that takes prefixes, even in a language that capitalises nouns.

Where prefix + name is not the right word for one unit, that unit is written as an object and the
prefix gets another name for this unit only:

```json
"m": { "name": "metro", "prefixes": { "k": "kiló", "c": "centí" } }
```

This makes the Spanish *kilómetro* and *centímetro*, while `kilo` + `gramo` stays *kilogramo*.

## Fonts in the web version

The web version draws its own text with a built-in font that covers Latin, Greek and Cyrillic.
Characters it lacks (Japanese, Chinese, Korean, emoji) are fetched by Compose Multiplatform from
Google Fonts when they are first shown, so such a language needs a connection the first time and
the browser then contacts `fonts.gstatic.com`.

The language list shows every language in its own script. So that merely opening the settings does
not fetch anything, the names 日本語, 简体中文 and 한국어 come from three small fonts in
`webApp/src/wasmJsMain/resources/fonts/`, cut from Noto Sans CJK (SIL Open Font License) by
`tools/fonts/language-names.sh`. A new language in a script the built-in font lacks needs its name
added there. The Android app uses the fonts of the system and has no network access at all.
