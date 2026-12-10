#!/usr/bin/env bash
set -euo pipefail

tag=${1:-}
pattern='^v(0|[1-9][0-9]{0,3})\.(0|[1-9][0-9]{0,2})\.(0|[1-9][0-9]{0,2})$'
if [[ ! "$tag" =~ $pattern ]]; then
    echo 'Tag phải có dạng vMAJOR.MINOR.PATCH, với MINOR và PATCH từ 0 đến 999.' >&2
    exit 1
fi

major=${BASH_REMATCH[1]}
minor=${BASH_REMATCH[2]}
patch=${BASH_REMATCH[3]}
code=$((major * 1000000 + minor * 1000 + patch))
if ((code <= 2 || code > 2100000000)); then
    echo 'versionCode phải lớn hơn bản APK cũ (2) và không vượt 2100000000.' >&2
    exit 1
fi

printf 'tag=%s\nversion_name=%s\nversion_code=%s\n' "$tag" "${tag#v}" "$code"
