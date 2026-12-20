#!/usr/bin/env python3
"""Fails when the published POM declares a dependency the README says is not there.

The README promises Compose foundation, ui and animation, and no other transitive
dependency. This checks the POM that JitPack would serve, so that promise cannot
quietly become false.
"""
import sys
import xml.etree.ElementTree as ET

ALLOWED = {
    ("androidx.compose.ui", "ui"),
    ("androidx.compose.foundation", "foundation"),
    ("androidx.compose.animation", "animation"),
    # The Kotlin runtime every Kotlin library ships. "No other dependency" in the
    # README is about libraries an app has to think about, not the language runtime.
    ("org.jetbrains.kotlin", "kotlin-stdlib"),
}

NAMESPACE = {"m": "http://maven.apache.org/POM/4.0.0"}

root = ET.parse(sys.argv[1]).getroot()

unexpected = []
found = []
for dependency in root.findall("m:dependencies/m:dependency", NAMESPACE):
    group = dependency.findtext("m:groupId", default="", namespaces=NAMESPACE)
    artifact = dependency.findtext("m:artifactId", default="", namespaces=NAMESPACE)
    found.append(f"{group}:{artifact}")
    if (group, artifact) not in ALLOWED:
        unexpected.append(f"{group}:{artifact}")

for dependency in root.findall("m:dependencyManagement/m:dependencies/m:dependency", NAMESPACE):
    group = dependency.findtext("m:groupId", default="", namespaces=NAMESPACE)
    artifact = dependency.findtext("m:artifactId", default="", namespaces=NAMESPACE)
    scope = dependency.findtext("m:scope", default="", namespaces=NAMESPACE)
    kind = dependency.findtext("m:type", default="", namespaces=NAMESPACE)
    if not (group == "androidx.compose" and artifact == "compose-bom" and scope == "import" and kind == "pom"):
        unexpected.append(f"{group}:{artifact} (dependencyManagement)")

print("Declared dependencies: " + ", ".join(found))

if unexpected:
    print("Dependencies the README does not promise:")
    for item in unexpected:
        print(f"  {item}")
    sys.exit(1)

print("Only Compose foundation, ui, animation and the Kotlin runtime are declared.")
