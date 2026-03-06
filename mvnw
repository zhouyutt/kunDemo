#!/bin/sh
# ----------------------------------------------------------------------------
# Maven Wrapper bootstrap script (POSIX)
# - Downloads Maven Wrapper jar if missing
# - Uses it to download/run a pinned Maven distribution
# ----------------------------------------------------------------------------

set -eu

BASE_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
WRAPPER_DIR="$BASE_DIR/.mvn/wrapper"
WRAPPER_JAR="$WRAPPER_DIR/maven-wrapper.jar"
WRAPPER_PROPS="$WRAPPER_DIR/maven-wrapper.properties"

if [ ! -f "$WRAPPER_PROPS" ]; then
  echo "Missing $WRAPPER_PROPS" 1>&2
  exit 1
fi

download() {
  url="$1"
  dest="$2"

  mkdir -p "$(dirname -- "$dest")"

  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$url" -o "$dest"
    return 0
  fi
  if command -v wget >/dev/null 2>&1; then
    wget -q "$url" -O "$dest"
    return 0
  fi

  echo "Need curl or wget to download $url" 1>&2
  exit 1
}

get_prop() {
  key="$1"
  # properties are simple key=value; ignore comments/blank lines
  sed -n "s/^[[:space:]]*$key[[:space:]]*=[[:space:]]*//p" "$WRAPPER_PROPS" | tail -n 1
}

WRAPPER_URL=$(get_prop "wrapperUrl")
if [ -z "${WRAPPER_URL:-}" ]; then
  echo "Missing wrapperUrl in $WRAPPER_PROPS" 1>&2
  exit 1
fi

if [ ! -f "$WRAPPER_JAR" ]; then
  echo "Downloading Maven Wrapper jar..." 1>&2
  download "$WRAPPER_URL" "$WRAPPER_JAR"
fi

JAVA_BIN="${JAVA_HOME:-}/bin/java"
if [ ! -x "$JAVA_BIN" ]; then
  JAVA_BIN="java"
fi

exec "$JAVA_BIN" \
  -Dmaven.multiModuleProjectDirectory="$BASE_DIR" \
  -classpath "$WRAPPER_JAR" \
  org.apache.maven.wrapper.MavenWrapperMain \
  "$@"

