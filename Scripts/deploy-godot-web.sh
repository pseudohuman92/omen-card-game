#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'HELP'
Usage: deploy-godot-web.sh --source EXTRACTED_EXPORT_DIR [options]
  --host HOST         EC2 hostname (default: OMEN EC2 host)
  --user USER         SSH username (default: ubuntu)
  --key FILE          SSH private key (default: Omen Game Server Key.pem)
  --remote-dir DIR    Absolute remote directory (default: /home/ubuntu/omen-web)
  --ssh-port PORT     SSH port (default: 22)
  --help

Uploads a pre-exported Godot web game. Does not configure Nginx, open ports,
or restart services. Configure your web server to serve REMOTE_DIR/current.
HELP
}
fail() { printf 'deploy-godot-web: %s\n' "$*" >&2; exit 1; }
source_dir='../Client/exports/'
host='ec2-13-61-34-38.eu-north-1.compute.amazonaws.com'
user='ubuntu'
key='Omen-Game-Server-Key.pem'
remote_dir='/var/www/omen'
ssh_port=22
while (($#)); do
  case "$1" in
    --source|--host|--user|--key|--remote-dir|--ssh-port)
      (($# >= 2)) || fail "missing value for $1"
      case "$1" in
        --source) source_dir=$2;; --host) host=$2;; --user) user=$2;;
        --key) key=$2;; --remote-dir) remote_dir=$2;; --ssh-port) ssh_port=$2;;
      esac
      shift 2;;
    --help|-h) usage; exit 0;;
    *) fail "unknown option: $1";;
  esac
done
[[ -n "$source_dir" && -d "$source_dir" ]] || fail 'provide an extracted export directory with --source'
[[ "$host" =~ ^[A-Za-z0-9][A-Za-z0-9.-]*$ ]] || fail 'invalid host'
[[ "$user" =~ ^[a-zA-Z_][a-zA-Z0-9_-]*$ ]] || fail 'invalid user'
[[ "$remote_dir" =~ ^/[A-Za-z0-9_./-]+$ && "$remote_dir" != *'..'* ]] || fail 'remote directory must be an absolute path without spaces or ..'
[[ "$ssh_port" =~ ^[0-9]+$ ]] && ((10#$ssh_port >= 1 && 10#$ssh_port <= 65535)) || fail 'invalid SSH port'
[[ -r "$key" ]] || fail "SSH key is not readable: $key"
command -v rsync >/dev/null || fail 'rsync is required locally and on EC2'
command -v ssh >/dev/null || fail 'ssh is required'
source_dir=$(cd "$source_dir" && pwd -P)
[[ -f "$source_dir/index.html" ]] || fail 'index.html missing from export root'
shopt -s nullglob
wasm_files=("$source_dir"/*.wasm)
js_files=("$source_dir"/*.js)
((${#wasm_files[@]} > 0 && ${#js_files[@]} > 0)) || fail 'expected Godot .wasm and .js files in export root'
release="$(date -u +%Y%m%dT%H%M%SZ)-$$"
ssh_args=(-o BatchMode=yes -o StrictHostKeyChecking=accept-new -o ConnectTimeout=15 -p "$ssh_port" -i "$key" -o IdentitiesOnly=yes)
rsync_ssh=(ssh "${ssh_args[@]}")
printf -v ssh_cmd '%q ' "${rsync_ssh[@]}"
printf -v remote_init 'bash -s -- %q %q' "$remote_dir" "$release"
ssh "${ssh_args[@]}" "$user@$host" "$remote_init" <<'REMOTE'
set -euo pipefail
base=$1
release=$2
mkdir -p "$base/releases"
[[ ! -e "$base/releases/$release" ]] || exit 1
mkdir "$base/releases/$release"
REMOTE
printf 'Uploading %s to %s...\n' "$source_dir" "$host"
rsync -az --protect-args -e "$ssh_cmd" -- "$source_dir/" "$user@$host:$remote_dir/releases/$release/"
printf -v remote_activate 'bash -s -- %q %q' "$remote_dir" "$release"
ssh "${ssh_args[@]}" "$user@$host" "$remote_activate" <<'REMOTE'
set -euo pipefail
base=$1
release=$2
cd "$base"
[[ -f "releases/$release/index.html" ]] || { echo 'uploaded index.html missing' >&2; exit 1; }
[[ -n "$(find "releases/$release" -maxdepth 1 -name '*.wasm' -print -quit)" ]] || { echo 'uploaded WASM missing' >&2; exit 1; }
[[ ! -e current || -L current ]] || { echo 'current exists and is not a symlink' >&2; exit 1; }
if [[ -L current ]]; then
  previous=$(readlink current)
  ln -sfn "$previous" previous.next
  mv -Tf previous.next previous
fi
ln -s "releases/$release" "current.next.$$"
mv -Tf "current.next.$$" current
printf 'Active web release: %s\n' "$release"
REMOTE
printf 'Deployment uploaded and activated. Serve %s/current using your web server.\n' "$remote_dir"
