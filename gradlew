#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
D="${GRADLE_USER_HOME:-$HOME/.gradle}/pz-bootstrap"
if [ ! -x "$D/gradle-8.9/bin/gradle" ]; then
 mkdir -p "$D"
 curl -fL https://services.gradle.org/distributions/gradle-8.9-bin.zip -o "$D/gradle.zip"
 unzip -oq "$D/gradle.zip" -d "$D"
fi
exec "$D/gradle-8.9/bin/gradle" "$@"
