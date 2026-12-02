#!/bin/sh
# Minimal bootstrapper: downloads Gradle 8.5 on first use, then runs it.
# Needs: a JDK (java on PATH) and internet. Set ANDROID_HOME before building.
set -e
GRADLE_USER_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"
DIST="$GRADLE_USER_HOME/wrapper/dists/gradle-8.5-bin"
if [ ! -x "$DIST/gradle-8.5/bin/gradle" ]; then
  echo "Downloading Gradle 8.5..."
  mkdir -p "$DIST"
  # The download runs in a SUBSHELL. The old version did a
  # plain cd into the dist folder and never came back, so
  # gradle then ran from the dist folder and every CI build
  # failed with "does not contain a Gradle build".
  ( cd "$DIST" || exit 1
    if command -v curl >/dev/null; then curl -L -o gradle.zip "https://services.gradle.org/distributions/gradle-8.5-bin.zip"
    elif command -v wget >/dev/null; then wget -O gradle.zip "https://services.gradle.org/distributions/gradle-8.5-bin.zip"
    else echo "Need curl or wget to download Gradle."; exit 1; fi
    unzip -o -q gradle.zip )
fi
exec "$DIST/gradle-8.5/bin/gradle" "$@"
