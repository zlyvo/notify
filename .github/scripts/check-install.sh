#!/usr/bin/env bash
set -euo pipefail
package=com.zlyvo.notify
mkdir -p preview
trap 'adb logcat -b crash -d > preview/crash.log || true' EXIT
adb shell wm size 810x1800
adb shell wm density 320
adb shell input keyevent 82
adb install -r -g "$1" | grep -F Success
adb shell pm path "$package" | grep -F 'base.apk'

launch() {
  adb shell am start -S -W -n "$package/.ui.MainActivity" | grep -F 'Status: ok'
}

# Inspect the rendered Compose semantics so a splash screen or a crash cannot pass.
screen() {
  local name=$1 label=$2
  for attempt in {1..8}; do
    sleep 1
    adb shell uiautomator dump /sdcard/notify.xml >/dev/null || continue
    adb exec-out cat /sdcard/notify.xml > "preview/$name.xml"
    if grep -Fq "package=\"$package\"" "preview/$name.xml" &&
       grep -Fq "$label" "preview/$name.xml"; then
      adb exec-out screencap -p > "preview/$name.png"
      test -s "preview/$name.png"
      echo "Verified $name"
      return
    fi
  done
  echo "Missing $label on $name"
  adb shell dumpsys activity activities | grep -i 'resumed' || true
  return 1
}

launch
screen home Stopped
# Locate Compose controls by label across screen densities and API levels.
tap() {
  python3 - "$1" "$2" <<'PY'
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
root = ET.parse('preview/' + sys.argv[1] + '.xml')
node = next(n for n in root.iter('node') if sys.argv[2] in n.get('text', ''))
x, y, right, bottom = map(int, re.findall(r'\d+', node.attrib['bounds']))
subprocess.run(['adb', 'shell', 'input', 'tap', str((x+right)//2), str((y+bottom)//2)], check=True)
PY
}

tap home Network
screen network "Custom path"
adb shell input keyevent 4
screen after-network "Receive notifications"
tap after-network Polling
screen polling "Polling guide"
tap polling "Polling guide"
screen guide "/api/inbox/ack"
adb shell input keyevent 4
screen after-polling "Receive notifications"
tap after-polling FCM
screen fcm "Firebase Cloud Messaging"
tap fcm Settings
screen settings "Preset"
if [[ $(adb shell getprop ro.build.version.sdk | tr -d '\r') -ge 29 ]]; then
  adb shell cmd uimode night yes
  launch
  screen home-dark Stopped
fi
