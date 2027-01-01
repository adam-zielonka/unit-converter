# Converter file format

A converter is one JSON file: a name and a list of units. Every unit says how it relates to
the *base unit* of the converter, and the app derives every other conversion from that.
The same file can be written as [YAML](#yaml).

You rarely need to write such a file by hand. The editor in the app (**Manage converters**)
creates and changes converters, and **Edit as JSON** shows the file behind the form, with its
syntax colored; a switch there rewrites it as YAML and back.
Files are exchanged with **Import from file**, which reads both notations, and **Export to file**,
which writes JSON.

The converters shipped with the app are in [`converters/`](../converters) and are good examples.

## Example

```jsonc
{
  "format": 2,
  "name": { "en": "Length", "pl": "Długość" },
  "icon": "length",
  "defaults": ["km", "mi"],
  "units": [
    // The unit without a factor is the base unit.
    { "symbol": "m", "name": { "en": "{prefix}meter", "pl": "{prefix}metr" }, "prefixes": ["k", "c", "m"] },
    { "symbol": "in", "name": { "en": "inch", "pl": "cal" }, "factor": 0.0254 },
    { "symbol": "ft", "name": { "en": "foot", "pl": "stopa" }, "factor": "12 * 0.0254" },
    { "symbol": "mi", "name": { "en": "mile", "pl": "mila" }, "factor": 1609.344 }
  ]
}
```

This defines seven units: m, km, cm, mm, in, ft and mi.

Comments (`//`, `/* */`) and trailing commas are accepted. Unknown properties are ignored.
A file may be up to 1 MB.

## Converter

| Property | Required | Meaning |
|---|---|---|
| `format` | yes | Always `2`. |
| `name` | yes | Name of the converter: a [text](#texts). |
| `units` | yes | List of [units](#unit), at least one. |
| `icon` | no | One of the [icon names](#icons). Without it, or with a name the app does not know, the converter gets the `generic` icon. |
| `author` | no | A name, or a list of names. |
| `base` | no | Symbol of the base unit. By default it is the first unit that has neither `factor` nor `formula`. |
| `defaults` | no | Symbols of the two units shown when the converter is opened for the first time. |
| `order` | no | Symbols in the order they are listed. Units left out follow in their natural order: each unit, then its prefixed variants. |

## Icons

The names say what an icon shows, not what it has to be used for.

| Group | Names |
|---|---|
| Quantities | `length`, `area`, `volume`, `mass`, `temperature`, `speed`, `time`, `data`, `power`, `pressure`, `energy`, `force`, `angle`, `frequency`, `data-rate`, `fuel` |
| Science and technology | `science`, `electricity`, `light`, `sound`, `music`, `flow`, `humidity`, `weight`, `height`, `geometry`, `cube`, `shapes`, `calculator`, `percent`, `microscope`, `rocket`, `planet`, `earth`, `gear`, `tools`, `chip`, `screen`, `wireless`, `text`, `paper`, `camera`, `color` |
| Nature and weather | `sun`, `cloud`, `snow`, `fire`, `wind`, `solar`, `leaf`, `tree`, `mountain`, `farm`, `pet`, `barrel` |
| Travel and transport | `plane`, `car`, `charging`, `boat`, `anchor`, `train`, `bicycle`, `truck`, `map`, `compass` |
| Sport and health | `running`, `ball`, `heart`, `pulse`, `medicine`, `syringe`, `blood`, `baby`, `eye`, `person`, `shoe` |
| Home, work and money | `home`, `building`, `clothing`, `diamond`, `money`, `shopping`, `savings`, `exchange`, `work`, `school`, `book`, `game`, `calendar`, `timer`, `box` |
| Food and drink | `kitchen`, `cooking`, `coffee`, `drink`, `glass`, `cake`, `fruit` |
| Other | `star`, `generic` |

## Unit

| Property | Required | Meaning |
|---|---|---|
| `symbol` | yes | Short symbol, unique within the converter, e.g. `ft`. |
| `name` | no | Name of the unit: a [text](#texts). It may contain `{prefix}` to mark where the name of a prefix goes. |
| `factor` | no | How many base units one of this unit is: a number or an [expression](#expressions). |
| `formula` | no | For units that need more than a factor: see [formulas](#formulas). |
| `prefixes` | no | List of [prefixes](#prefixes); each one adds a unit. |
| `prefixPower` | no | `2` for square and `3` for cubic units, so that `k` on `m²` means 1000². Default `1`. |

A unit has a `factor`, a `formula` or neither, never both. A unit with neither is equal to the base unit.

### Factors

`"factor": 0.3048` reads "1 ft is 0.3048 m". Numbers are kept exactly as written, digit for digit:
they never pass through binary floating point. Write a factor as a string to use an expression,
which keeps exact values that have no finite decimal form:

```json
{ "symbol": "kn", "factor": "1852 / 3600" }
{ "symbol": "gal", "factor": "231 * 0.0254^3" }
{ "symbol": "°", "factor": "pi / 180" }
```

### Formulas

A formula describes a relation that is not a plain factor. Three forms are accepted; for a unit `°F`
in a converter whose base unit is `°C` these are the same:

```json
{ "symbol": "°F", "formula": "°C = (°F - 32) * 5/9" }
{ "symbol": "°F", "formula": "°F = °C * 9/5 + 32" }
{ "symbol": "°F", "formula": "(x - 32) * 5/9" }
```

- an equation with the base unit alone on the left,
- an equation with the unit alone on the left,
- an expression in `x`, the value in this unit, giving the value in the base unit.

The unit may appear once, combined with numbers by `+ − × ÷`. That covers shifted scales
(temperature) and reciprocal units (`"l/100km = 100 / km/l"`). Anything beyond that, such as
squares or logarithms of the value, is rejected.

### Expressions

| Element | Examples |
|---|---|
| Numbers | `12`, `0.3048`, `0,3048`, `1.5e-3` |
| Operators | `+`, `-`, `*`, `/`, `^` (whole exponents), parentheses |
| Alternative signs | `×` `·` for `*`, `÷` `:` for `/`, `−` for `-` |
| Constant | `pi` or `π` (50 digits) |

### Prefixes

A prefix is the symbol of a standard prefix:

- SI: `Q` `R` `Y` `Z` `E` `P` `T` `G` `M` `k` `h` `da` `d` `c` `m` `µ` `n` `p` `f` `a` `z` `y` `r` `q` (`u` is accepted for `µ`),
- binary: `Ki` `Mi` `Gi` `Ti` `Pi` `Ei` `Zi` `Yi`.

Their names are built in, in every language of the app. A prefix of your own is an object:

```json
{ "symbol": "B", "name": "byte", "prefixes": ["k", "Ki", { "symbol": "my", "name": "myria", "factor": 10000 }] }
```

The name of a prefixed unit is the name of the unit with the prefix name in place of `{prefix}`,
or in front of the name when there is no placeholder: `square {prefix}meter` gives *square kilometer*.

An object with the symbol of a standard prefix and no `factor` keeps the standard factor and only
renames the prefix on this unit, in the languages it lists. Spanish needs it for *kilómetro*:

```json
{ "symbol": "m", "name": { "en": "meter", "es": "metro" }, "prefixes": [{ "symbol": "k", "name": { "es": "kiló" } }] }
```

## YAML

YAML holds the same properties with less punctuation. The example from the top of this page:

```yaml
format: 2
name:
  en: Length
  pl: Długość
icon: length
defaults: [km, mi]
units:
  # The unit without a factor is the base unit.
  - symbol: m
    name:
      en: '{prefix}meter'
      pl: '{prefix}metr'
    prefixes: [k, c, m]
  - symbol: in
    name:
      en: inch
      pl: cal
    factor: 0.0254
  - symbol: ft
    name:
      en: foot
      pl: stopa
    factor: 12 * 0.0254
  - symbol: mi
    name:
      en: mile
      pl: mila
    factor: 1609.344
```

- The app reads YAML 1.2: comments, quoted and plain texts, `|` and `>` blocks, anchors with aliases and `<<`.
  A file holds one document, keys are texts and are not repeated, and tags other than the standard ones are rejected.
- Quote a text that YAML would read as something else: `'1000'`, `'true'`, `'null'`, and a text that
  starts with a character YAML uses itself, such as `'{prefix}meter'`, `'%'` or `'- x'`. The app adds these quotes when it writes YAML.
- Numbers keep the digits they are written with, as in JSON.
- Switching between JSON and YAML in the editor keeps properties the app does not know, but not comments.

## Texts

A text is either a string, or an object with a text for each language code:

```json
"name": "Length"
"name": { "en": "Length", "pl": "Długość", "de": "Länge" }
```

The app shows the text in its language, then in English, then whatever there is.

## Files from version 1

Converter files of Unit Converter 1.x (with `one`, `shift`, `shift2`, `expBase` and numeric
`displayFrom`) are recognized and converted on import. Their factors were stored as binary
floating-point numbers, so values such as `0.5555555555555556` are read back as the fraction
they stood for (5/9). The converters of version 1 are kept in
[`legacy/v1-converters/`](../legacy/v1-converters) as test data for this.

## How conversions are computed

Every unit relates to the base unit by a transformation of the form

```
base = (a·x + b) / (c·x + d)
```

with exact rational coefficients: a factor is `a·x`, a temperature scale `a·x + b`, a reciprocal unit `b / (c·x)`.
Converting from one unit to another composes the first transformation with the inverse of the second,
which is again of this form, and applies it to the typed number. All of it is done with fractions of
arbitrary size, so nothing is rounded until the result is shown with the number of significant digits
chosen in the settings. A result that had to be rounded for display is marked with `≈`.
