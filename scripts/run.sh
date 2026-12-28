#!/usr/bin/env sh
set -eu

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
APP_JAR="$SCRIPT_DIR/app.jar"
BUNDLED_JAVA="$SCRIPT_DIR/jre/bin/java"

if [ -x "$BUNDLED_JAVA" ]; then
    exec "$BUNDLED_JAVA" -Dfile.encoding=UTF-8 -jar "$APP_JAR" "$@"
else
    exec java -Dfile.encoding=UTF-8 -jar "$APP_JAR" "$@"
fi