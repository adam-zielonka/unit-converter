#!/usr/bin/env bash
# Installs the app on the connected device or emulator, starts it and checks that it works:
# the first screen is shown, a conversion gives the right result, a converter can be shown as YAML,
# the state survives a restart and nothing crashed.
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
app_name='Unit Converter'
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

# Taps the center of the element described by the given line of the interface.
tap_line() {
    local bounds left top right bottom
    bounds="$(sed -E 's/.*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1 \2 \3 \4/' <<< "$1")"
    read -r left top right bottom <<< "$bounds"
    adb shell input tap $(((left + right) / 2)) $(((top + bottom) / 2))
}

# Stores the interface as XML in $xml, one element per line; retries while the screen is being drawn.
# A slow emulator can put "<a system app> isn't responding" over the app: that one is told to wait.
read_interface() {
    local attempt line
    xml=''
    for attempt in 1 2 3 4 5 6 7 8; do
        if adb shell uiautomator dump /sdcard/window.xml > /dev/null 2>&1; then
            xml="$(adb shell cat /sdcard/window.xml | sed 's/>/>\n/g')"
            line="$(grep -- 'resource-id="android:id/aerr_wait"' <<< "$xml" || true)"
            if [ -n "$line" ]; then
                if grep -q -- "text=\"$app_name isn't responding\"" <<< "$xml"; then
                    fail 'The app is not responding.'
                fi
                tap_line "${line%%$'\n'*}"
            elif [ -n "$xml" ]; then
                return 0
            fi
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
    local line
    read_interface || fail 'The interface could not be read.'
    line="$(grep -E -- "(content-desc|text)=\"$1\"" <<< "$xml" || true)"
    [ -n "$line" ] || fail "Nothing to tap: $1"
    tap_line "${line%%$'\n'*}"
    sleep 1
}

no_crash() {
    local crashes log
    crashes="$(adb logcat -d -b crash || true)"
    if grep -q -- "$package" <<< "$crashes"; then
        printf '%s\n' "$crashes" > "$output/crash.txt"
        fail 'The app crashed.'
    fi
    log="$(adb logcat -d || true)"
    if grep -q -- "ANR in $package" <<< "$log"; then fail 'The app stopped responding.'; fi
    adb shell pidof "$package" > /dev/null || fail 'The app is not running.'
}

xml=''
apk="$(first_apk "$apk_dir")"
[ -n "$apk" ] || { echo "No APK in $apk_dir" >&2; exit 1; }
previous="$(first_apk "$previous_dir")"

adb logcat -c || true
# Error dialogs of other apps would cover this one; a problem in this app is still found in the log.
adb shell settings put global hide_error_dialogs 1 || true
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
# The result is grouped as "1 000" with a no-break space, which the dump may write as an entity.
thousand='1[^"]{0,6}000'
tap '1'
tap 'Select unit: Mile'
expect 'Select unit'
screen units
tap 'Meter'
expect "$thousand"
screen result
no_crash

# The editor rewrites the converter as YAML: the YAML reader and writer work on this device too.
# The title changes only after the text was read as JSON and written as YAML.
tap 'Edit this converter'
expect 'Edit as JSON'
tap 'Edit as JSON'
expect 'YAML'
tap 'YAML'
expect 'Edit as YAML'
screen yaml
tap 'Cancel'
no_crash

# The app must come back with the same state after being stopped.
adb shell am force-stop "$package"
adb shell am start -W -n "$launcher"
expect "$thousand"
no_crash
echo 'Smoke test passed.'
