#!/usr/bin/env bash
set -euo pipefail

source_dir="../Client/exports"
target="${ITCH_TARGET:-}"
channel=html5
version=''
usage() {
    echo 'Usage: deploy-itch.sh --target USER/GAME [--source DIR] [--channel NAME] [--version VERSION]'
    echo 'Alternatively set ITCH_TARGET=USER/GAME.'
}
fail() { printf 'deploy-itch: %s\n' "$*" >&2; exit 1; }
while (($#)); do
    case "$1" in
        --help|-h) usage; exit 0 ;;
        --source|--target|--channel|--version)
            (($# >= 2)) || fail "Missing value for $1"
            case "$1" in
                --source) source_dir=$2 ;;
                --target) target=$2 ;;
                --channel) channel=$2 ;;
                --version) version=$2 ;;
            esac
            shift 2 ;;
        *) fail "Unknown option: $1" ;;
    esac
done
[[ "$target" =~ ^[A-Za-z0-9_-]+/[A-Za-z0-9_-]+$ ]] || fail 'Specify --target USER/GAME (your itch.io account and game slug)'
[[ "$channel" =~ ^[A-Za-z0-9_-]+$ ]] || fail 'Invalid channel'
[[ -d "$source_dir" ]] || fail "Directory not found: $source_dir"
source_dir=$(cd -- "$source_dir" && pwd -P)
for ext in html js wasm pck; do
    [[ -s "$source_dir/index.$ext" ]] || fail "Missing or empty index.$ext in $source_dir"
done
command -v butler >/dev/null || fail 'Install Butler and add it to PATH first.'
args=(push "$source_dir" "$target:$channel")
if [[ -n "$version" ]]; then args+=(--userversion "$version"); fi
printf 'Uploading %s to %s:%s\n' "$source_dir" "$target" "$channel"
butler "${args[@]}"
printf 'Upload completed. Checking remote channel status...\n'
butler status "$target:$channel"
