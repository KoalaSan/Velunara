#!/usr/bin/env python3
"""Report real Android translation coverage; generated English fallbacks are not counted."""
from pathlib import Path
import json, re

ROOT = Path(__file__).resolve().parents[1] / "app/src/main/res"
PATTERN = re.compile(r'<string\s+([^>]*)name="([^"]+)"[^>]*>(.*?)</string>', re.S)
def load(folder):
    out = {}
    for path in folder.glob("*.xml"):
        for attrs, name, value in PATTERN.findall(path.read_text(encoding="utf-8", errors="ignore")):
            out[name] = re.sub(r"\s+", " ", re.sub(r"<[^>]+>", "", value)).strip()
    return out

base = load(ROOT / "values")
report = {"base_keys": len(base), "locales": {}}
for folder in sorted(ROOT.glob("values-*")):
    q = folder.name.removeprefix("values-")
    if q in {"night", "v31"} or q.startswith("night-"):
        continue
    current = load(folder)
    translated = 0
    fallback = 0
    missing = []
    for key, english in base.items():
        value = current.get(key)
        if value is None:
            missing.append(key)
        elif value != english and value:
            translated += 1
        else:
            fallback += 1
    report["locales"][q] = {
        "translated_or_existing": translated,
        "english_fallback_or_identical": fallback,
        "missing": len(missing),
        "real_percent": round(translated * 100 / len(base), 2),
        "missing_keys": missing,
    }
print(json.dumps(report, ensure_ascii=False, indent=2))
