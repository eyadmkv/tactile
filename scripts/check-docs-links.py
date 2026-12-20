#!/usr/bin/env python3
"""Fails when a relative link or image in the docs points at a file that is not here.

Links to other sites are not checked. This guards what the repository itself
promises: that a path written in a document exists.
"""
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DOCS = ["README.md", "CONTRIBUTING.md", "docs"]
LINK = re.compile(r"!?\[[^\]]*\]\(([^)]+)\)")

missing = []
for target in DOCS:
    path = os.path.join(ROOT, target)
    files = [path] if os.path.isfile(path) else [
        os.path.join(base, name)
        for base, _, names in os.walk(path)
        for name in names
        if name.endswith(".md")
    ]
    for doc in files:
        with open(doc, encoding="utf-8") as handle:
            text = handle.read()
        for link in LINK.findall(text):
            link = link.split("#")[0].strip()
            if not link or "://" in link or link.startswith("mailto:"):
                continue
            resolved = os.path.normpath(os.path.join(os.path.dirname(doc), link))
            if not os.path.exists(resolved):
                missing.append(f"{os.path.relpath(doc, ROOT)}: {link}")

if missing:
    print("Links that point at nothing:")
    for item in missing:
        print(f"  {item}")
    sys.exit(1)

print("Every relative link and image in the docs points at a file that exists.")
