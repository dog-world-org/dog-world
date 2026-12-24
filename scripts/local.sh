#!/usr/bin/env bash
# Runs Dog World on your own Ubuntu or Kubuntu computer, for testing and review.
#
#   scripts/local.sh setup     first time: checks the tools, makes the database, builds, first OWNER, starts
#   scripts/local.sh start     starts the app (http://localhost:8080)
#   scripts/local.sh stop      stops the app
#   scripts/local.sh restart   stops and starts the app
#   scripts/local.sh status    is it running, which version
#   scripts/local.sh logs      follows the app's log (Ctrl+C to leave)
#   scripts/local.sh update    gets the latest main, builds and tests it, restarts the app
#   scripts/local.sh owner     makes the first OWNER account (asks for email and password)
#
# It uses its own PostgreSQL container, so the development database (port 5433) and any other
# PostgreSQL on the computer are left alone. Everything it keeps is in ~/.dogworld/review.
# Nothing here deletes data. To start over with an empty database, see docs/Local.md.

set -euo pipefail

REPO="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
HOME_DIR="${DOGWORLD_REVIEW_HOME:-$HOME/.dogworld/review}"
KEY_FILE="$HOME/.dogworld/master-key"
DB_PASSWORD_FILE="$HOME_DIR/db-password"
DB_CONTAINER="dogworld-review-db"
DB_VOLUME="dogworld-review-pgdata"
DB_PORT="${DOGWORLD_REVIEW_DB_PORT:-5434}"
DB_IMAGE="postgres:19"
APP_PORT=8080
JAR="$HOME_DIR/dogworld.jar"
PID_FILE="$HOME_DIR/app.pid"
LOG_FILE="$HOME_DIR/app.log"
GRADLE="${GRADLE_HOME:+$GRADLE_HOME/bin/}gradle"

say() { printf '\n== %s\n' "$*"; }
fail() { printf '\nStopped: %s\n' "$*" >&2; exit 1; }

# ---- checks --------------------------------------------------------------------------------------

major_version() { grep -oE '[0-9]+' | head -1; }

check_tools() {
    say "Checking the tools"
    command -v java >/dev/null || fail "Java is not installed. Install JDK 25: sudo apt install openjdk-25-jdk"
    local java_major
    java_major=$(java -version 2>&1 | grep -m1 -i version | sed -E 's/.*version "([0-9]+).*/\1/')
    [ "${java_major:-0}" -ge 25 ] || fail "Java 25 or newer is needed, this is Java $java_major."
    command -v "$GRADLE" >/dev/null || fail "Gradle is not installed. Get the latest from https://gradle.org/releases/ and set GRADLE_HOME."
    command -v node >/dev/null || fail "Node.js is not installed. Install Node.js 26."
    local node_major
    node_major=$(node --version | major_version)
    [ "$node_major" -ge 26 ] || fail "Node.js 26 or newer is needed, this is $(node --version)."
    command -v docker >/dev/null || fail "Docker is not installed."
    docker info >/dev/null 2>&1 || fail "Docker is not reachable. Start it (sudo systemctl start docker) and make sure you are in the docker group (sudo usermod -aG docker \$USER, then sign out and in)."
    command -v curl >/dev/null || fail "curl is not installed: sudo apt install curl"
    echo "Java $java_major, $("$GRADLE" --version 2>/dev/null | grep -m1 '^Gradle'), Node $(node --version), $(docker --version)"
}

# ---- secrets -------------------------------------------------------------------------------------

make_secret_file() {
    # Made once and never overwritten: the database and the stored secrets depend on them.
    local file="$1"
    if [ ! -s "$file" ]; then
        mkdir -p "$(dirname "$file")"
        (umask 077 && openssl rand -base64 32 > "$file")
        echo "Made $file"
    fi
}

# ---- database ------------------------------------------------------------------------------------

start_database() {
    if docker ps --format '{{.Names}}' | grep -qx "$DB_CONTAINER"; then
        return
    fi
    if docker ps -a --format '{{.Names}}' | grep -qx "$DB_CONTAINER"; then
        say "Starting the database"
        docker start "$DB_CONTAINER" >/dev/null
    else
        say "Making the database ($DB_IMAGE on 127.0.0.1:$DB_PORT)"
        port_in_use "$DB_PORT" && fail "Port $DB_PORT is already used. Pick another: DOGWORLD_REVIEW_DB_PORT=5435 scripts/local.sh setup"
        docker run -d --name "$DB_CONTAINER" --restart unless-stopped \
            -e POSTGRES_DB=dogworld -e POSTGRES_USER=dogworld \
            -e POSTGRES_PASSWORD="$(cat "$DB_PASSWORD_FILE")" \
            -p "127.0.0.1:$DB_PORT:5432" -v "$DB_VOLUME:/var/lib/postgresql" "$DB_IMAGE" >/dev/null
    fi
    for _ in $(seq 1 30); do
        docker exec "$DB_CONTAINER" pg_isready -U dogworld -d dogworld >/dev/null 2>&1 && return
        sleep 1
    done
    fail "The database did not start. See: docker logs $DB_CONTAINER"
}

# The app is given only the database address, user, password and master key, as environment variables
# (not command line arguments, which other users of the computer can see).
# Call it inside ( ... ) so the variables stay out of the rest of the script.
export_app_environment() {
    export DOGWORLD_DB_URL="jdbc:postgresql://localhost:$DB_PORT/dogworld"
    export DOGWORLD_DB_USER=dogworld
    DOGWORLD_DB_PASSWORD="$(cat "$DB_PASSWORD_FILE")"
    DOGWORLD_MASTER_KEY="$(cat "$KEY_FILE")"
    export DOGWORLD_DB_PASSWORD DOGWORLD_MASTER_KEY
}

set_setting() {
    # The value goes in on standard input, so it is not shown by ps or kept in the shell history.
    printf '%s\n' "$2" | (export_app_environment && java -jar "$JAR" settings set "$1" >/dev/null)
    echo "  $1 set"
}

# ---- build ---------------------------------------------------------------------------------------

build() {
    say "Building and testing (gradle build), a few minutes"
    (cd "$REPO" && "$GRADLE" build --console=plain -q)
    local built
    built=$(ls "$REPO"/backend/build/libs/dogworld-*.jar | grep -v -- '-plain.jar' | head -1)
    mkdir -p "$HOME_DIR"
    # The running app keeps its own copy, so a build never changes it underneath.
    cp "$built" "$JAR.new"
    git -C "$REPO" log -1 --format='%h %s (%cd)' --date=short > "$HOME_DIR/version.new"
    echo "Built $(cat "$HOME_DIR/version.new")"
}

install_new_build() {
    mv "$JAR.new" "$JAR"
    mv "$HOME_DIR/version.new" "$HOME_DIR/version"
}

# ---- run -----------------------------------------------------------------------------------------

port_in_use() { (exec 3<>"/dev/tcp/127.0.0.1/$1") 2>/dev/null; }

running_pid() {
    [ -f "$PID_FILE" ] || return 1
    local pid
    pid=$(cat "$PID_FILE")
    kill -0 "$pid" 2>/dev/null && grep -q dogworld "/proc/$pid/cmdline" 2>/dev/null && echo "$pid"
}

start() {
    [ -f "$JAR" ] || fail "Nothing built yet. Run: scripts/local.sh setup"
    if pid=$(running_pid); then
        echo "Already running (process $pid) on http://localhost:$APP_PORT"
        return
    fi
    port_in_use "$APP_PORT" && fail "Port $APP_PORT is used by another program. See which: sudo ss -ltnp 'sport = :$APP_PORT'"
    start_database
    say "Starting Dog World"
    mkdir -p "$HOME_DIR/media"
    # exec, so the saved process number is the app's own. nohup keeps it running when the terminal closes.
    (cd "$HOME_DIR" && export_app_environment && exec nohup java -jar "$JAR" >>"$LOG_FILE" 2>&1 < /dev/null) &
    echo $! > "$PID_FILE"
    for _ in $(seq 1 90); do
        if curl -fs "http://127.0.0.1:$APP_PORT/actuator/health" >/dev/null 2>&1; then
            echo "Running: http://localhost:$APP_PORT  ($(cat "$HOME_DIR/version"))"
            return
        fi
        running_pid >/dev/null || { tail -n 30 "$LOG_FILE"; fail "The app stopped while starting. Last lines of $LOG_FILE are above."; }
        sleep 1
    done
    fail "The app did not answer within 90 seconds. See: scripts/local.sh logs"
}

stop() {
    if ! pid=$(running_pid); then
        echo "Not running."
        rm -f "$PID_FILE"
        return
    fi
    say "Stopping Dog World (process $pid)"
    kill "$pid"
    for _ in $(seq 1 30); do
        kill -0 "$pid" 2>/dev/null || { rm -f "$PID_FILE"; echo "Stopped."; return; }
        sleep 1
    done
    fail "It did not stop within 30 seconds. Process $pid is still there."
}

status() {
    if pid=$(running_pid); then
        echo "Running (process $pid) on http://localhost:$APP_PORT"
    else
        echo "Not running."
    fi
    [ -f "$HOME_DIR/version" ] && echo "Version: $(cat "$HOME_DIR/version")"
    docker ps --filter "name=^${DB_CONTAINER}$" --format 'Database: {{.Status}} ({{.Names}}, 127.0.0.1:'"$DB_PORT"')' 2>/dev/null || true
}

# ---- commands ------------------------------------------------------------------------------------

setup() {
    check_tools
    make_secret_file "$KEY_FILE"
    make_secret_file "$DB_PASSWORD_FILE"
    start_database
    build
    install_new_build

    say "Settings for a review on this computer (plain http, first aid guides shown before a vet signs)"
    set_setting dogworld.jwt.secure-cookie false
    set_setting dogworld.email.log-links true
    set_setting dogworld.content.preview-in-review true
    set_setting dogworld.media-dir "$HOME_DIR/media"
    set_setting dogworld.public-url "http://localhost:$APP_PORT"

    start
    owner
}

owner() {
    [ -f "$JAR" ] || fail "Nothing built yet. Run: scripts/local.sh setup"
    say "First OWNER account (made only while there is no OWNER)"
    local email password
    read -r -p "Your email for the OWNER account (Enter to skip): " email
    [ -n "$email" ] || { echo "Skipped. Later: scripts/local.sh owner"; return; }
    read -r -s -p "Password (10 or more characters, not shown): " password
    echo
    [ "${#password}" -ge 10 ] || fail "The password needs 10 or more characters."
    set_setting dogworld.bootstrap-owner-email "$email"
    set_setting dogworld.bootstrap-owner-password "$password"
    # The account is made as the app starts.
    stop
    start
    # The account exists now, so the stored password is no longer needed.
    set_setting dogworld.bootstrap-owner-password ""
    echo "Sign in at http://localhost:$APP_PORT/signin as $email"
}

update() {
    say "Getting the latest main"
    local branch
    branch=$(git -C "$REPO" branch --show-current)
    [ "$branch" = "main" ] || fail "This checkout is on '$branch', not main. Switch with: git -C $REPO switch main"
    [ -z "$(git -C "$REPO" status --porcelain)" ] || fail "This checkout has uncommitted changes. Commit or stash them first."
    git -C "$REPO" pull --ff-only origin main
    build
    stop
    install_new_build
    # New migrations run as the app starts.
    start
}

case "${1:-}" in
    setup) setup ;;
    start) start ;;
    stop) stop ;;
    restart) stop; start ;;
    owner) owner ;;
    status) status ;;
    logs) tail -n 100 -f "$LOG_FILE" ;;
    update) update ;;
    *) sed -n '2,16p' "$0" | sed 's/^# \{0,1\}//'; exit 1 ;;
esac
