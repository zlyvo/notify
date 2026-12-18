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
# Use the actual tab bounds, which vary with system bars and API level.
python3 - <<'PY'
import re
import subprocess
import xml.etree.ElementTree as ET
tab = ET.parse('preview/home.xml').find(".//node[@text='Settings']")
x, y, right, bottom = map(int, re.findall(r'\d+', tab.attrib['bounds']))
subprocess.run(['adb', 'shell', 'input', 'tap', str((x+right)//2), str((y+bottom)//2)], check=True)
PY
screen settings "Custom path"
read -r x start end < <(python3 - <<'PYTHON'
import re
import xml.etree.ElementTree as ET
tab = ET.parse("preview/home.xml").find(".//node[@text='History']")
left, top, right, _ = map(int, re.findall(r'\d+', tab.attrib['bounds']))
print((left + right) // 2, top * 4 // 5, top * 2 // 5)
PYTHON
)
for step in {1..10}; do
  adb shell input swipe "$x" "$start" "$x" "$end" 500
  sleep 1
  adb shell uiautomator dump /sdcard/notify.xml >/dev/null || continue
  adb exec-out cat /sdcard/notify.xml > preview/fcm.xml
  if grep -Fq "Worker URL" preview/fcm.xml; then break; fi
done
screen push-register "Worker URL"
if [[ $(adb shell getprop ro.build.version.sdk | tr -d '\r') -ge 29 ]]; then
  adb shell cmd uimode night yes
  launch
  screen home-dark Stopped
fi
