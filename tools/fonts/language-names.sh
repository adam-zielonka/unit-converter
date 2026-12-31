#!/usr/bin/env bash
# Makes the three small fonts that let the web version write the names of Japanese, Chinese and
# Korean in the language list (日本語, 简体中文, 한국어) without fetching a font from anywhere else.
# Needs curl and fonttools (pip install fonttools). Run it again when one of these names changes
# or a language in another script is added.
set -euo pipefail

source="https://raw.githubusercontent.com/notofonts/noto-cjk/f8d157532fbfaeda587e826d4cd5b21a49186f7c/Sans"
target="$(cd "$(dirname "$0")/../.." && pwd)/webApp/src/wasmJsMain/resources/fonts"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
mkdir -p "$target"

subset() { # <language code> <region of the Noto font> <sha256 of the font> <text>
    curl -fsSL -o "$work/$2.otf" "$source/SubsetOTF/$2/NotoSans$2-Regular.otf"
    echo "$3  $work/$2.otf" | sha256sum -c --quiet
    pyftsubset "$work/$2.otf" --text="$4" --output-file="$target/language-$1.otf" \
        --layout-features='' --no-hinting --desubroutinize --name-IDs=0,1,2,3,4,6,13,14
}

subset ja JP dff723ba59d57d136764a04b9b2d03205544f7cd785a711442d6d2d085ac5073 '日本語'
subset zh SC faa6c9df652116dde789d351359f3d7e5d2285a2b2a1f04a2d7244df706d5ea9 '简体中文'
subset ko KR 69975a0ac8472717870aefeab0a4d52739308d90856b9955313b2ad5e0148d68 '한국어'
curl -fsSL -o "$target/OFL.txt" "$source/LICENSE"
ls -l "$target"
