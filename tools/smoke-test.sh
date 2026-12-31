#!/usr/bin/env bash
# Installs the app on the connected device or emulator, starts it and checks that it works:
# the first screen is shown, a conversion gives the right result, the state survives a restart
# and nothing crashed.
#
#   tools/smoke-test.sh <directory with the APK> [directory with a previous version's APK]
#
# With a previous version, that one is installed and started first and then updated in place,
# which is what a user of the previous version goes through.
set -euo pipefail

apk_dir="${1:?Usage: smoke-test.sh <apk directory> [previous apk directory]}"
previous_dir="${2:-}"
package=pro.adamzielonka.converter
launcher="$package/.activities.SplashActivity"
output=smoke-output
mkdir -p "$output"

first_apk() {
    local found=()
    if [ -n "$1" ] && [ -d "$1" ]; then
        mapfile -t found < <(find "$1" -name '*.apk' | sort)
    fi
    printf '%s' "${found[0]:-}"
}

screen() {
    adb exec-out screencap -p > "$output/$1.png" || true
}

# Stores the interface as XML in $xml, one element per line; retries while the screen is being drawn.
read_interface() {
    local attempt
    xml=''
    for attempt in 1 2 3 4 5; do
        if adb shell uiautomator dump /sdcard/window.xml > /dev/null 2>&1; then
            xml="$(adb shell cat /sdcard/window.xml | sed 's/>/>\n/g')"
            [ -n "$xml" ] && return 0
        fi
        sleep 2
    done
    return 1
}

fail() {
    echo "$1" >&2
    printf '%s\n' "$xml" > "$output/interface.xml"
    screen failure
    adb logcat -d -t 500 > "$output/logcat.txt" || true
    exit 1
}

# Waits until an element's text or description matches the given regular expression.
expect() {
    local attempt
    for attempt in $(seq 1 20); do
        if read_interface && grep -E -q -- "(content-desc|text)=\"$1\"" <<< "$xml"; then return 0; fi
        sleep 2
    done
    fail "Expected to see: $1"
}

# Taps the center of the first element whose text or description matches the given regular expression.
tap() {
    local line bounds left top right bottom
    read_interface || fail 'The interface could not be read.'
    line="$(grep -E -- "(content-desc|text)=\"$1\"" <<< "$xml" || true)"
    line="${line%%$'\n'*}"
    [ -n "$line" ] || fail "Nothing to tap: $1"
    bounds="$(sed -E 's/.*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1 \2 \3 \4/' <<< "$line")"
    read -r left top right bottom <<< "$bounds"
    adb shell input tap $(((left + right) / 2)) $(((top + bottom) / 2))
    sleep 1
}

no_crash() {
    local crashes
    crashes="$(adb logcat -d -b crash || true)"
    if grep -q -- "$package" <<< "$crashes"; then
        printf '%s\n' "$crashes" > "$output/crash.txt"
        fail 'The app crashed.'
    fi
    adb shell pidof "$package" > /dev/null || fail 'The app is not running.'
}

xml=''
apk="$(first_apk "$apk_dir")"
[ -n "$apk" ] || { echo "No APK in $apk_dir" >&2; exit 1; }
previous="$(first_apk "$previous_dir")"

adb logcat -c || true
if [ -n "$previous" ]; then
    echo "Installing the previous version: $previous"
    adb install "$previous"
    adb shell am start -W -n "$launcher"
    sleep 20
    screen previous
    adb shell am force-stop "$package"
    adb logcat -c -b crash || true
    echo "Updating to: $apk"
else
    echo "Installing: $apk"
fi
adb install -r "$apk"

adb shell am start -W -n "$launcher"
expect 'Swap units'
screen start

# 1 km is 1000 m: an exact conversion that also goes through the unit list.
tap '1'
tap 'Select unit: Mile'
expect 'Select unit'
screen units
tap '[^"]*Meter[^"]*'
expect '1000[^"]*'
screen result
no_crash

# The app must come back with the same state after being stopped.
adb shell am force-stop "$package"
adb shell am start -W -n "$launcher"
expect '1000[^"]*'
no_crash
echo 'Smoke test passed.'
