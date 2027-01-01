# Velunara Architecture & Unified Repository Guidelines

## 1. Android project and distribution

- `app/` is the Android app. Shared browser code lives in `app/src/main`, with Compose screens under `compose/` and reusable UI under `ui/`. Keep namespace `com.velunara.browser` and production app ID `es.koalasan.velunara` after the authorized independent signing migration; debug is separate.
- The active Gradle configuration exposes debug and release build types. The Play and F-Droid flags are false. Folders and workflows inherited from distribution variants do not prove those variants are enabled.
- Use JDK 17 and the project's SDK. Typical tasks are `:app:assembleDebug`, `:app:testDebugUnitTest`, and `:app:lintDebug`. Use the existing local signing configuration when testing an in-place update.
- Keep keystores, tokens and local SDK paths out of Git. Before a release, verify the expected signing certificate, package ID and version, and generate a SHA-256 file.

## 2. Shared Engine & Architecture Boundaries

- **Single Engine & Downloader**: Mozilla's `AbstractFetchDownloadService` + `GeckoViewFetchClient` serves as the sole byte-moving HTTP engine for downloads across all variants (inheriting cookies, auth, private mode, and proxy directly from Gecko).
- **Source Separation**: Variant-specific code stays strictly partitioned across source sets (`src/play`, `src/noPlay`, `src/ads`, `src/noAds`, `src/github`). Common browser and engine logic stays in `src/main`.
- **Updater Rules**: Keep the in-app updater self-contained for GitHub builds. Never inject Google Play SDKs into non-Play flavors or common modules.

## 3. File Reading & Execution Hygiene

- Inspect targets precisely once, synthesize necessary context, and immediately apply concrete practical fixes.
- **One command per invocation**, no command chaining (`&&` / `||`).
- **Zero local Gradle builds on Termux**. Verification is performed through static code analysis and tests.
- Keep edits small, modular, and reviewable.

## 4. Git Branching, Release Base & CI Verification

- **Check all branch heads before branching or editing**: Never assume `main` / `origin/main` holds the latest app code. Before creating any working branch, fetch remotes and inspect all local and remote refs sorted by committer date (`git for-each-ref --sort=-committerdate refs/heads refs/remotes/origin`) to check whether any unmerged branch is ahead of `main`.
- **Never branch from a stale base**: If an active `feat/*` or `fix/*` branch contains newer commits not yet in `main`, do NOT silently branch from an older `main`. Merge/base from the true latest head or confirm the intended base commit with the user first.
- **Guard `main` against downgrades before merging or pushing**: Because pushing `main` triggers release/CI APK builds, verify before every merge or push to `main` that no newer active branch/version stack is being excluded or reverted (`git log` comparison against newest remote/local refs).
- **Always push major changes directly and verify GitHub CI**: Never open PRs unless the user explicitly asks for one. Push changes directly to `origin` (or trigger `workflow_dispatch` on a branch if an unmerged build is requested), and verify `Android CI/CD Build` completes with `conclusion: success` via `gh run`.

## 5. Text & Font Rules (enforced by `scripts/check_text_overflow.py` in CI)

Long unbroken strings (filenames, URLs, hosts, page titles, extension/profile names) must never be allowed to wrap without limit, especially in the wide Google Sans Flex headline tier. A sheet, dialog or card that shows one used to balloon over the whole screen and push its actions off-screen.

1. **Cap dynamic text.** Any `Text()` whose text is dynamic (not a string literal or `stringResource`) and that shows a title, name, filename, URL, host or domain MUST set `maxLines` and `overflow = TextOverflow.Ellipsis`. Use 1 line for URLs/hosts/meta and 2 for titles and names. A deliberate exception (e.g. the Reader's article headline) adds the comment `// text-overflow-ok: <reason>` inside the call.
2. **Right tier for the content.** Headline-tier styles (`VelunaraText.dialogTitle`, `sheetTitle`, `cardTitle`, `headline*`, `display*`) are for short fixed copy only. Filenames, hosts and URLs use `VelunaraText.sheetTitleCompact` (titles), `VelunaraText.urlText` (URLs) or `VelunaraText.listItemTitle` / `listItemMeta` (rows).
3. **Filenames keep their extension.** Shorten long filenames with `formatMiddleEllipsisFileName()` rather than a tail ellipsis. `VelunaraSheetHeader` already applies rules 1 to 3; reuse it for new sheets instead of hand-rolling a header.
4. **Fonts come from `VelunaraText` / `MaterialTheme.typography` only.** No hard-coded `fontSize`, `fontFamily` or `lineHeight` on a `Text`, so the user's font settings (family, axes, presets, scale) apply everywhere.
5. **Run the check** before pushing: `python3 scripts/check_text_overflow.py --list` (exit code 1 on any violation).


## Sistema de diseño Velunara

`design/DESIGN_SYSTEM.md` documenta el ZIP y la cobertura real. Edita `design/tokens/` y regenera con `python3 scripts/generate_design_tokens.py`. Usa `VelunaraExpressiveTheme`, `VelunaraText` y los componentes de `ui/containment` y `ui/kit`. Ejecuta las comprobaciones de tokens, diseño y desbordamiento antes de publicar. Mantén las transiciones respetando la preferencia de movimiento reducido y los textos visibles en recursos Android. El directorio actual se verificó sin remoto de Velunara. Configura únicamente un destino autorizado en `VelunaraOfficialLinks`.
