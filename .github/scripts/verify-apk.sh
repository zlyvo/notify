#!/usr/bin/env bash
set -euo pipefail
tools="$ANDROID_HOME/build-tools/34.0.0"
apk=$1
version=$2
code=$3
# Keep updates compatible with Notify 1.0.7.
cert=39c6e05121018471976620512655cec92d8daa754ae2f2ee932dc3f6a162564b
"$tools/apksigner" verify --verbose --print-certs "$apk" | grep -iF "Signer #1 certificate SHA-256 digest: $cert"
"$tools/aapt" dump badging "$apk" | grep -F "package: name='com.zlyvo.notify' versionCode='$code' versionName='$version'"
