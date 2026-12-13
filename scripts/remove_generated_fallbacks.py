from pathlib import Path
import re

root = Path(__file__).resolve().parents[1] / "app/src/main/res"
for path in root.glob("values-*/strings.xml"):
    text = path.read_text(encoding="utf-8")
    marker = "    <!-- Explicit English fallback; native translation can replace these entries without changing keys. -->"
    if marker not in text:
        continue
    text = re.sub(r"\n" + re.escape(marker) + r".*?(?=\n</resources>)", "", text, flags=re.S)
    path.write_text(text, encoding="utf-8")
