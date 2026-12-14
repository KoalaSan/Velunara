# Velunara Search providers

Velunara Search is the local interface. The selected provider receives the query and returns its own result page inside GeckoView.

| Provider | Web results | Client API used here | Client-only viability | Notes |
| --- | --- | --- | --- | --- |
| Google | Yes | None | External results | A general web-results API requires Google credentials and quota. |
| DuckDuckGo | Yes | None | External results | The configured HTTPS search URL is used. |
| Startpage | Yes | None | External results | The configured HTTPS search URL is used. |
| Brave Search | Yes | None | External results | The Search API requires an authorized subscription or key. |
| Bing | Yes | None | External results | Bing web search APIs require an authorized key and quota. |
| SearXNG | Depends on instance | None | External results | The configured public instance selector remains the existing browser setting. |
| Qwant | Yes | None | External results | No client credential or authorized general-results API is bundled. |
| Ecosia | Yes | None | External results | The configured HTTPS search URL is used. |
| Custom engines | Depends on the template | None | External results | Existing `%s` and `{searchTerms}` templates are reused. |

The APK contains no provider key, scraping code, proxy, result HTML parser, or additional telemetry. A future integrated provider can implement a normalized result model only after its documented terms permit client-side presentation in a third-party interface.
