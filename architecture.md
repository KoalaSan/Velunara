# Velunara Browser Architecture (architecture.md)

## 1. Unified Engine Architecture: Single Engine View & BrowserStore
Velunara Browser employs a consolidated, production-grade browser engine architecture modeled after Firefox / Fenix. All tabs, browser surfaces, and WebExtensions run on a single unified engine stack:
- **Engine Core**: `org.mozilla.geckoview:geckoview` 159.0.20261102144711
- **Component Stack**: Mozilla Android Components 159.0.1 (`concept-engine`, `browser-engine-gecko`, `browser-state`, `browser-store`, `feature-downloads`, `service-firefox-accounts`)
- **Runtime Singleton**: `com.velunara.browser.engine.gecko.VelunaraGeckoRuntime` configures Firefox Enhanced Tracking Protection (ETP), Total Cookie Protection, cookie banner blocker, safe browsing, and WebExtensions.
- **Authoritative Cookie Bridge**: `VelunaraGeckoCookieBridge` interfaces with GeckoView's `StorageController` with strict isolation between standard and private tab contexts.
- **Built-in Network Blocker**: `velunara_network_blocker` WebExtension intercepts all subresource network requests at `webRequest.onBeforeRequest` and runs early cosmetic CSS injection at `document_start`.
- **Unified Tab Surface**: `VelunaraTabSurface` defines the tab contract across active `VelunaraTabViewController` and background `PlaceholderTabController` instances.

### Single-Engine View Architecture (Fenix Model)
Instead of allocating a separate `GeckoView` / `SurfaceView` texture per open tab (which caused GPU memory exhaustion and render-thread stall ANRs), Velunara uses a **single active tab viewport**:
1. **Single View Controller (`VelunaraTabViewController`)**:
   - `BrowserActivity` maintains one retained `singleTabViewController` instance mounted in `contentFrame`.
   - When switching tabs (`showAlbum()`), the outgoing tab is demoted to a lightweight `PlaceholderAlbumController` (preserving its title, URL, favicon, and thumbnail) while its engine session remains managed in `BrowserStore`.
   - The newly selected tab session is bound and rendered in `singleTabViewController.render(session)`.
2. **Background Tabs**:
   - Background tabs do NOT allocate native Android views or SurfaceViews.
   - Background tab sessions are tracked inside `BrowserStore`. Inactive tabs can be suspended to session state envelopes by `VelunaraTabSuspender` under memory pressure.
3. **Consolidated Engine Bridge (`VelunaraEngineBridge`)**:
   - Centralizes static engine utilities, download dispatching, intent routing, profile resolution, and user agent generation.
   - Replaced legacy static helpers from deprecated `VelunaraGeckoView`.

```mermaid
graph TD
    A[BrowserActivity.java] --> B[VelunaraTabViewController.kt (Single Active View)]
    A --> C[VelunaraEngineStore / BrowserStore]
    C --> D[GeckoEngine / EngineSession Pool]
    D --> E[GeckoRuntime Singleton / GeckoSession]
    B --> E
    A --> F[BrowserContainer (Tab Manager)]
    F --> G[PlaceholderAlbumController (Background Tabs)]
    A --> H[ComposeView Bridging Container]
    H --> I[Jetpack Compose M3 UI Screens]
```

---

## 2. Delegate Ownership & Activity Recreation Rebinding
Velunara browser delegates implement the `VelunaraOwnedDelegate` contract to survive Android Activity recreations without leaking stale closures or tearing down live Gecko sessions:
- `VelunaraPromptDelegateWrapper`: Expressive Material 3 prompts (alerts, auth, file pickers, choices, credit card prompts) with fallback forwarding.
- `VelunaraPermissionDelegateWrapper`: Runtime permissions (camera, microphone, geolocation) with automatic Android permission requests.
- `VelunaraContentDelegateWrapper`: Dynamic title, URL, crash recovery, and security changes.
- **Dynamic Rebinding**: When an Activity is recreated, `VelunaraTabViewController.bindTab()` calls `rebind()` on all owned delegates, updating the volatile activity supplier without re-instantiating delegates on active Gecko sessions.

---

## 3. Store-Driven State & APZ Touch Filtering
State synchronization is strictly unidirectional and reactive:
1. **BrowserStore Observation**:
   - `BrowserActivity` subscribes to `VelunaraEngineStore.observeManually()` in `onCreate()`.
   - Loading completion, refresh resets, omnibox updates, and back stack states are driven directly from store actions.
2. **APZ (Async Pan Zoom) Overscroll Arbitration**:
   - Pull-to-refresh checks `PanZoomController.onTouchEventForDetailResult` (`canOverscrollTop()`) in `VelunaraTabViewController`.
   - Distinguishes document-level overscroll top from inner scroll containers (overflow divs, carousels), preventing false refresh triggers.

---

## 4. ComposeView Bridging Pattern & ViewTree Requirements
Velunara embeds Jetpack Compose modular screens into `BrowserActivity` using dynamic `ComposeView` bridging:
- Primary container is a plain `FrameLayout contentFrame` in `activity_main.xml`; pull-to-refresh is Mozilla's `SwipeRefreshFeature` on each `VelunaraTabViewController` (see "Pull-to-refresh" below).
- Sub-screens (Settings, Tab Switcher, Downloads, History, Bookmarks, Omnibox, Credits, Reader, Incognito Home) are generated via companion bridge objects.
- ViewTree lifecycle, ViewModel store, and saved state registry owners are explicitly wired:
```kotlin
composeView.apply {
    setViewTreeLifecycleOwner(activity)
    setViewTreeViewModelStoreOwner(activity)
    setViewTreeSavedStateRegistryOwner(activity)
    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
}
```

---

## 5. Subpackage Directory Structure
- `com.velunara.browser.activity`: Core activities (`BrowserActivity`, `SettingsActivity`, `VelunaraPwaActivity`).
- `com.velunara.browser.browser`: Core browser tab contracts (`VelunaraTabViewController`, `PlaceholderAlbumController`, `AlbumController`, `BrowserContainer`).
- `com.velunara.browser.engine.gecko`: Engine integrations (`VelunaraEngineStore`, `VelunaraEngineBridge`, `VelunaraGeckoRuntime`, `VelunaraTabSuspender`).
- `com.velunara.browser.compose`: Jetpack Compose UI surfaces (settings, tabs, omnibox, context menus, video player).
- `com.velunara.browser.predictive`: Predictive back gesture coordination, blur snapshots, and transition curves.
- `com.velunara.browser.media`: Video overlays, PiP coordination, and `VelunaraMediaBridge`.
- `com.velunara.browser.download`: Download UI and state, backed by Mozilla's `AbstractFetchDownloadService`.
- `com.velunara.browser.pwa`: Progressive Web App (PWA) manifest installation and notification manager.
- `com.velunara.browser.passwords`: Hardware-backed credential vault and autofill.
- `com.velunara.browser.ui.glass`: Liquid glass material rendering and background blurs.
- `com.velunara.browser.ui.theme`: Material 3 Expressive theme tokens and anti-slop design system.


## Pull-to-refresh

Gesture and behavior are Mozilla's: `VelunaraVerticalSwipeRefreshLayout` (port of Fenix's `VerticalSwipeRefreshLayout`) + `SwipeRefreshFeature`, Gecko's `canOverscrollTop`, and the refresh watchdog. Only the visuals are selectable (`VelunaraPullRefreshStyle`, pref `sp_pull_refresh_style`, snapshot state in `VelunaraLayoutState`):

- `VelunaraPullRefreshIndicator` (ui/components) is the Compose dispatcher used by `ComposeEngineViewport`, `VelunaraRefreshBarBridge.bindRefreshBar` and `VelunaraCustomTabActivity`. `CURRENT` delegates to `RefreshBarLoadingIndicatorLazy`; the other Compose styles share one `PullRefreshTimeline` (`shown`, `ready` haptic + pop, bouncy settle, soft exit; progress read in the draw phase only) and live in `ui/components/pullrefresh/` (OvercastMorph, WavyArc, MorphLadder, LiquidBridge).
- `FIREFOX` is not drawn by Compose. In that style `VelunaraVerticalSwipeRefreshLayout` shows SwipeRefreshLayout's own circle (child 0, found by position because R8 renames `CircleImageView`), offset below the status/top bar with `setProgressViewOffset` and colored from MaterialTheme via `VelunaraPullRefreshNativeTheme`. In every other style the circle stays hidden (alpha 0, elevation 0, skipped in `drawChild`).
- The layout observes `VelunaraLayoutState` itself (`SnapshotStateObserver`, re-checked at each `ACTION_DOWN`), so a style change, even mid-refresh, never leaves two spinners or none.
- Settings previews (`PullRefreshStylePreview`) run the same composables on a fake progress; the Firefox preview is a Compose replica because the real view cannot be hosted in the sheet.

## Liquid Glass Architecture & Performance Rules

1. **Single Glass State Holder (`GlassPrefs` & `LocalGlassPrefs`)**:
   - `com.velunara.browser.ui.glass.GlassPrefs` is initialized in `VelunaraApplication.onCreate()` (main process only) and registers a single strong-referenced `SharedPreferences.OnSharedPreferenceChangeListener`.
   - `LocalGlassPrefs.current` reads `GlassPrefs.state` directly (no `compositionLocalOf` default caching), so live preference updates propagate immediately without a restart.
   - `@Composable` functions must never call `PreferenceManager.getDefaultSharedPreferences` or `registerOnSharedPreferenceChangeListener` directly.
2. **Glass Tiers (`GlassTier`)**:
   - **Full**: Live backdrop recording, full blur, and `TextureView` page sampling (`wantTextureFromSettings`).
   - **Balanced** (default on mid-range): `SurfaceView` page rendering, backdrop frozen during scroll/fling and simplified with a smooth crossfade during transitions.
   - **Performance** (default on low-end): Solid tonal fill, no backdrop recording, `SurfaceView` page rendering.
3. **Jank & Motion Gating (`VelunaraJankTracker` & `MotionGate`)**:
   - `VelunaraJankTracker` samples every frame on API 24+ using a primitive ring buffer (allocation-free) and hysteresis (raises `isRollingJankHigh` above 15% over >= 30 frames, clears below 8%, resets on background).
   - `MotionGate.trackOnly(name)` records screen-level JankStats without driving `isAnimating`.
4. **Backdrop Recording Rules**:
   - `GlassBackdrop.recordSource()` records the source view once into `pageNode` and draws the page plus top/bottom mirrored strips from `pageNode`.
   - `GlassBackdrop.refresh()` skips recording during scroll/fling, when bars are collapsed or hidden, or when the window is unfocused.
   - `liveGlassWallpaperImpl` only re-records when `tick()` changes and respects `LIVE_RECORD_MIN_INTERVAL_NS`.
