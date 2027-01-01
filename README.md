<div align="center">

<img src="branding/velunara-banner.png" alt="Velunara Browser" width="100%">

<br><br>

# Velunara

**Velunara is an independent Android browser project built with open-source components, GeckoView and a Material 3 Expressive interface. Not an official Petal or Mozilla application.**

<br>

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/dark/badge-gecko.svg"><img src="docs/readme/light/badge-gecko.svg" alt="GeckoView 161" height="26"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/dark/badge-m3e.svg"><img src="docs/readme/light/badge-m3e.svg" alt="Material 3 Expressive" height="26"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/dark/badge-extensions.svg"><img src="docs/readme/light/badge-extensions.svg" alt="Add-ons Ready" height="26"></picture>
  <br>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/dark/badge-android.svg"><img src="docs/readme/light/badge-android.svg" alt="Android 8.0+" height="26"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/dark/badge-kotlin.svg"><img src="docs/readme/light/badge-kotlin.svg" alt="Kotlin 2.4 + Compose" height="26"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/dark/badge-gpl.svg"><img src="docs/readme/light/badge-gpl.svg" alt="GPL-3.0" height="26"></picture>
  <br>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/dark/badge-prs.svg"><img src="docs/readme/light/badge-prs.svg" alt="PRs Welcome" height="26"></picture>
</p>

<br>

[Design system](design/DESIGN_SYSTEM.md) · [Changelog](CHANGELOG.md) · [Features](#features) · [Screenshots](#screenshots) · [Quick Facts](#quick-facts) · [Permissions](#permissions) · [Build](#building) · [FAQ](FAQs.md)

</div>

## Launch kit and downloads

The public project page is published from [`docs/`](docs/) through GitHub Pages. It includes the approved launch-kit gallery, animation preview, social image and current project links.

- [Velunara project page](https://koalasan.github.io/Velunara/)
- [Latest GitHub release](https://github.com/KoalaSan/Velunara/releases/latest)
- [Source and release history](https://github.com/KoalaSan/Velunara)

The launch-kit source packages are retained under [`source-assets/`](source-assets/) and [`resource-packs/`](resource-packs/) for review and future integration. They are not runtime dependencies of the app.

<br>

Velunara is an independently branded Android browser project based on open-source Petal code and using Mozilla's GeckoView engine and Android Components, not the system WebView. Velunara is not affiliated with or endorsed by Petal or Mozilla. Pages render like Firefox, Firefox add-ons work, and a built-in blocker cancels ad and tracker requests before they load. The interface is 100% Kotlin and Jetpack Compose in Material 3 Expressive.

**Latest GitHub release v1.2.3** · [Release notes](https://github.com/KoalaSan/Velunara/releases/tag/v1.2.3) · [Changelog](CHANGELOG.md)

<br>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/divider-dark.svg">
    <img src="docs/readme/divider-light.svg" alt="" width="100%">
  </picture>
</p>

## <img src="docs/readme/shape-1.svg" height="26" align="top"> Quick Facts

<table width="100%">
<thead><tr><th align="left" width="28%">Attribute</th><th align="left">Details</th></tr></thead>
<tbody>
<tr><td><b>App</b></td><td>Velunara Browser (<code>com.velunara.browser</code>), latest GitHub release v1.2.3</td></tr>
<tr><td><b>Platform</b></td><td>Android 8.0 and above (API 26+), compile and target SDK 36</td></tr>
<tr><td><b>Engine</b></td><td>Mozilla GeckoView 159.0 with Mozilla Android Components 159.0.1</td></tr>
<tr><td><b>Language</b></td><td>100% Kotlin 2.4 (about 660 source files, no Java), JVM 17 target</td></tr>
<tr><td><b>UI</b></td><td>Jetpack Compose (BOM 2026.09) and Material 3 Expressive (<code>material3 1.5.0-alpha22</code>)</td></tr>
<tr><td><b>Ad &amp; tracker blocking</b></td><td>Built-in <code>velunara_network_blocker</code> WebExtension with EasyList, uBlock uAssets and Hagezi lists, plus Gecko Enhanced Tracking Protection (Strict by default)</td></tr>
<tr><td><b>Extensions</b></td><td>Firefox WebExtensions: add-on manager, AMO, .xpi import, 10 built-in add-ons</td></tr>
<tr><td><b>Sync</b></td><td>Optional encrypted sync through a folder you own (bookmarks, history, passwords, tabs, Send to device)</td></tr>
<tr><td><b>Builds</b></td><td>GitHub only (in-app updater); production requires the authorized permanent signing key</td></tr>
<tr><td><b>Languages</b></td><td>28 translations</td></tr>
<tr><td><b>License</b></td><td>GNU GPL v3.0</td></tr>
</tbody>
</table>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/divider-dark.svg">
    <img src="docs/readme/divider-light.svg" alt="" width="100%">
  </picture>
</p>

## <img src="docs/readme/shape-2.svg" height="26" align="top"> Screenshots

<div align="center">

**Capturas reales de Velunara (versión de desarrollo)**

<img src="docs/assets/inicio.jpg" alt="Velunara — inicio" width="30%">
<img src="docs/assets/ajustes.jpg" alt="Velunara — ajustes" width="30%">
<img src="docs/assets/ia.jpg" alt="Velunara — integración de IA" width="30%">

<img src="docs/assets/claro.jpg" alt="Velunara — tema claro" width="30%">
<img src="docs/assets/oscuro.jpg" alt="Velunara — tema oscuro" width="30%">
<img src="docs/assets/sistema.jpg" alt="Velunara — tema del sistema" width="30%">

[Ver la galería completa](https://koalasan.github.io/Velunara/#galeria) · [Recursos visuales](resource-packs/)

<sub>Capturas de desarrollo; algunas funciones pueden cambiar antes de una versión estable.</sub>

</div>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/divider-dark.svg">
    <img src="docs/readme/divider-light.svg" alt="" width="100%">
  </picture>
</p>

## <img src="docs/readme/shape-3.svg" height="26" align="top"> Features

<table width="100%">
<tr>
<td width="50%" valign="top">
<h4><img src="docs/readme/shape-4.svg" height="18" align="top"> Firefox engine</h4>
GeckoView 159 and Mozilla Android Components handle rendering, tabs, downloads, prompts and sync. One active tab is mounted at a time; background tabs live in <code>BrowserStore</code>.
</td>
<td width="50%" valign="top">
<h4><img src="docs/readme/shape-5.svg" height="18" align="top"> Built-in blocking</h4>
A bundled WebExtension cancels ad and tracker requests before they are sent, with early cosmetic filtering. A 7-section Privacy &amp; Security page covers HTTPS-only, DNS-over-HTTPS, fingerprinting and more.
</td>
</tr>
<tr>
<td width="50%" valign="top">
<h4><img src="docs/readme/shape-6.svg" height="18" align="top"> Material 3 Expressive</h4>
35 expressive shapes, spring motion, predictive back, dynamic colour from your wallpaper, a true-black AMOLED theme and an optional Liquid Glass look.
</td>
<td width="50%" valign="top">
<h4><img src="docs/readme/shape-7.svg" height="18" align="top"> Tab organisation</h4>
Workspaces, collapsible tab folders, pinned tabs and a Glance peek sheet, with a Chrome-style tab grid transition.
</td>
</tr>
<tr>
<td width="50%" valign="top">
<h4><img src="docs/readme/shape-8.svg" height="18" align="top"> Downloads &amp; media</h4>
Downloads use Mozilla's download service, so cookies and private mode carry over. Media3 ExoPlayer with picture-in-picture, a reader mode with read-aloud, and a yt-dlp based media grabber.
</td>
<td width="50%" valign="top">
<h4><img src="docs/readme/shape-9.svg" height="18" align="top"> Sync &amp; optional AI</h4>
Sync and send tabs through a folder you own, with no account needed. An optional assistant uses your own key for Gemini, OpenAI, Anthropic, Groq or a local Ollama.
</td>
</tr>
</table>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/divider-dark.svg">
    <img src="docs/readme/divider-light.svg" alt="" width="100%">
  </picture>
</p>

## <img src="docs/readme/shape-4.svg" height="26" align="top"> Permissions

Velunara asks only when a feature is actively invoked:

| Permission | Purpose |
| :--- | :--- |
| `INTERNET` & `ACCESS_NETWORK_STATE` | Loading web pages and detecting connection state. |
| `CAMERA` & `RECORD_AUDIO` | Requested only when a web page prompts for camera/mic access or QR code scanning. |
| `ACCESS_FINE_LOCATION` | Optional; prompted strictly per site with granular allow/block toggles. |
| `READ_MEDIA_*` & storage | Uploading files, viewing downloaded PDFs, and local storage management. |
| `POST_NOTIFICATIONS` & foreground | Foreground services for ongoing downloads and background media playback. |
| `USE_BIOMETRIC` | Unlocking your local password safe with biometric authentication. |
| `VIBRATE` | Material 3 Expressive spring motion haptics and touch feedback. |
| `REQUEST_INSTALL_PACKAGES` | Optional built-in seamless updater for GitHub releases. |
| `SYSTEM_ALERT_WINDOW` | Optional floating island on devices running versions without Android 16 Live Updates. |

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/divider-dark.svg">
    <img src="docs/readme/divider-light.svg" alt="" width="100%">
  </picture>
</p>

## <img src="docs/readme/shape-5.svg" height="26" align="top"> Tech Stack

<table width="100%">
<thead><tr><th align="left" width="25%">Layer</th><th align="left" width="35%">Library / Tool</th><th align="left">Role</th></tr></thead>
<tbody>
<tr><td><b>Language</b></td><td>Kotlin 2.4 (Compose compiler 2.4.21)</td><td>All app code. KSP 2.3.13 for annotation processing.</td></tr>
<tr><td><b>Build</b></td><td>Android Gradle Plugin 9.4.0 · Gradle wrapper</td><td>Flavors for GitHub, Play and F-Droid, with ABI splits for arm64-v8a, armeabi-v7a, x86 and x86_64.</td></tr>
<tr><td><b>UI</b></td><td>Jetpack Compose BOM 2026.09 · Material 3 1.5.0-alpha22</td><td>Expressive components, springs and shape morphing (<code>graphics-shapes</code>), Liquid Glass via <code>backdrop</code>.</td></tr>
<tr><td><b>Engine</b></td><td>GeckoView 159.0.20261102144711</td><td>Rendering and the WebExtension runtime.</td></tr>
<tr><td><b>Browser components</b></td><td>Mozilla Android Components 159.0.1</td><td>Engine bridge, <code>BrowserStore</code>, downloads, prompts, site permissions, local bookmark, history and password storage.</td></tr>
<tr><td><b>DI &amp; navigation</b></td><td>Hilt 2.60.1 · Navigation Compose 2.10</td><td>Dependency injection and screen routing.</td></tr>
<tr><td><b>Media</b></td><td>Media3 1.11 (ExoPlayer, HLS, session) · yt-dlp library</td><td>Playback, background audio and the media grabber.</td></tr>
<tr><td><b>Storage</b></td><td>SQLite (<code>SQLiteOpenHelper</code>) · Android Keystore · Biometrics</td><td>History, bookmarks and the local password vault.</td></tr>
<tr><td><b>Optional tools</b></td><td>Shizuku API 13 · ML Kit · CameraX + ZXing</td><td>Privileged installs, on-device recognition and the QR scanner.</td></tr>
<tr><td><b>Platform</b></td><td>Min SDK 26 · Target SDK 36</td><td>Android 8.0 and newer.</td></tr>
</tbody>
</table>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/divider-dark.svg">
    <img src="docs/readme/divider-light.svg" alt="" width="100%">
  </picture>
</p>

## <img src="docs/readme/shape-6.svg" height="26" align="top"> Architecture

Velunara is a single Android app written in Kotlin. Mozilla's GeckoView renders pages, Mozilla Android Components keep tab, download and sync state in a `BrowserStore`, and Jetpack Compose draws the interface. The full write-up is in [architecture.md](architecture.md).

```mermaid
graph TD
    classDef core fill:#b81d63,stroke:#ffd9e3,stroke-width:2px,color:#ffffff
    classDef ui fill:#463647,stroke:#cfb8ce,stroke-width:1.5px,color:#fed7ff
    classDef engine fill:#224466,stroke:#78b3f0,stroke-width:1.5px,color:#e1f0ff
    classDef sec fill:#2b4c38,stroke:#85d6a4,stroke-width:1.5px,color:#e8f8ee

    Velunara["Velunara Browser (Kotlin)"]:::core
    Velunara --> UI["Material 3 Expressive UI<br/>compose / ui"]:::ui
    Velunara --> Engine["GeckoView 159 + Android Components 159.0.1<br/>engine / browser"]:::engine
    Velunara --> Privacy["Privacy and sync<br/>privacy / passwords / account"]:::sec
    Velunara --> Media["Media and downloads<br/>media / download"]:::ui

    UI --> U1["Shape morphing and spring motion"]:::ui
    UI --> U2["Liquid Glass, predictive back"]:::ui
    UI --> U3["Tab grid, workspaces, folders"]:::ui

    Engine --> E1["WebExtension runtime and add-on manager"]:::engine
    Engine --> E2["BrowserStore and VelunaraTabViewController"]:::engine
    Engine --> E3["Total Cookie Protection, Strict ETP"]:::engine

    Privacy --> P1["velunara_network_blocker WebExtension"]:::sec
    Privacy --> P2["Biometric password vault"]:::sec
    Privacy --> P3["Folder sync"]:::sec

    Media --> M1["Media3 ExoPlayer, PiP"]:::ui
    Media --> M2["Mozilla AbstractFetchDownloadService"]:::ui
    Media --> M3["yt-dlp media grabber"]:::ui
```

<details>
<summary><b>Package map</b></summary>
<br>

Paths are inside `app/src/main/java/com/velunara/browser/` unless noted:

| Area | Package path | Responsibility |
| :--- | :--- | :--- |
| **UI components** | `ui/` | Shared Material 3 Expressive components, glass effects, theme and haptics. |
| **Screens** | `compose/` | Home, tabs, settings, downloads, PDF and image viewers, extensions, AI. |
| **Engine** | `engine/` `browser/` | GeckoView runtime, `VelunaraTabViewController`, store bridge, cookie bridge. |
| **Media** | `media/` | Player, picture-in-picture, playback service. |
| **Downloads** | `download/` | Download state and UI on top of Mozilla's download service. |
| **Privacy and vault** | `privacy/` `passwords/` `security/` | Blocking settings, biometric vault and app lock. |
| **Account** | `account/` | Profile and sync through a folder you own. |
| **Built-in add-ons** | `app/src/main/assets/web_extensions/` | Ten bundled WebExtensions, including `velunara_network_blocker`. |
| **Startup profile** | `baselineprofile/` (repo root) | Baseline Profile for faster cold starts. |
| **Website** | `site/` (repo root) | Static project site, changelog and docs. |

</details>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/divider-dark.svg">
    <img src="docs/readme/divider-light.svg" alt="" width="100%">
  </picture>
</p>

## <img src="docs/readme/shape-7.svg" height="26" align="top"> Building

You need **JDK 17 or newer** and the Android SDK.

```bash
./gradlew assembleDebug      # debug APK
./gradlew assembleRelease    # release APK
```

The release APK is written to `app/build/outputs/apk/release/`. Or open the folder in Android Studio and run the `app` configuration on a device.

### Updates

The in-app updater reads the public releases of this repository
([KoalaSan/Velunara](https://github.com/KoalaSan/Velunara/releases)). APK assets are named with their
ABI (`Velunara-<version>-arm64-v8a-debug.apk`) so the app picks the right one for the device. Only the
source lives in the repository; APKs are published as release assets and never inside the APK bundle.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/divider-dark.svg">
    <img src="docs/readme/divider-light.svg" alt="" width="100%">
  </picture>
</p>

## <img src="docs/readme/shape-8.svg" height="26" align="top"> Contributing

Bug reports, ideas and pull requests are welcome, especially for browsing reliability, interface polish, privacy and documentation. Read the [code of conduct](CODE_OF_CONDUCT.md) first, and open an issue before starting a large change. For the visual rules, start with [design.md](design.md).

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/divider-dark.svg">
    <img src="docs/readme/divider-light.svg" alt="" width="100%">
  </picture>
</p>

## <img src="docs/readme/shape-9.svg" height="26" align="top"> Credits

- **[Petal](https://github.com/shreyagarwal72/petal)** by Vanshu Agarwal and contributors for the upstream browser. See [Third-party notices](THIRD_PARTY_NOTICES.md).

- **[Mozilla GeckoView](https://mozilla.github.io/geckoview/)** and Mozilla Android Components for the engine and browser components.
- **[Hagezi](https://github.com/hagezi/dns-blocklists)** and **[uBlock Origin uAssets](https://github.com/uBlockOrigin/uAssets)** for the filter lists. Their licences are in `site/assets/licenses/`.
- **[Shizuku](https://github.com/RikkaApps/Shizuku)** by RikkaApps for the optional privileged API.
- **[Material 3 Expressive](https://m3.material.io/)** for the design language.

## <img src="docs/readme/shape-1.svg" height="26" align="top"> License

Velunara is free software under the [GNU General Public License v3.0](LICENSE.md).

