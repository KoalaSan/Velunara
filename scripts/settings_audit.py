#!/usr/bin/env python3
"""Audit settings Compose code for user-visible literals and missing locale keys.

This is intentionally conservative: it reports candidates for review rather than rewriting
strings automatically, because provider names, URLs and model identifiers are valid literals.
"""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
SETTINGS = ROOT / "app/src/main/java/com/velunara/browser/compose/settings"
LITERAL = re.compile(r'\b(?:Text|title|subtitle|label|placeholder)\s*(?:\([^\n]*?\)|=)\s*"([^"\n]+)"')
SKIP = {"", "https://", "http://"}

hits = []
for path in sorted(SETTINGS.rglob("*.kt")):
    for line_no, line in enumerate(path.read_text(encoding="utf-8", errors="ignore").splitlines(), 1):
        for match in LITERAL.finditer(line):
            value = match.group(1).strip()
            if value in SKIP or value.startswith("http") or value.startswith("#"):
                continue
            hits.append((str(path.relative_to(ROOT)), line_no, value))

print(f"settings_literal_candidates={len(hits)}")
for path, line, value in hits:
    print(f"{path}:{line}: {value}")
