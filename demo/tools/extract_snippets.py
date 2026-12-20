#!/usr/bin/env python3
"""Extracts the snippet regions from Snippets.kt into SnippetsText.kt.

Each region is marked in Snippets.kt with

    // snippet:name
    ... code ...
    // end:name

and becomes a String property on the Snippets object, holding exactly that code. The demo prints
those strings in its code panels, so the panels cannot drift from the code that runs.
"""
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SOURCE = os.path.join(ROOT, "src", "main", "kotlin", "com", "eyadmkv", "tactile", "demo", "Snippets.kt")
TARGET = os.path.join(ROOT, "src", "main", "kotlin", "com", "eyadmkv", "tactile", "demo", "SnippetsText.kt")

PATTERN = re.compile(r"^// snippet:(\w+)\n(.*?)^// end:\1\n", re.S | re.M)


def extract(text):
    return {name: body.rstrip("\n") for name, body in PATTERN.findall(text)}


def escape(code):
    return code.replace("$", "${'$'}")


def render(regions):
    parts = [
        "package com.eyadmkv.tactile.demo",
        "",
        "// Generated from Snippets.kt by tools/extract_snippets.py. Do not edit by hand.",
        "// SnippetSourceTest fails when this file and Snippets.kt disagree.",
        "",
        "internal object Snippets {",
    ]
    for name in sorted(regions):
        parts.append('    val %s: String = """' % name)
        parts.append(escape(regions[name]))
        parts.append('""".trimIndent()')
        parts.append("")
    parts.append("}")
    parts.append("")
    return "\n".join(parts)


def main():
    with open(SOURCE, encoding="utf-8") as handle:
        text = handle.read()
    regions = extract(text)
    if not regions:
        sys.exit("no snippet regions found in %s" % SOURCE)
    rendered = render(regions)
    with open(TARGET, "w", encoding="utf-8") as handle:
        handle.write(rendered)
    print("wrote %d snippets: %s" % (len(regions), ", ".join(sorted(regions))))


if __name__ == "__main__":
    main()
