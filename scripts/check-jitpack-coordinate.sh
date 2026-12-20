#!/usr/bin/env bash
# Checks the coordinates the documentation tells people to paste.
#
# A green build of this repository says nothing about JitPack: JitPack builds its own checkout and
# derives the groupId from the repository name. So every coordinate the docs advertise is resolved
# in a throwaway consumer project that declares nothing else.
#
# The coordinates are read out of the documentation, not out of gradle.properties, so this cannot
# drift from what is published. A snapshot coordinate is what the docs hand people today, so it must
# resolve and a failure is fatal. A release coordinate is only checked once its tag exists, because
# until then JitPack has nothing to serve for it.
set -euo pipefail
cd "$(dirname "$0")/.."

mapfile -t coordinates < <(grep -rhoE 'com\.github\.eyadmkv:tactile:[A-Za-z0-9._-]+' README.md site 2>/dev/null | sort -u)
if [ ${#coordinates[@]} -eq 0 ]; then
  echo "The documentation advertises no coordinate at all." >&2
  exit 1
fi

snapshots=()
releases=()
for coordinate in "${coordinates[@]}"; do
  case "$coordinate" in
    *-SNAPSHOT) snapshots+=("$coordinate") ;;
    *) releases+=("$coordinate") ;;
  esac
done

echo "Documented snapshots: ${snapshots[*]:-none}"
echo "Documented releases:  ${releases[*]:-none}"

to_resolve=("${snapshots[@]}")
for coordinate in "${releases[@]}"; do
  tag=${coordinate##*:}
  if git tag --list | grep -qx "$tag"; then
    to_resolve+=("$coordinate")
  else
    echo "$coordinate is advertised but $tag does not exist yet, so JitPack has nothing to serve for it."
  fi
done

if [ ${#to_resolve[@]} -eq 0 ]; then
  echo "Nothing to resolve."
  exit 0
fi

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cat > "$work/settings.gradle.kts" <<'GRADLE'
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
rootProject.name = "consumer"
GRADLE
{
  # The artifact is an AAR, so the consumer has to be an Android library: a plain java project has no
  # variant that accepts one.
  echo 'plugins { id("com.android.library") version "9.5.0" }'
  echo 'android {'
  echo '    namespace = "consumer"'
  echo '    compileSdk = 37'
  echo '    compileSdkMinor = 1'
  echo '    defaultConfig { minSdk = 24 }'
  echo '}'
  echo 'dependencies {'
  for coordinate in "${to_resolve[@]}"; do
    echo "    implementation(\"$coordinate\")"
  done
  echo '}'
  cat <<'GRADLE'
tasks.register("resolveIt") {
    doLast {
        configurations.getByName("debugCompileClasspath").resolve().forEach { println("resolved ${it.name}") }
    }
}
GRADLE
} > "$work/build.gradle.kts"

cat > "$work/gradle.properties" <<'GRADLE'
# JitPack rebuilds a branch snapshot after every push, and while it does the metadata request can
# time out. Give it room, then retry a bounded number of times below.
systemProp.org.gradle.internal.http.connectionTimeout=60000
systemProp.org.gradle.internal.http.socketTimeout=60000
GRADLE

echo "Resolving in a throwaway project: ${to_resolve[*]}"
resolved=0
for attempt in 1 2 3; do
  if ./gradlew -p "$work" resolveIt --no-daemon --console=plain; then
    resolved=1
    break
  fi
  echo "attempt $attempt of 3 failed, waiting for JitPack before trying again" >&2
  sleep 30
done

if [ "$resolved" -ne 1 ]; then
  echo "A documented coordinate does not resolve. Fix the coordinate where it is documented, not this check." >&2
  exit 1
fi
echo "Every coordinate the documentation advertises resolves."
