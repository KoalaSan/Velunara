#!/usr/bin/env python3
"""Inventory Android string coverage without treating night/API qualifiers as locales."""
from pathlib import Path
import json, re
import sys

ROOT = Path(__file__).resolve().parents[1] / "app/src/main/res"
PATTERN = re.compile(r'<string\s+[^>]*?name="([^"]+)"')

def keys(folder: Path):
    result = set()
    for path in folder.glob("*.xml"):
        result.update(PATTERN.findall(path.read_text(encoding="utf-8", errors="ignore")))
    return result

base = keys(ROOT / "values")
entries = {}
for path in (ROOT / "values").glob("*.xml"):
    for match in re.finditer(r'(<string\s+[^>]*?name="([^"]+)"[^>]*>.*?</string>)', path.read_text(encoding="utf-8"), re.S):
        entries[match.group(2)] = match.group(1)
report = {"base_keys": len(base), "locales": {}}
for folder in sorted(ROOT.glob("values-*")):
    qualifier = folder.name.removeprefix("values-")
    if qualifier in {"night", "v31"} or qualifier.startswith("night-"):
        continue
    present = keys(folder)
    missing = sorted(base - present)
    if "--apply" in sys.argv and missing:
        target = folder / "strings.xml"
        existing = target.read_text(encoding="utf-8") if target.exists() else "<resources>\n</resources>\n"
        additions = "\n    <!-- Explicit English fallback; native translation can replace these entries without changing keys. -->\n"
        additions += "\n".join("    " + entries[name] for name in missing) + "\n"
        target.write_text(existing.replace("</resources>", additions + "</resources>"), encoding="utf-8")
        present = keys(folder)
        missing = sorted(base - present)
    report["locales"][qualifier] = {
        "present": len(present),
        "missing": missing,
        "missing_count": len(missing),
    }
print(json.dumps(report, ensure_ascii=False, indent=2))
