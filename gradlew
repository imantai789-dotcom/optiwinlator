#!/bin/sh
set -e

APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
DIST_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}/wrapper/dists/gradle-8.10.2-bin"
DIST_FILE="$DIST_HOME/gradle-8.10.2-bin.zip"
GRADLE_HOME="$DIST_HOME/gradle-8.10.2"

if [ ! -x "$GRADLE_HOME/bin/gradle" ]; then
    mkdir -p "$DIST_HOME"
    if [ ! -f "$DIST_FILE" ]; then
        curl -sSfL "https://services.gradle.org/distributions/gradle-8.10.2-bin.zip" -o "$DIST_FILE"
    fi
    unzip -q -o "$DIST_FILE" -d "$DIST_HOME"
fi

exec "$GRADLE_HOME/bin/gradle" -p "$APP_HOME" "$@"
