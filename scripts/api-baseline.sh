#!/usr/bin/env bash
# The binary API surface of the release artifact, as one committed text file.
#
# binary-compatibility-validator does not recognise the Kotlin that AGP 9 builds in, so this reads
# the AAR's classes with javap instead. Same idea as that tool: `dump` regenerates the baseline,
# `check` fails when the artifact and the baseline disagree.
#
#   ./gradlew :apiDump     writes api/tactile.api
#   ./gradlew :apiCheck    fails if the artifact no longer matches it
set -euo pipefail

mode="${1:-check}"
aar="${2:-build/outputs/aar/tactile-release.aar}"
baseline="api/tactile.api"
javap="${JAVA_HOME:+$JAVA_HOME/bin/}javap"

# javap is part of the JDK, and the baseline is written with the JDK the build already needs.
# Pinned, because a different javap can reword a line and turn a no-op into a diff.
javap_version="$("$javap" -version 2>&1 | head -1)"
case "$javap_version" in
  17.*) ;;
  *)
    echo "This baseline is written with javap 17; found ${javap_version:-none}." >&2
    echo "Point JAVA_HOME at a JDK 17 and run again." >&2
    exit 1
    ;;
esac

if [ ! -f "$aar" ]; then
  echo "No artifact at $aar. Run ./gradlew :bundleReleaseAar first." >&2
  exit 1
fi

work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
unzip -q -o "$aar" classes.jar -d "$work"
unzip -q -o "$work/classes.jar" -d "$work/classes"

# Generated lambdas, when-mappings and Kotlin's synthetic holders are not part of the surface.
classes=$(
  cd "$work/classes"
  find . -name '*.class' \
    | sed 's|^\./||; s|\.class$||' \
    | grep -vE '\$\$|\$[0-9]+$|WhenMappings|\$sam\$' \
    | tr '/' '.' \
    | LC_ALL=C sort
)

# Only types Kotlin marks public. An internal class is not part of what a caller can name, and
# keeping it here would make a rename of an internal modifier node a breaking change.
dump() {
  cd "$work/classes"
  echo "# Tactile binary API surface."
  echo "# Regenerate with ./gradlew :apiDump. Reviewed by hand when it changes."
  for class in $classes; do
    body=$("$javap" -public -classpath . "$class" | sed '/^Compiled from/d')
    case "$body" in
      public*) ;;
      *) continue ;;
    esac
    echo
    echo "== $class"
    # A mangled name is an internal declaration inside a public class, and access$ is the
    # compiler's bridge to a private one.
    printf '%s\n' "$body" | grep -vE '\$tactile|access\$' || true
  done
}

case "$mode" in
  dump)
    mkdir -p "$(dirname "$baseline")"
    dump > "$baseline"
    echo "Wrote $baseline"
    ;;
  check)
    if [ ! -f "$baseline" ]; then
      echo "No baseline at $baseline. Run ./gradlew :apiDump and commit it." >&2
      exit 1
    fi
    if ! diff -u "$baseline" <(dump) > "$work/api.diff"; then
      echo "The artifact's API no longer matches $baseline:" >&2
      head -120 "$work/api.diff" >&2
      echo >&2
      echo "If the change is intended, run ./gradlew :apiDump and commit the result." >&2
      exit 1
    fi
    echo "The artifact's API matches $baseline"
    ;;
  *)
    echo "Usage: $0 [dump|check] [path-to-aar]" >&2
    exit 2
    ;;
esac
