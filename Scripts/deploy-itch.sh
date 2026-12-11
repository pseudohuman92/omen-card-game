#!/usr/bin/env bash
set -euo pipefail

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)
repo_root=$(cd -- "$script_dir/.." && pwd -P)

source_path="$repo_root/Client/exports"
target="${ITCH_TARGET:-}"
channel=html5
version=''
run_export=0
export_preset='Web'
godot_bin="${GODOT_BIN:-godot}"
extract_dir=''

usage() {
    cat <<'HELP'
Usage: deploy-itch.sh --target USER/GAME [options]
  --target USER/GAME    itch.io account and game slug (or set ITCH_TARGET=USER/GAME)
  --source PATH         Export directory OR archive (.zip/.tar.gz/.tgz) to extract before upload
                        (default: <repo>/Client/exports)
  --channel NAME        itch.io Butler channel (default: html5)
  --version VERSION     Optional user version string passed to butler --userversion
  --export              Run headless Godot Web export into --source before uploading
  --preset NAME         Godot export preset name when --export is set (default: Web)
  --godot BIN           Godot executable when --export is set (default: GODOT_BIN or godot)
  --help, -h            Show this help message
HELP
}

fail() { printf 'deploy-itch: %s\n' "$*" >&2; exit 1; }
cleanup() {
    if [[ -n "$extract_dir" && -d "$extract_dir" ]]; then
        rm -rf -- "$extract_dir"
    fi
}
trap cleanup EXIT

extract_archive() {
    local archive=$1
    local dest=$2
    case "$archive" in
        *.zip)
            if command -v unzip >/dev/null 2>&1; then
                unzip -q "$archive" -d "$dest"
            elif command -v python3 >/dev/null 2>&1; then
                python3 -c 'import sys, zipfile; zipfile.ZipFile(sys.argv[1]).extractall(sys.argv[2])' "$archive" "$dest"
            else
                fail 'Install unzip or python3 to extract .zip archives.'
            fi
            ;;
        *.tar.gz|*.tgz)
            command -v tar >/dev/null 2>&1 || fail 'Install tar to extract .tar.gz/.tgz archives.'
            tar -xzf "$archive" -C "$dest"
            ;;
        *)
            fail "Unsupported archive format: $archive (expected .zip, .tar.gz, or .tgz)"
            ;;
    esac
}

while (($#)); do
    case "$1" in
        --help|-h) usage; exit 0 ;;
        --export) run_export=1; shift ;;
        --source|--target|--channel|--version|--preset|--godot)
            (($# >= 2)) || fail "Missing value for $1"
            case "$1" in
                --source) source_path=$2 ;;
                --target) target=$2 ;;
                --channel) channel=$2 ;;
                --version) version=$2 ;;
                --preset) export_preset=$2 ;;
                --godot) godot_bin=$2 ;;
            esac
            shift 2 ;;
        *) fail "Unknown option: $1" ;;
    esac
done

[[ "$target" =~ ^[A-Za-z0-9_-]+/[A-Za-z0-9_-]+$ ]] || fail 'Specify --target USER/GAME (your itch.io account and game slug)'
[[ "$channel" =~ ^[A-Za-z0-9_-]+$ ]] || fail 'Invalid channel'

if ((run_export)); then
    [[ "$source_path" != *.zip && "$source_path" != *.tar.gz && "$source_path" != *.tgz ]] || \
        fail '--export requires --source to be an output directory, not an archive'
    command -v "$godot_bin" >/dev/null 2>&1 || fail "Godot executable not found: $godot_bin"
    mkdir -p -- "$source_path"
    source_path=$(cd -- "$source_path" && pwd -P)
    printf 'Exporting Godot preset "%s" to %s/index.html...\n' "$export_preset" "$source_path"
    "$godot_bin" --headless --path "$repo_root/Client" --export-release "$export_preset" "$source_path/index.html"
fi

if [[ -f "$source_path" ]]; then
    extract_dir=$(mktemp -d "${TMPDIR:-/tmp}/omen-itch-extract.XXXXXX")
    printf 'Extracting %s to %s...\n' "$source_path" "$extract_dir"
    extract_archive "$source_path" "$extract_dir"
    source_dir="$extract_dir"
elif [[ -d "$source_path" ]]; then
    source_dir=$(cd -- "$source_path" && pwd -P)
    if [[ ! -s "$source_dir/index.html" ]]; then
        shopt -s nullglob
        archives=("$source_dir"/*.zip "$source_dir"/*.tar.gz "$source_dir"/*.tgz)
        shopt -u nullglob
        if ((${#archives[@]} == 1)); then
            extract_dir=$(mktemp -d "${TMPDIR:-/tmp}/omen-itch-extract.XXXXXX")
            printf 'Extracting %s to %s...\n' "${archives[0]}" "$extract_dir"
            extract_archive "${archives[0]}" "$extract_dir"
            source_dir="$extract_dir"
        elif ((${#archives[@]} > 1)); then
            fail "Multiple archives found in $source_dir; pass the exact archive path with --source"
        fi
    fi
else
    fail "Source path not found: $source_path"
fi

# Unwrap a single nested directory inside an extracted archive if index.html is one level down.
if [[ -n "$extract_dir" && ! -s "$source_dir/index.html" ]]; then
    shopt -s nullglob
    entries=("$source_dir"/*)
    shopt -u nullglob
    if ((${#entries[@]} == 1)) && [[ -d "${entries[0]}" ]]; then
        source_dir="${entries[0]}"
    fi
fi

for ext in html js wasm pck; do
    [[ -s "$source_dir/index.$ext" ]] || fail "Missing or empty index.$ext in $source_dir"
done

command -v butler >/dev/null 2>&1 || fail 'Install Butler and add it to PATH first.'
args=(push "$source_dir" "$target:$channel")
if [[ -n "$version" ]]; then args+=(--userversion "$version"); fi
printf 'Uploading %s to %s:%s\n' "$source_dir" "$target" "$channel"
butler "${args[@]}"
printf 'Upload completed. Checking remote channel status...\n'
butler status "$target:$channel"
