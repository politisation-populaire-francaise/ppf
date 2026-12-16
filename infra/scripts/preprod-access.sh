#!/usr/bin/env bash
# Opens or closes the web site of the preproduction to connections from outside the WireGuard tunnel
# (D-249). Installed as /usr/local/sbin/ppf-preprod-access by bootstrap-server.sh, run as root:
#
#   ppf-preprod-access open      anyone who gives the password reaches the site (demonstration)
#   ppf-preprod-access close     the WireGuard tunnel only, as before
#   ppf-preprod-access status
#   ppf-preprod-access guest-set     sets the guests' password (identifier: collectifs), read on standard input
#   ppf-preprod-access guest-remove  removes the guests' access; the team's password is untouched
#
# Only the public site changes: the back-office, the signing pages and the push service stay behind the
# tunnel. The site is never indexed in either position. The proxy restarts (a few seconds).
set -euo pipefail

# shellcheck source=/dev/null
. /etc/ppf/deploy.conf   # PPF_DATA_DIR

readonly ENV_FILE="$PPF_DATA_DIR/proxy/.env"
readonly TUNNEL="10.8.0.0/24"
readonly EVERYONE="0.0.0.0/0 ::/0"

fail() { echo "ERROR: $*" >&2; exit 1; }

current() {
    local line
    line="$(grep -m1 '^PREPROD_ALLOWED_RANGES=' "$ENV_FILE" || true)"
    line="${line#PREPROD_ALLOWED_RANGES=}"
    line="${line#\'}"
    echo "${line%\'}"
}

status() {
    if [ "$(current)" = "$EVERYONE" ]; then
        echo "open: the preproduction site answers anyone who gives the password"
    else
        echo "closed: the preproduction site answers the WireGuard tunnel only"
    fi
}

apply() {
    local ranges="$1" revision release tmp
    revision="$(cat "$PPF_DATA_DIR/preproduction/deployed-revision" 2>/dev/null || true)"
    release="$PPF_DATA_DIR/preproduction/releases/$revision"
    [ -n "$revision" ] && [ -f "$release/infra/proxy/compose.yml" ] || fail "no deployed preproduction release found"
    # An older release ignores the setting: the site would stay closed, or worse, be believed closed.
    grep -q 'PREPROD_ALLOWED_RANGES' "$PPF_DATA_DIR/proxy/conf/sites/preproduction.caddy" \
        || fail "the deployed preproduction does not know this setting yet: deploy a newer version first"
    grep -q 'PREPROD_ALLOWED_RANGES' "$release/infra/proxy/compose.yml" \
        || fail "the deployed preproduction does not know this setting yet: deploy a newer version first"
    grep -q "^PREPROD_BASIC_AUTH_HASH='\\\$2" "$ENV_FILE" || fail "no password is set for the preproduction pages"
    umask 077
    tmp="$(mktemp "$ENV_FILE.XXXXXX")"
    grep -v '^PREPROD_ALLOWED_RANGES=' "$ENV_FILE" > "$tmp" || true
    printf "PREPROD_ALLOWED_RANGES='%s'\n" "$ranges" >> "$tmp"
    mv "$tmp" "$ENV_FILE"
    # The setting is read when the container starts: Compose recreates it because its environment changed.
    docker compose -f "$release/infra/proxy/compose.yml" --env-file "$ENV_FILE" up -d --remove-orphans
    status
}

readonly GUEST_USER="collectifs"

restart_proxy() {
    local revision release
    revision="$(cat "$PPF_DATA_DIR/preproduction/deployed-revision" 2>/dev/null || true)"
    release="$PPF_DATA_DIR/preproduction/releases/$revision"
    [ -n "$revision" ] && [ -f "$release/infra/proxy/compose.yml" ] || fail "no deployed preproduction release found"
    grep -q 'PREPROD_GUEST_AUTH_HASH' "$PPF_DATA_DIR/proxy/conf/sites/preproduction.caddy" \
        || fail "the deployed preproduction does not know the guest access yet: deploy a newer version first"
    grep -q 'PREPROD_GUEST_AUTH_HASH' "$release/infra/proxy/compose.yml" \
        || fail "the deployed preproduction does not know the guest access yet: deploy a newer version first"
    docker compose -f "$release/infra/proxy/compose.yml" --env-file "$ENV_FILE" up -d --remove-orphans
}

# Rewrites the guest lines of the settings; "$1" empty removes them.
write_guest() {
    local hash="$1" tmp
    umask 077
    tmp="$(mktemp "$ENV_FILE.XXXXXX")"
    grep -v '^PREPROD_GUEST_AUTH_' "$ENV_FILE" > "$tmp" || true
    if [ -n "$hash" ]; then
        printf "PREPROD_GUEST_AUTH_USER=%s\nPREPROD_GUEST_AUTH_HASH='%s'\n" "$GUEST_USER" "$hash" >> "$tmp"
    fi
    mv "$tmp" "$ENV_FILE"
}

guest_set() {
    local password hash
    # Read here, never given as an argument: an argument shows in the list of processes.
    IFS= read -r password || true
    # Sent from Windows, the line ends with a carriage return that is not part of the password.
    password="${password%$'\r'}"
    [ "${#password}" -ge 12 ] || fail "the guests' password needs at least 12 characters"
    hash="$(printf '%s' "$password" | docker exec -i ppf-proxy-caddy-1 caddy hash-password | tail -n 1)"
    password=""
    [[ "$hash" == '$2'* ]] || fail "the password could not be hashed"
    write_guest "$hash"
    restart_proxy
    echo "guest access set (identifier: $GUEST_USER). Only the hash of the password is kept."
}

guest_remove() {
    write_guest ""
    restart_proxy
    echo "guest access removed; the team's password is unchanged."
}

[ "$(id -u)" -eq 0 ] || fail "run as root (sudo ppf-preprod-access ...)"
[ -f "$ENV_FILE" ] || fail "$ENV_FILE is missing"

case "${1:-}" in
    open) apply "$EVERYONE" ;;
    close) apply "$TUNNEL" ;;
    status) status ;;
    guest-set) guest_set ;;
    guest-remove) guest_remove ;;
    *) sed -n '2,10p' "$0" >&2; exit 2 ;;
esac
