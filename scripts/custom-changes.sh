#!/usr/bin/env bash
# Lists the files of the custom folder (JAVABOARD_CUSTOM_DIR, default ./custom) whose shipped original changed between
# a commit and HEAD, with the shipped diff, so the change can be carried into the custom copy (DEVELOPMENT.md "6").
#   scripts/custom-changes.sh <commit before the update> [custom folder]
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ $# -lt 1 ]]; then
    echo "usage: $0 <commit before the update> [custom folder]" >&2
    exit 2
fi
BEFORE="$1"
CUSTOM="${2:-${JAVABOARD_CUSTOM_DIR:-./custom}}"
if [[ ! -d "$CUSTOM" ]]; then
    echo "No custom folder at $CUSTOM" >&2
    exit 1
fi
changed=0
while IFS= read -r file; do
    shipped="src/main/resources/$file"
    if ! git diff --quiet "$BEFORE" HEAD -- "$shipped"; then
        echo "=== changed: $file"
        git --no-pager diff "$BEFORE" HEAD -- "$shipped"
        changed=$((changed + 1))
    fi
done < <(cd "$CUSTOM" && find templates static -type f 2>/dev/null | sort)
echo "$changed custom file(s) whose shipped original changed since $BEFORE"
