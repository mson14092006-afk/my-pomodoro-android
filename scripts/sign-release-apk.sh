#!/usr/bin/env bash
set -euo pipefail

: "${ANDROID_HOME:?Thiếu Android SDK}"
: "${ANDROID_KEYSTORE_FILE:?Thiếu đường dẫn keystore}"
: "${ANDROID_KEYSTORE_PASSWORD:?Thiếu mật khẩu keystore}"
unsigned_apk=${1:?Thiếu APK chưa ký}
output_apk=${2:?Thiếu đường dẫn APK đầu ra}
version_code=${3:?Thiếu versionCode}
version_name=${4:?Thiếu versionName}
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
build_tools="$ANDROID_HOME/build-tools/35.0.0"
expected_cert=$(cat "$script_dir/release-cert.sha256")
scratch=$(mktemp -d)
trap 'rm -f -- "$scratch/aligned.apk" "$scratch/signed.apk" "$scratch/signed.apk.idsig"; rmdir -- "$scratch"' EXIT

"$build_tools/zipalign" -P 16 -f 4 "$unsigned_apk" "$scratch/aligned.apk"
"$build_tools/apksigner" sign --ks "$ANDROID_KEYSTORE_FILE" --ks-key-alias my-pomodoro \
    --ks-pass env:ANDROID_KEYSTORE_PASSWORD --key-pass env:ANDROID_KEYSTORE_PASSWORD \
    --v4-signing-enabled false --out "$scratch/signed.apk" "$scratch/aligned.apk"
report=$("$build_tools/apksigner" verify --print-certs "$scratch/signed.apk")
expected_line="Signer #1 certificate SHA-256 digest: $expected_cert"
if [[ $(awk '/^Signer #[0-9]+ certificate SHA-256 digest:/' <<< "$report") != "$expected_line" ]]; then
    echo 'Chứng chỉ APK khác khóa phân phối My Pomodoro.' >&2
    exit 1
fi
"$build_tools/zipalign" -c -P 16 4 "$scratch/signed.apk"
badging=$("$build_tools/aapt" dump badging "$scratch/signed.apk")
grep -Fq "package: name='com.mypomodoro' versionCode='$version_code' versionName='$version_name' " <<< "$badging"
permissions=$("$build_tools/aapt" dump permissions "$scratch/signed.apk")
allowed=$(printf '%s\n' \
    android.permission.POST_NOTIFICATIONS \
    android.permission.FOREGROUND_SERVICE \
    android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK \
    android.permission.WAKE_LOCK \
    android.permission.PACKAGE_USAGE_STATS \
    android.permission.SYSTEM_ALERT_WINDOW \
    android.permission.FOREGROUND_SERVICE_SPECIAL_USE \
    com.mypomodoro.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION)
requested=$(sed -n "s/^uses-permission: name='\([^']*\)'.*/\1/p" <<< "$permissions" | sort -u)
if [[ -n "$(comm -23 <(sort -u <<< "$requested") <(sort -u <<< "$allowed"))" ]]; then
    echo 'APK yêu cầu quyền ngoài danh sách cho phép.' >&2
    exit 1
fi
manifest=$("$build_tools/aapt" dump xmltree "$scratch/signed.apk" AndroidManifest.xml)
if grep -Eq 'BIND_ACCESSIBILITY_SERVICE|android.accessibilityservice.AccessibilityService' <<< "$manifest"; then
    echo 'APK khai báo dịch vụ Trợ năng.' >&2
    exit 1
fi

mkdir -p -- "$(dirname -- "$output_apk")"
mv -- "$scratch/signed.apk" "$output_apk"
printf 'Đã xác minh APK: %s (versionCode %s).\n' "$output_apk" "$version_code"
