#!/usr/bin/env python3
"""Regenerate the HTTPS catalog from pinned CC0 Plenary OPML and live articles."""
import concurrent.futures
import re
import json
from pathlib import Path
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET

BASE = "https://raw.githubusercontent.com/plenaryapp/awesome-rss-feeds/9ab2482cae9031a5a39635c887fcfc8ece7e130a/"
COUNTRIES = {
    "Spain": ("ES", "es"), "Mexico": ("MX", "es"), "France": ("FR", "fr"),
    "Germany": ("DE", "de"), "Brazil": ("BR", "pt"), "Italy": ("IT", "it"),
    "Japan": ("JP", "ja"), "United Kingdom": ("GB", "en"),
    "United States": ("US", "en"), "Australia": ("AU", "en"),
    "Canada": ("CA", "en"), "Ireland": ("IE", "en"), "India": ("IN", "en"),
    "Nigeria": ("NG", "en"), "South Africa": ("ZA", "en"),
    "Indonesia": ("ID", "id"), "Poland": ("PL", "pl"), "Ukraine": ("UA", "uk"),
}
TOPICS = {"Tech": "technology", "Science": "science", "Space": "science",
          "Sports": "sports", "Football": "sports", "Books": "culture",
          "Music": "culture", "Business & Economy": "business", "Environment": "science"}

# Publisher-operated endpoints, checked with the same live validator as Plenary.
SPAIN = (
    ("El País", "https://feeds.elpais.com/mrss-s/pages/ep/site/elpais.com/portada", "general"),
    ("El País · Tecnología", "https://feeds.elpais.com/mrss-s/pages/ep/site/elpais.com/section/tecnologia/portada", "technology"),
    ("El País · Cultura", "https://feeds.elpais.com/mrss-s/pages/ep/site/elpais.com/section/cultura/portada", "culture"),
    ("elDiario.es", "https://www.eldiario.es/rss/", "general"),
    ("Público", "https://www.publico.es/rss/", "general"),
    ("RTVE Noticias", "https://www.rtve.es/rss/noticias.xml", "general"),
    ("RTVE Deportes", "https://www.rtve.es/rss/deportes.xml", "sports"),
    ("20minutos", "https://www.20minutos.es/rss/", "general"),
    ("Europa Press", "https://www.europapress.es/rss/rss.aspx", "general"),
    ("La Vanguardia", "https://www.lavanguardia.com/rss/home.xml", "general"),
    ("La Vanguardia · Economía", "https://www.lavanguardia.com/rss/economia.xml", "business"),
    ("La Vanguardia · Cultura", "https://www.lavanguardia.com/rss/cultura.xml", "culture"),
    ("elEconomista.es", "https://www.eleconomista.es/rss/rss-economia.php", "business"),
    ("Expansión", "https://e00-expansion.uecdn.es/rss/portada.xml", "business"),
    ("El Mundo", "https://e00-elmundo.uecdn.es/elmundo/rss/portada.xml", "general"),
    ("ABC", "https://www.abc.es/rss/feeds/abcPortada.xml", "general"),
    ("Xataka", "https://www.xataka.com/index.xml", "technology"),
    ("Genbeta", "https://www.genbeta.com/index.xml", "technology"),
    ("Xataka Android", "https://www.xatakandroid.com/index.xml", "technology"),
    ("Magnet", "https://magnet.xataka.com/index.xml", "general"),
    ("Espinof", "https://www.espinof.com/index.xml", "culture"),
    ("SINC", "https://www.agenciasinc.es/rss/feed/noticias", "science"),
    ("AS", "https://as.com/rss/tags/ultimas_noticias.xml", "sports"),
    ("Marca", "https://e00-marca.uecdn.es/rss/portada.xml", "sports"),
    ("Mundo Deportivo", "https://www.mundodeportivo.com/rss/home.xml", "sports"),
)



def fetch(url):
    request = urllib.request.Request(url, headers={"User-Agent": "Velunara RSS/1.0"})
    with urllib.request.urlopen(request, timeout=9) as response:
        if response.url.startswith("https://"):
            return response.url, response.read(4 * 1024 * 1024 + 1)
    raise ValueError("Non-HTTPS redirect")


def extract(path, country, language, category):
    _, data = fetch(BASE + urllib.parse.quote(path))
    for node in ET.fromstring(re.sub(rb"&(?!#?[a-zA-Z0-9]+;)", b"&amp;", data)).iter("outline"):
        url = node.get("xmlUrl", "").strip()
        name = node.get("title") or node.get("text")
        if url.startswith(("https://", "http://")) and name:
            yield ("https://" + url.split("://", 1)[1], name, country, language, category)


def check(candidate):
    url, name, country, language, category = candidate
    try:
        final, data = fetch(url)
        if len(data) > 4 * 1024 * 1024:
            return None
        root = ET.fromstring(data)
        tag = root.tag.split("}")[-1].lower()
        if tag not in ("rss", "rdf", "feed"):
            return None
        for item in root.iter():
            if item.tag.split("}")[-1] not in ("item", "entry"):
                continue
            fields = {}
            for child in item:
                key = child.tag.split("}")[-1]
                if key == "link" and child.get("rel", "alternate") != "alternate":
                    continue
                fields[key] = child.get("href") or "".join(child.itertext()).strip()
            link = urllib.parse.urljoin(final, fields.get("link", ""))
            if fields.get("title") and fields.get("link") and link.startswith("https://"):
                lang = root.attrib.get("{http://www.w3.org/XML/1998/namespace}lang") or root.findtext("channel/language") or language
                return dict(url=final, name=name, country=country,
                            language=lang.strip().replace("_", "-").split("-")[0].lower(),
                            category=category)
    except Exception:
        return None


def main():
    candidates = [(url, name, "ES", "es", category) for name, url, category in SPAIN]
    for name, (country, language) in COUNTRIES.items():
        candidates.extend(extract(f"countries/without_category/{name}.opml", country, language, "general"))
    for name, category in TOPICS.items():
        candidates.extend(extract(f"recommended/without_category/{name}.opml", "", "", category))
    unique = {item[0]: item for item in reversed(candidates)}
    with concurrent.futures.ThreadPoolExecutor(max_workers=36) as pool:
        checked = list(pool.map(check, unique.values()))
    valid = [item for item in checked if item]
    failed = [item[0] for item, result in zip(unique.values(), checked) if result is None]
    catalog = list({item["url"]: item for item in reversed(valid)}.values())
    catalog.sort(key=lambda item: (item["country"] != "ES", item["country"], item["name"].casefold()))
    print(f"{len(catalog)} verified of {len(unique)} candidates", flush=True)
    if len(catalog) < 200:
        raise SystemExit("Catalog requires at least 200 live feeds")
    target = Path(__file__).resolve().parents[1] / "app/src/main/assets/news/catalog.json"
    target.write_text(json.dumps(catalog, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    report = Path(__file__).resolve().parents[2] / "research/feed-verification-report.md"
    lines = ["# Velunara Feed & News source verification", "", f"- Candidates checked: {len(unique)}", f"- Operational RSS/Atom feeds: {len(catalog)}", f"- Failed or invalid feeds: {len(failed)}", "", "## Failed or invalid URLs", ""]
    lines.extend(f"- {url}" for url in sorted(failed))
    report.write_text("\n".join(lines) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
