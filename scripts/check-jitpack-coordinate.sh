#!/usr/bin/env bash
# Checks the coordinate the documentation tells people to paste.
#
# A green build of this repository says nothing about JitPack: JitPack builds its own checkout and
# derives the groupId from the repository name. So the documented coordinate is resolved in a
# throwaway consumer project that declares nothing else.
#
# Before the first tag there is nothing for JitPack to serve, so the check reports that the
# coordinate is unproven rather than failing. Once a tag exists, a coordinate that does not resolve
# fails the build.
set -euo pipefail
cd "$(dirname "$0")/.."

version=$(grep -E '^VERSION_NAME=' gradle.properties | cut -d= -f2)
coordinate="com.github.eyadmkv:tactile:v${version}"
echo "Documented coordinate: $coordinate"

if ! grep -rqF "$coordinate" README.md site 2>/dev/null; then
  echo "The documentation does not mention $coordinate. Fix the docs, or this check." >&2
  exit 1
fi

if ! git tag --list | grep -qx "v${version}"; then
  echo "No v${version} tag yet, so JitPack has nothing to serve. The coordinate stays unproven until there is one."
  exit 0
fi

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cat > "$work/settings.gradle.kts" <<'GRADLE'
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
rootProject.name = "consumer"
GRADLE
cat > "$work/build.gradle.kts" <<GRADLE
plugins { java }
java { toolchain { languageVersion = JavaLanguageVersion.of(17) } }
dependencies { implementation("$coordinate") }
tasks.register("resolveIt") {
    doLast {
        configurations.getByName("compileClasspath").resolve().forEach { println("resolved \${it.name}") }
    }
}
GRADLE

echo "Resolving $coordinate in a throwaway project"
./gradlew -p "$work" resolveIt --no-daemon --console=plain || {
  echo "$coordinate does not resolve. Fix the coordinate where it is documented, not this check." >&2
  exit 1
}
echo "$coordinate resolved."
