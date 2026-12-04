#!/usr/bin/env bash
set -euo pipefail

usage() {
    cat <<'USAGE'
Deploy the Omen rules engine to an EC2 Linux instance over SSH.

Usage:
  Scripts/deploy-ec2.sh --host HOST --user USER [options]

Options:
  --key PATH          SSH private key (omit to use your SSH agent)
  --branch NAME       Git branch to deploy (default: main)
  --remote-dir PATH   Absolute deployment directory (default: ~/omen-card-game-deploy)
  --ssh-port PORT     SSH port (default: 22)
  --http-port PORT    Jetty HTTP port (default: 8080)
  --server-only, -so  Deploy only the rules engine
  --website-only, -wo Deploy only the website and artwork
  --help              Show this help

The instance needs Git, Java, Maven, curl, flock, systemd, and passwordless sudo
for the SSH user. The script installs a visitor-rules-engine systemd service.
Website deployment uses /var/www/html; artwork sync requires Python 3 and
outbound HTTPS access to GitHub and Google Drive.
USAGE
}

fail() {
    printf 'deploy-ec2: %s\n' "$*" >&2
    exit 1
}

deploy_host='ec2-13-61-34-38.eu-north-1.compute.amazonaws.com'
deploy_user='ubuntu'
deploy_key=''
deploy_branch='main'
deploy_remote_dir='-'
deploy_ssh_port='22'
deploy_http_port='8080'
deploy_mode='both'

while (($#)); do
    case "$1" in
        --host|--user|--key|--branch|--remote-dir|--ssh-port|--http-port)
            (($# >= 2)) || fail "missing value for $1"
            case "$1" in
                --host) deploy_host=$2 ;;
                --user) deploy_user=$2 ;;
                --key) deploy_key=$2 ;;
                --branch) deploy_branch=$2 ;;
                --remote-dir) deploy_remote_dir=$2 ;;
                --ssh-port) deploy_ssh_port=$2 ;;
                --http-port) deploy_http_port=$2 ;;
            esac
            shift 2
            ;;
        --server-only|-so)
            [[ "$deploy_mode" != website ]] || fail 'deployment modes are mutually exclusive'
            deploy_mode=server
            shift
            ;;
        --website-only|-wo)
            [[ "$deploy_mode" != server ]] || fail 'deployment modes are mutually exclusive'
            deploy_mode=website
            shift
            ;;
        --help|-h)
            usage
            exit 0
            ;;
        *) fail "unknown option: $1" ;;
    esac
done

[[ "$deploy_host" =~ ^[A-Za-z0-9][A-Za-z0-9.-]*$ ]] || fail 'provide an EC2 public DNS name or IPv4 address with --host'
[[ "$deploy_user" =~ ^[A-Za-z_][A-Za-z0-9_-]*$ ]] || fail 'provide the instance login name with --user'
[[ "$deploy_branch" =~ ^[A-Za-z0-9][A-Za-z0-9._/-]*$ ]] || fail 'invalid branch name'
git check-ref-format --branch "$deploy_branch" >/dev/null || fail 'invalid Git branch name'
if [[ "$deploy_remote_dir" != '-' ]]; then
    [[ "$deploy_remote_dir" =~ ^/[A-Za-z0-9_./-]+$ ]] || fail '--remote-dir must be an absolute path without spaces'
fi
for deploy_port in "$deploy_ssh_port" "$deploy_http_port"; do
    [[ "$deploy_port" =~ ^[0-9]+$ ]] || fail 'ports must be numbers'
    ((10#$deploy_port >= 1 && 10#$deploy_port <= 65535)) || fail 'ports must be between 1 and 65535'
done
if [[ -n "$deploy_key" ]]; then
    [[ -r "$deploy_key" ]] || fail "SSH key is not readable: $deploy_key"
fi

deploy_ssh_args=(-o BatchMode=yes -o StrictHostKeyChecking=accept-new -o ConnectTimeout=15 -p "$deploy_ssh_port")
if [[ -n "$deploy_key" ]]; then
    deploy_ssh_args+=(-i "$deploy_key" -o IdentitiesOnly=yes)
fi
printf -v deploy_remote_command 'bash -s -- %q %q %q %q' "$deploy_branch" "$deploy_remote_dir" "$deploy_http_port" "$deploy_mode"
ssh "${deploy_ssh_args[@]}" "$deploy_user@$deploy_host" "$deploy_remote_command" <<'REMOTE_SCRIPT'
set -euo pipefail

remote_branch=$1
remote_base=$2
remote_http_port=$3
remote_mode=$4
case "$remote_mode" in both|server|website) ;; *) exit 2 ;; esac
remote_repo_url='https://github.com/pseudohuman92/omen-card-game.git'
remote_service='visitor-rules-engine.service'
if [[ "$remote_base" == '-' ]]; then
    remote_base="$HOME/omen-card-game-deploy"
fi

remote_fail() {
    printf 'deploy-ec2 (instance): %s\n' "$*" >&2
    exit 1
}

remote_commands=(git flock sudo tar)
if [[ "$remote_mode" != website ]]; then
    remote_commands+=(java mvn curl systemctl)
fi
for remote_command in "${remote_commands[@]}"; do
    command -v "$remote_command" >/dev/null || remote_fail "missing required command: $remote_command"
done
sudo -n true 2>/dev/null || remote_fail 'the SSH user needs passwordless sudo to manage the systemd service'
if [[ "$remote_mode" != website ]]; then
remote_mvn=$(command -v mvn)
remote_user=$(id -un)
[[ "$remote_mvn" =~ ^/[A-Za-z0-9_./-]+$ ]] || remote_fail 'Maven must resolve to an absolute path without spaces'
fi

mkdir -p "$remote_base/releases"
exec 9>"$remote_base/deploy.lock"
flock -n 9 || remote_fail 'another deployment is already running'
remote_source="$remote_base/source"
if [[ ! -e "$remote_source" ]]; then
    git clone --branch "$remote_branch" "$remote_repo_url" "$remote_source"
fi
[[ -d "$remote_source/.git" ]] || remote_fail "not a Git checkout: $remote_source"
case "$(git -C "$remote_source" remote get-url origin)" in
    "$remote_repo_url"|git@github.com:pseudohuman92/omen-card-game.git) ;;
    *) remote_fail "unexpected origin URL in $remote_source" ;;
esac
[[ -z "$(git -C "$remote_source" status --porcelain)" ]] || remote_fail "source checkout has local changes: $remote_source"
git -C "$remote_source" fetch --prune origin "$remote_branch"
if git -C "$remote_source" show-ref --verify --quiet "refs/heads/$remote_branch"; then
    git -C "$remote_source" switch "$remote_branch"
else
    git -C "$remote_source" switch --track -c "$remote_branch" "origin/$remote_branch"
fi
git -C "$remote_source" pull --ff-only origin "$remote_branch"
if [[ "$remote_mode" != website ]]; then
    if [[ -f "$remote_source/.gitmodules" ]]; then
        git -C "$remote_source" submodule update --init --recursive
    fi
fi
remote_commit=$(git -C "$remote_source" rev-parse HEAD)
[[ "$remote_commit" == "$(git -C "$remote_source" rev-parse "origin/$remote_branch")" ]] || remote_fail 'local branch has unpublished commits'
remote_release="$remote_base/releases/$remote_commit"

remote_staging=''
remote_website_staging=''
remote_next_link="$remote_base/current.next.$$"
remote_cleanup() {
    if [[ -n "$remote_website_staging" && -d "$remote_website_staging" ]]; then
        rm -rf -- "$remote_website_staging"
    fi
    if [[ -n "$remote_staging" && -d "$remote_staging" ]]; then
        rm -rf -- "$remote_staging"
    fi
    if [[ -L "$remote_next_link" ]]; then
        rm -f -- "$remote_next_link"
    fi
}
trap remote_cleanup EXIT
if [[ "$remote_mode" != website ]]; then
if [[ ! -f "$remote_release/.built" ]]; then
    [[ ! -e "$remote_release" ]] || remote_fail "incomplete release already exists: $remote_release"
    remote_staging=$(mktemp -d "$remote_base/releases/.build.XXXXXXXX")
    git -C "$remote_source" archive "$remote_commit" | tar -x -C "$remote_staging"
    [[ -f "$remote_staging/Server/pom.xml" ]] || remote_fail 'missing Server/pom.xml'
    # Archive omits gitlinks. Only use the exact pinned submodule revision.
    proto_entry=$(git -C "$remote_source" ls-tree "$remote_commit" Server/src/main/proto)
    if [[ "$proto_entry" == 160000* ]]; then
        proto_commit=$(awk '{print $3}' <<<"$proto_entry")
        proto_url=$(git config -f "$remote_source/Server/.gitmodules" --get submodule.src/main/proto.url)
        [[ "$proto_url" == https://github.com/pseudohuman92/visitor-proto.git ]] || remote_fail 'unexpected protocol repository'
        mkdir -p "$remote_staging/Server/src/main/proto"
        git clone --no-checkout "$proto_url" "$remote_staging/Server/src/main/proto"
        git -C "$remote_staging/Server/src/main/proto" checkout --detach "$proto_commit"
        rm -rf -- "$remote_staging/Server/src/main/proto/.git"
    fi
    [[ -n "$(find "$remote_staging/Server/src/main/proto" -type f -name '*.proto' -print -quit 2>/dev/null)" ]] || remote_fail 'missing protocol sources in merged revision'
    (cd "$remote_staging/Server" && mvn -B -ntp -DskipTests clean package)
    touch "$remote_staging/.built"
    mv -- "$remote_staging" "$remote_release"
    remote_staging=''
fi

remote_current="$remote_base/current"
[[ ! -e "$remote_current" || -L "$remote_current" ]] || remote_fail "$remote_current must be a symlink"
remote_previous=''
if [[ -L "$remote_current" ]]; then
    remote_previous=$(readlink "$remote_current")
fi
remote_unit='/etc/systemd/system/visitor-rules-engine.service'
if sudo -n test -e "$remote_unit" && ! sudo -n grep -Eq '^# Managed by [Ss]cripts/deploy-ec2.sh; then
    remote_fail "existing $remote_unit is not managed by this script"
fi
remote_unit_tmp=$(mktemp)
cat >"$remote_unit_tmp" <<UNIT
# Managed by Scripts/deploy-ec2.sh
[Unit]
Description=Omen rules engine
Wants=network-online.target
After=network-online.target

[Service]
Type=simple
User=$remote_user
WorkingDirectory=$remote_current/Server
ExecStart=$remote_mvn -B -ntp -DskipTests -Djetty.http.port=$remote_http_port jetty:run
Restart=on-failure
RestartSec=5

[Install]
WantedBy=multi-user.target
UNIT
sudo -n install -m 0644 "$remote_unit_tmp" "$remote_unit"
rm -f "$remote_unit_tmp"
sudo -n systemctl daemon-reload
sudo -n systemctl enable "$remote_service" >/dev/null

ln -s "$remote_release" "$remote_next_link"
mv -Tf "$remote_next_link" "$remote_current"

remote_ready() {
    for ((remote_attempt = 0; remote_attempt < 30; remote_attempt++)); do
        if sudo -n systemctl is-active --quiet "$remote_service" && curl -fsS --max-time 3 "http://127.0.0.1:$remote_http_port/" >/dev/null; then
            return 0
        fi
        sleep 2
    done
    return 1
}

if ! sudo -n systemctl restart "$remote_service" || ! remote_ready; then
    printf 'New release did not become healthy; restoring previous release.\n' >&2
    if [[ -n "$remote_previous" && "$remote_previous" != "$remote_release" ]]; then
        ln -s "$remote_previous" "$remote_next_link"
        mv -Tf "$remote_next_link" "$remote_current"
        sudo -n systemctl restart "$remote_service" || true
    else
        sudo -n systemctl stop "$remote_service" || true
        if [[ -z "$remote_previous" ]]; then
            rm -f -- "$remote_current"
        fi
    fi
    sudo -n journalctl -u "$remote_service" -n 60 --no-pager >&2 || true
    remote_fail "server did not respond on port $remote_http_port"
fi

printf 'Deployed server %s (%s) to %s\n' "$remote_commit" "$remote_branch" "$remote_current"
printf 'Server ready at http://127.0.0.1:%s/ on the instance\n' "$remote_http_port"
fi

# Publish independently of the running server in website-only mode.
if [[ "$remote_mode" != server ]]; then
remote_website_staging=$(mktemp -d "$remote_base/.website.XXXXXXXX")
if git -C "$remote_source" cat-file -e "$remote_commit:Website/index.html" 2>/dev/null; then
    git -C "$remote_source" archive "$remote_commit" Website | tar -x -C "$remote_website_staging"
else
    remote_fail 'selected revision has no website/index.html'
fi
remote_website="$remote_website_staging/Website"
if [[ -d "$remote_website" ]]; then
    remote_art_cache="$remote_base/card-art-cache"
    mkdir -p "$remote_art_cache" "$remote_website/assets/card-images"
    # Prefer artwork bundled in the release over cached copies.
    if git -C "$remote_source" cat-file -e "$remote_commit:Client/assets/card-images" 2>/dev/null; then
        git -C "$remote_source" archive "$remote_commit" Client/assets/card-images | tar -x -C "$remote_website_staging"
        cp -R -- "$remote_website_staging/Client/assets/card-images/." "$remote_website/assets/card-images/"
    fi
    mkdir -p "$remote_website/assets/client"
    for asset_dir in ui/omen_components/logo card-backs card-components/Icons/Factions backgrounds fonts icons ui/kit; do
        if git -C "$remote_source" cat-file -e "$remote_commit:Client/assets/$asset_dir" 2>/dev/null; then
            git -C "$remote_source" archive "$remote_commit" "Client/assets/$asset_dir" | tar -x -C "$remote_website_staging"
        fi
    done
    if [[ -d "$remote_website_staging/Client/assets" ]]; then
        cp -R -- "$remote_website_staging/Client/assets/." "$remote_website/assets/client/"
    fi
    git -C "$remote_source" show "$remote_commit:Guides/omen_cards.json" > "$remote_website/assets/omen_cards.json"
    cp -Rn -- "$remote_art_cache/." "$remote_website/assets/card-images/"
    if command -v python3 >/dev/null && [[ -f "$remote_website/sync-art.py" ]]; then
        if ! (cd "$remote_website" && OMEN_CARD_DATABASE="$remote_website/assets/omen_cards.json" python3 sync-art.py); then
            printf 'Warning: artwork sync incomplete; publishing available artwork.\n' >&2
        fi
    else
        printf 'Warning: Python 3 or sync-art.py unavailable.\n' >&2
    fi
    cp -R -- "$remote_website/assets/card-images/." "$remote_art_cache/"
    sudo -n mkdir -p /var/www/html
    sudo -n cp -R -- "$remote_website/." /var/www/html/
    printf 'Website deployed to /var/www/html/\n'
else
    printf 'Warning: release has no Website directory; skipping website deployment.\n' >&2
fi

fi
printf 'Deployment complete: %s (%s), mode=%s\n' "$remote_commit" "$remote_branch" "$remote_mode"
REMOTE_SCRIPT
 "$remote_unit"; then
    remote_fail "existing $remote_unit is not managed by this script"
fi
remote_unit_tmp=$(mktemp)
cat >"$remote_unit_tmp" <<UNIT
# Managed by Scripts/deploy-ec2.sh
[Unit]
Description=Omen rules engine
Wants=network-online.target
After=network-online.target

[Service]
Type=simple
User=$remote_user
WorkingDirectory=$remote_current/Server
ExecStart=$remote_mvn -B -ntp -DskipTests -Djetty.http.port=$remote_http_port jetty:run
Restart=on-failure
RestartSec=5

[Install]
WantedBy=multi-user.target
UNIT
sudo -n install -m 0644 "$remote_unit_tmp" "$remote_unit"
rm -f "$remote_unit_tmp"
sudo -n systemctl daemon-reload
sudo -n systemctl enable "$remote_service" >/dev/null

ln -s "$remote_release" "$remote_next_link"
mv -Tf "$remote_next_link" "$remote_current"

remote_ready() {
    for ((remote_attempt = 0; remote_attempt < 30; remote_attempt++)); do
        if sudo -n systemctl is-active --quiet "$remote_service" && curl -fsS --max-time 3 "http://127.0.0.1:$remote_http_port/" >/dev/null; then
            return 0
        fi
        sleep 2
    done
    return 1
}

if ! sudo -n systemctl restart "$remote_service" || ! remote_ready; then
    printf 'New release did not become healthy; restoring previous release.\n' >&2
    if [[ -n "$remote_previous" && "$remote_previous" != "$remote_release" ]]; then
        ln -s "$remote_previous" "$remote_next_link"
        mv -Tf "$remote_next_link" "$remote_current"
        sudo -n systemctl restart "$remote_service" || true
    else
        sudo -n systemctl stop "$remote_service" || true
        if [[ -z "$remote_previous" ]]; then
            rm -f -- "$remote_current"
        fi
    fi
    sudo -n journalctl -u "$remote_service" -n 60 --no-pager >&2 || true
    remote_fail "server did not respond on port $remote_http_port"
fi

printf 'Deployed server %s (%s) to %s\n' "$remote_commit" "$remote_branch" "$remote_current"
printf 'Server ready at http://127.0.0.1:%s/ on the instance\n' "$remote_http_port"
fi

# Publish independently of the running server in website-only mode.
if [[ "$remote_mode" != server ]]; then
remote_website_staging=$(mktemp -d "$remote_base/.website.XXXXXXXX")
if git -C "$remote_source" cat-file -e "$remote_commit:Website/index.html" 2>/dev/null; then
    git -C "$remote_source" archive "$remote_commit" Website | tar -x -C "$remote_website_staging"
else
    remote_fail 'selected revision has no website/index.html'
fi
remote_website="$remote_website_staging/Website"
if [[ -d "$remote_website" ]]; then
    remote_art_cache="$remote_base/card-art-cache"
    mkdir -p "$remote_art_cache" "$remote_website/assets/card-images"
    # Prefer artwork bundled in the release over cached copies.
    git -C "$remote_source" archive "$remote_commit" Client/assets/card-images | tar -x -C "$remote_website_staging"
    cp -R -- "$remote_website_staging/Client/assets/card-images/." "$remote_website/assets/card-images/"
    git -C "$remote_source" show "$remote_commit:Guides/omen_cards.json" > "$remote_website/assets/omen_cards.json"
    cp -Rn -- "$remote_art_cache/." "$remote_website/assets/card-images/"
    if command -v python3 >/dev/null && [[ -f "$remote_website/sync-art.py" ]]; then
        if ! (cd "$remote_website" && OMEN_CARD_DATABASE="$remote_website/assets/omen_cards.json" python3 sync-art.py); then
            printf 'Warning: artwork sync incomplete; publishing available artwork.\n' >&2
        fi
    else
        printf 'Warning: Python 3 or sync-art.py unavailable.\n' >&2
    fi
    cp -R -- "$remote_website/assets/card-images/." "$remote_art_cache/"
    sudo -n mkdir -p /var/www/html
    sudo -n cp -R -- "$remote_website/." /var/www/html/
    printf 'Website deployed to /var/www/html/\n'
else
    printf 'Warning: release has no Website directory; skipping website deployment.\n' >&2
fi

fi
printf 'Deployment complete: %s (%s), mode=%s\n' "$remote_commit" "$remote_branch" "$remote_mode"
REMOTE_SCRIPT
