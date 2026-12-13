# Velunara Browser UI Inventory & Inconsistency Audit (UI_AUDIT.md)

**App**: Velunara Browser Android (`com.velunara.browser`)  
**Scope**: 634 Kotlin files, ~208,323 lines of code  
**Goal**: Complete scan of all UI primitives, containers, dialogs, controls, typography, motion, and screens to identify every distinct design variant and highlight visual/structural inconsistencies before establishing the permanent design system.

---

## 1. Icons

### 1.1 Icon Sources & Sets in Use

| Icon Source Variant | Usages (Files) | Primary File Paths | Appearance & Description | Inconsistency Notes |
| :--- | :--- | :--- | :--- | :--- |
| **A. Material Icons Rounded (`Icons.Rounded.*`)** | ~177 files (~950 call sites) | `ui/components/VelunaraOverflowMenuSheet.kt`, `compose/settings/screens/SettingsHubScreen.kt`, `compose/bookmarks/VelunaraBookmarksScreen.kt` | Soft, rounded corner caps and joins; 2dp stroke appearance; modern M3 aesthetic. | Dominant standard across the app, but mixed with Filled in several core screens. |
| **B. Material Icons Filled (`Icons.Filled.*`)** | 2 files (6 call sites) | `compose/tabs/VelunaraTabGridSwitcher.kt:52`, `ui/components/VelunaraOverflowMenuSheet.kt:25-30` | Sharp, solid geometric fills (`Tab`, `DesktopWindows`, `FindInPage`, `History`, `Share`, `Shield`). | **Clashes with Rounded icons** sitting right next to them in the same menu/switcher! |
| **C. ImageToolbox Custom Icons (`ImageToolboxIcons.*`)** | 2 files (42 imports) | `compose/settings/screens/AppearanceSettingsScreen.kt`, `compose/settings/screens/VelunaraLayoutSettingsSection.kt` | Specialized system vector glyphs (`HyperOS`, `IOS`, `Windows`, `Android`, `Animation`, `Cube`, `Slider`, `ToggleOn`, `Water`, `Percent`). | Visually distinct line weights and optical sizes compared to standard Material Rounded icons. |
| **D. Android Vector XMLs (`painterResource(R.drawable.*)`)** | 38 files | `res/drawable/ic_velunara_*.xml`, `ui/components/ExpressiveHeader.kt`, `compose/home/VelunaraHomeScreen.kt` | Custom Velunara brand icons, search engine logos, security shield states. | Varying stroke widths (1.5dp to 2.5dp) and viewport viewBox definitions (24x24 vs 48x48). |
| **E. Raw Text / Emoji Glyphs** | 12 files | `compose/tabs/VelunaraTabItem.kt`, `compose/tabs/VelunaraWorkspaceSheet.kt`, `compose/settings/screens/VelunaraFeaturedCarousel.kt` | System unicode emojis used as category or workspace indicators (e.g., 🌐, 🔒, 📁, 🎨). | Inconsistent rendering across Android OEM font engines (Samsung vs Pixel vs Xiaomi). |

### 1.2 Icon Sizes
Scanned across 634 files, icons use **10 different arbitrary sizes**:
- `14.dp` / `16.dp` (x48): Small metadata indicators, inline chips, and URL status badges.
- `18.dp` (x35): Dense secondary buttons, omnibox action icons.
- `20.dp` (x120): Standard dialog header leading icons and list row trailing actions.
- `22.dp` (x64): Bottom navigation bar icons and Quick Tools grid.
- `24.dp` (x210): Default Material 3 icon size.
- `28.dp` (x45): Dialog header hero badges and primary alert icons.
- `32.dp` (x28): Feature explainer and media picker thumbnails.
- `36.dp` / `40.dp` (x32): Large card badge containers.
- `48.dp` (x15): Settings Hub category card hero icons.

### 1.3 Icon Containers
Icon badges are constructed in 5 conflicting ways:
```
Variant 1: VelunaraGroupIconBadge (44-48dp, 12-16dp radius squircle, tonal container)
Variant 2: ExpressiveButtonShape Surface (36-42dp, smooth polygon/pill, primaryContainer)
Variant 3: CircleShape Box (32-40dp, 50% radius circular clip)
Variant 4: Raw RoundedCornerShape (8-16dp, arbitrary corners)
Variant 5: Uncontained Bare Icon (no background, floating directly on surface)
```
- **Variant 1 (`VelunaraGroupIconBadge`)**: Used in `SettingsHubScreen.kt`, `VelunaraPrivacyShieldSheet.kt`, `VelunaraExtensionsMenuSheet.kt`. 44–48dp box with `RoundedCornerShape(12.dp)` or `16.dp` and semantic color tokens (`PRIMARY`, `SECONDARY`, `TERTIARY`, `SURFACE_TONAL`).
- **Variant 2 (`Surface(shape = ExpressiveButtonShape)`)**: Used in `VelunaraDownloadConfirmationDialog.kt`, `VelunaraQuickToolsSheet.kt`, `VelunaraSiteInfoBottomSheet.kt`. Uses smooth polygon morph shapes.
- **Variant 3 (`CircleShape Box`)**: Used in `VelunaraWelcomeScreen.kt`, `VelunaraBookmarksScreen.kt`, `VelunaraHistoryScreen.kt`. Hardcoded `clip(CircleShape)` with fixed background.
- **Variant 4 (`RoundedCornerShape(8.dp)` to `14.dp`)**: Used in `VelunaraUploadChooser.kt`, `VelunaraQrGeneratorDialog.kt`.
- **Variant 5 (Bare Icons)**: Used in `VelunaraOverflowMenuSheet.kt` and `VelunaraAddressBar.kt`. Direct icons without background containment.

---

## 2. Containment Surfaces

### 2.1 Card, Container & Panel Styles

| Containment Variant | Usages | Primary File Paths | Appearance & Description | Inconsistency Notes |
| :--- | :--- | :--- | :--- | :--- |
| **A. `VelunaraGroup` (Segmented Group)** | 653 | `ui/containment/VelunaraContainment.kt`, `compose/settings/screens/TabsSettingsScreen.kt`, `compose/settings/screens/PrivacySettingsScreen.kt` | iOS/M3 Expressive connected card container. Top row has 24dp top corners + 6dp bottom; middle has 6dp; bottom has 6dp top + 24dp bottom; single row has 24dp all around. | The most polished list pattern in the app. However, several settings screens bypass it with raw cards. |
| **B. `VelunaraHeroCard` (Hero Banner)** | 80 | `account/VelunaraAccountScreen.kt`, `ui/components/VelunaraPrivacyShieldSheet.kt`, `compose/extensions/VelunaraExtensionsMenuSheet.kt` | Prominent 28–32dp rounded card, tonal container color, subtle outline or glass tint, 0–4dp elevation. | Used for top-level summaries, but corner radius varies between 28dp, 32dp, and `ExpressiveButtonShape`. |
| **C. `Surface` with `liquidGlassChrome`** | 362 | `ui/glass/`, `ui/containment/`, `ui/components/VelunaraAddressBar.kt`, `ui/components/VelunaraQuickToolsSheet.kt` | Live refractive glass: records window behind it every frame, adds directional specular sheen, chromatic edge blur, and subtle border. Falls back to solid tonal container. | Only active when user enables liquid glass. Sheen intensity varies wildly (0.12f to 0.65f) between screens. |
| **D. Generic `Card` / `Surface`** | ~2,535 | App-wide (e.g. `VelunaraDownloadManagerScreen.kt`, `VelunaraBookmarksScreen.kt`) | Plain Material 3 `Surface` or `Card` with hardcoded 12dp, 16dp, or 20dp corners, flat elevation, and default surfaceContainer colors. | Bypasses the Velunara containment system entirely; creates inconsistent vertical rhythm. |
| **E. Outlined Container** | 45 | `compose/tabs/VelunaraTabGridSwitcher.kt`, `compose/home/VelunaraHomeScreen.kt` | 1dp border (`outline` or `outlineVariant.copy(alpha = 0.42f)`), 0dp elevation. | Some screens use 1dp borders, while others use 0dp borders with pure tonal separation. |

### 2.2 Corner Radii Scattering
The codebase has **15 different corner radii** defined across components:
```
 2.dp:   8 usages  (tight dividers, tiny badges)
 6.dp:  17 usages  (inner segmented joins in VelunaraGroup)
 8.dp:  23 usages  (legacy buttons, small chips)
10.dp:  25 usages  (context menus, search suggestions)
12.dp: 145 usages  (standard cards, action items)
14.dp:  85 usages  (quick tools items, omnibox chips)
16.dp: 134 usages  (M3 cards, dialog internal cards)
18.dp:  25 usages  (specialty buttons)
20.dp:  83 usages  (prominent cards, dialog icon badges)
22.dp:  10 usages  (bottom bar elements)
24.dp:  38 usages  (VelunaraGroup outer caps)
26.dp:   7 usages  (legacy cards)
28.dp:  20 usages  (M3 Expressive dialogs, sheets)
32.dp:  22 usages  (hero cards, large floating menus)
50.dp:  24 usages  (full pill buttons, search bars, FABs)
```
- **Inconsistency**: There is no unified token scale (`Small = 12dp`, `Medium = 16dp`, `Large = 24dp`, `ExtraLarge = 32dp`, `Full = 50dp`). Instead, developers arbitrarily chose 10, 12, 14, 16, 18, 20, or 22dp.

### 2.3 Surface Elevation & Borders
- **Elevation**: Ranges arbitrarily from `0.dp`, `1.dp`, `2.dp`, `4.dp`, `6.dp`, `8.dp`, up to `12.dp`.
- **Borders**: Some cards feature `border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))`, some have `border = null`, and some use `Modifier.border(...)` directly.

---

## 3. Dialogs, Sheets & Popups

### 3.1 Dialog & Sheet Implementations

```
┌────────────────────────────────────────────────────────────────────────┐
│ Dialog / Sheet Variant Breakdown                                      │
├───────────────────────────────────┬───────────────┬────────────────────┤
│ Variant Type                      │ Files Count   │ Total Call Sites   │
├───────────────────────────────────┼───────────────┼────────────────────┤
│ VelunaraSheet (Unified Sheet)        │ 50 files      │ 204 calls          │
│ ModalBottomSheet (Raw M3)         │ 31 files      │ 52 calls           │
│ AlertDialog (Android View/M3)     │ 49 files      │ 123 calls          │
│ VelunaraMaterialAlertDialog          │ 16 files      │ 41 calls           │
│ Dialog( (Ad-hoc Compose Dialog)   │ 78 files      │ 219 calls          │
│ VelunaraDialog (Unified Dialog)      │ 9 files       │ 10 calls           │
│ VelunaraExpressiveDialog / Alert     │ 8 files       │ 17 calls           │
│ BasicAlertDialog (M3 Basic)       │ 4 files       │ 4 calls            │
└───────────────────────────────────┴───────────────┴────────────────────┘
```

### 3.2 Key Inconsistencies Identified
1. **Raw `ModalBottomSheet` vs `VelunaraSheet`**:
   - `VelunaraSheet` handles `max = 640.dp`, wallpaper glass backdrops, user layout corner multipliers, drag settle springs, and system insets.
   - 31 files (e.g. `VelunaraImageViewerScreen.kt`, `VelunaraApkInstallSheet.kt`, `VelunaraAvatarCropSheet.kt`, `VelunaraQueueBottomSheet.kt`) still call raw `ModalBottomSheet` directly, bypassing glass backdrops and layout corner settings.
2. **Raw `AlertDialog` / `Dialog(` vs `VelunaraDialog`**:
   - 49 files call Android `AlertDialog` or M3 `AlertDialog` directly without safe insets, IME padding, or scrolling, risking clipping in landscape mode.
   - 78 files call raw `Dialog(properties = ...)` with custom inner boxes, creating inconsistent dim amounts (0.12f vs 0.35f vs 0.60f) and mismatched window backgrounds.
3. **Action Button Layout Inconsistencies**:
   - **Pattern A (Asymmetric Connected Pair)**: `topStart = 50.dp, bottomStart = 50.dp, topEnd = 6.dp, bottomEnd = 6.dp` (Cancel) + `topStart = 6.dp, bottomStart = 6.dp, topEnd = 50.dp, bottomEnd = 50.dp` (Confirm). Used in `VelunaraExpressivePopups.kt`, `VelunaraConfirmBottomSheet.kt`.
   - **Pattern B (Independent Rounded Buttons)**: Two separate buttons with `RoundedCornerShape(12.dp)` or `16.dp` and 8dp spacing. Used in `VelunaraDeleteScreen.kt`, `VelunaraCrashReportingDialog.kt`.
   - **Pattern C (Stacked Buttons)**: Full-width stacked buttons with 8dp vertical spacing. Used in `VelunaraLensBottomSheet.kt`.
   - **Pattern D (Text Buttons)**: Trailing flat text buttons (`TextButton`). Used in `VelunaraSettingsScreen.kt`.

---

## 4. Buttons and Controls

### 4.1 Buttons
- **`com.velunara.browser.ui.kit.Button` vs `androidx.compose.material3.Button`**:
  - The custom UI kit (`com.velunara.browser.ui.kit.*`) wraps Material 3 buttons with glass and haptic integration. However, roughly 50% of screens still import `androidx.compose.material3.Button` directly.
- **Button Shapes**:
  - Split between `ExpressiveButtonShape` (smooth squircle), `RoundedCornerShape(50.dp)` (full pill), `RoundedCornerShape(12.dp)` (squircle), and `RoundedCornerShape(16.dp)`.
- **Button Heights**:
  - Ranges from `36.dp` (compact chip buttons), `40.dp` (standard tool buttons), `48.dp` (recommended M3 minimum touch target), to `56.dp` (prominent actions).

### 4.2 Switches
- **Split Breakdown**:
  - `Switch` (M3 standard): 40 files (e.g., `TabsSettingsScreen.kt`, `DownloadSettingsScreen.kt`).
  - `IconSwitch` (Custom switch with internal checkmark/cross vector icons in the thumb): 39 files (e.g., `VelunaraSiteInfoBottomSheet.kt`, `AppearanceSettingsScreen.kt`).
- **Inconsistency**: Half the settings screens feature plain switches, while the other half feature expressive switches with check/close glyphs inside the thumb!

### 4.3 Sliders
- **Variant 1 (`VelunaraVariableSlider`)**: Used in `AppearanceSettingsScreen.kt`, `SettingsComponents.kt`. Encapsulated inside `VelunaraGroup` with title, real-time value label, min/max range, and glass surface.
- **Variant 2 (`VelunaraSlider`)**: Used in `VelunaraLayoutSettingsSection.kt`. Custom animated thumb slider with tick marks.
- **Variant 3 (Raw M3 `Slider`)**: Used in `VelunaraMediaSnifferSheet.kt` and `VelunaraDevNotesSheet.kt`. Plain uncontained slider without value readout container.

### 4.4 Chips
- `VelunaraFilterChip` / `VelunaraSuggestionChip` / `VelunaraAssistChip` / `VelunaraInputChip` (defined in `VelunaraContainment.kt`): Styled with 12–16dp corners, glass/tonal surface, and subtle border.
- M3 `FilterChip` / `AssistChip` (from `androidx.compose.material3.*`): Hardcoded in `VelunaraBookmarksScreen.kt` and `VelunaraHistoryScreen.kt` with default M3 8dp corners, creating a visual mismatch with the rest of the browser.

### 4.5 List & Settings Rows
The app has **4 distinct row implementations**:
1. `VelunaraSettingsToggleRow`: Title, subtitle, icon, and switch, automatically adjusting top/bottom corners based on `VelunaraGroupPosition`.
2. `VelunaraGroupRow`: Generic row with leading icon badge, title, subtitle, and trailing custom composable.
3. `VelunaraGroupListRow`: Navigation row with chevron arrow, leading badge, and title/subtitle.
4. Ad-hoc `Row` + `clickable`: Raw Compose row with manual padding and ripple, ignoring `VelunaraGroupPosition`.

---

## 5. Shapes & Morphing

### 5.1 Expressive Shape System
- **`ExpressiveButtonShape`**: Custom shape definition used throughout `ui/theme/` and `ui/components/`.
- **`SmoothRoundedShape`**: Continuous curvature squircle implementation (`ui/theme/SmoothRoundedCornerShape.kt`).
- **`VelunaraContainmentShapes`**:
  - `Hero`: `RoundedCornerShape(28.dp)`
  - `Standard`: `RoundedCornerShape(20.dp)`
  - `Compact`: `RoundedCornerShape(14.dp)`
  - `Pill`: `RoundedCornerShape(50.dp)`
  - `Segmented`: `RoundedCornerShape(6.dp)`

### 5.2 Leftover Rigid Geometry
- 23 files still use rigid `RoundedCornerShape(8.dp)` from Material 2 era.
- 54 files use `CircleShape` for items that are squircles everywhere else (e.g., icon badges, avatar crops, action buttons).
- Missing morphing transitions: While `VelunaraSpring.containerMorph` is defined, several bottom sheets and dialogs snap open without shape morphing.

---

## 6. Typography & Colors

### 6.1 Typography Hierarchy
- **Font Families in `AppFont`**:
  - `GS_FLEX` (Google Sans Flex)
  - `VELUNARA` (Velunara Expressive Variable Font)
  - `SYSTEM` (Android System Roboto / OEM font)
  - `ROBOTO` / `INTER`
- **Text Styles**:
  - Standard M3 typography (`headlineSmall`, `titleLarge`, `titleMedium`, `bodyMedium`, `bodySmall`, `labelMedium`, `labelSmall`) is used in ~70% of Compose code.
  - **Inconsistency**: Over 180 call sites use inline hardcoded font sizes:
    - `fontSize = 11.sp`, `12.sp`, `13.sp`, `14.sp`, `15.sp`, `fontWeight = FontWeight(750)`.
    - This bypasses Android system font scaling and creates uneven text density.

### 6.2 Colors & Themes
- **M3 Semantic Tokens**: `primary`, `onPrimary`, `primaryContainer`, `surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`, `outlineVariant`.
- **Hardcoded Color Pollution**:
  - **379 hardcoded color declarations** found across 94 files!
  - `Color.White` (x166) and `Color.Black` (x105) are used directly for text and backgrounds, leading to contrast failures and the black-pill bug on dark themes.
  - `Color(0xE61A1C1E)` and `Color(0xE6F2F4F7)` are manually repeated in 8 different files as glass fallback tints instead of referencing a shared theme token.
- **Theme Modes Supported**:
  - Light
  - Dark
  - AMOLED (Pure `#000000` pitch black background)
  - Dynamic Color (Material You monet palette)
  - Expressive Color Palettes (`ColorStyles.kt`: 12 custom curated palettes)

---

## 7. Motion & Animation

### 7.1 Motion Specs in Use
- **`VelunaraSpring` Specs (`VelunaraSpring.kt`)**:
  - `spatial`: `stiffness = 380f, dampingRatio = 0.78f` (UI transitions, expansions)
  - `press`: `stiffness = 500f, dampingRatio = 0.75f` (Touch down/up scale)
  - `sheetDragSettle`: Spring settle for sheet dismissal
  - `containerMorph`: Shape expansion animations
  - `enter` / `exit`: Modal scale & fade transitions
- **Ad-Hoc Motion Declarations**:
  - 92 instances of inline `spring()` or `tween()` without referencing `VelunaraSpring`:
    - `spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)`
    - `spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium)`
    - `tween(300, easing = FastOutSlowInEasing)`
    - `tween(200)`
- **Inconsistency**: Different parts of the app feel bouncy, stiff, or linear depending on who authored the screen.

---

## 8. Pages & Key Screens Inventory

| Page / Screen | File Path | Containment Style | Header Style | Inconsistencies & Issues |
| :--- | :--- | :--- | :--- | :--- |
| **Settings Hub** | `compose/settings/screens/SettingsHubScreen.kt` | `VelunaraGroup` + `liquidGlassChrome` | `ExpressiveHeader` with search box | High visual quality; serves as a strong candidate for settings gold standard. |
| **Appearance Settings** | `compose/settings/screens/AppearanceSettingsScreen.kt` | `VelunaraSettingsSection` + `VelunaraVariableSlider` | `ExpressiveHeader` | Mixes `ImageToolboxIcons` with `Icons.Rounded`; uses specialty layout pickers. |
| **Tabs Settings** | `compose/settings/screens/TabsSettingsScreen.kt` | `VelunaraSettingsSection` + `VelunaraGroup` | `ExpressiveHeader` | Uses standard `Switch` instead of `IconSwitch`. Clean segmented groups. |
| **Downloads Manager** | `compose/downloads/VelunaraDownloadManagerScreen.kt` | Custom date-grouped cards + `Surface` | Custom top bar with search & actions | Uses ad-hoc cards and raw `ModalBottomSheet` for file details instead of `VelunaraSheet`. |
| **Bookmarks Page** | `compose/bookmarks/VelunaraBookmarksScreen.kt` | `VelunaraGroupListRow` + raw `Card` | `ExpressiveHeader` | Mixes M3 `FilterChip` (8dp) with Velunara squircles; uses `CircleShape` for favicons. |
| **History Page** | `compose/history/VelunaraHistoryScreen.kt` | Date-grouped `VelunaraGroupListRow` | `ExpressiveHeader` | Mixes M3 `FilterChip` with Velunara containment; inline date labels. |
| **Tab Grid Switcher** | `compose/tabs/VelunaraTabGridSwitcher.kt` | Custom grid cards with elevation & border | Bottom floating action pill | **Imports `Icons.Filled.Tab`**; uses custom long-press gesture cards. |
| **Omnibox Page** | `ui/components/VelunaraOmniboxPage.kt` | Full-screen predictive-back sheet | Top search box pill + suggestions | Polished Chrome-style layout; uses `ExpressiveButtonShape` and query chips. |
| **Welcome Screen** | `ui/components/VelunaraWelcomeScreen.kt` | Full-screen Pager with cards | Step indicator dots + bottom pill | Uses `CircleShape` extensively and raw `AlertDialog` for legacy fallback. |
| **Site Info Sheet** | `ui/components/VelunaraSiteInfoBottomSheet.kt` | `VelunaraSheet` + `VelunaraSheetCard` | `VelunaraSheetHeader` (80dp hero badge) | High-quality live-glass sheet; uses `IconSwitch` and `VelunaraSheetPill`. |
| **Extensions Screen** | `compose/extensions/VelunaraExtensionsScreen.kt` | `VelunaraGroup` + custom extension cards | `ExpressiveHeader` | Uses raw `ModalBottomSheet` for extension options in 2 places. |
| **Extensions Menu Sheet** | `compose/extensions/VelunaraExtensionsMenuSheet.kt` | `VelunaraHeroCard` inside bottom dialog | Custom header badge | Clean bottom sheet HUD; uses `VelunaraGroupIconBadge`. |
| **Quick Tools Sheet** | `ui/components/VelunaraQuickToolsSheet.kt` | `VelunaraSheetGlassBackdrop` + 4-column grid | Top drag handle + title | Recently redesigned: 2-line wrapped labels, live glass, safe insets. |
| **Overflow Menu Sheet** | `ui/components/VelunaraOverflowMenuSheet.kt` | `Surface` with `liquidGlassChrome` | Quick action top row (Back, Forward, Reload, Star) | **Imports 5 `Icons.Filled.*` icons**; mixes filled and rounded glyphs. |

---

## 9. Comprehensive Inconsistency Summary Matrix

| Category | Primary Established Pattern | Stray / Inconsistent Variants Found | Impact / Severity |
| :--- | :--- | :--- | :--- |
| **1. Icons** | `Icons.Rounded.*` (177 files) | `Icons.Filled.*` (6 call sites), `ImageToolboxIcons` (42 imports), raw emojis | High visual friction; filled icons look harsh next to rounded ones. |
| **2. Icon Badges** | `VelunaraGroupIconBadge` (12–16dp squircle, 44–48dp) | `CircleShape`, uncontained bare icons, `ExpressiveButtonShape` | Icon anchors have completely different visual weights across screens. |
| **3. Corner Radii** | 12dp / 16dp / 24dp / 28dp | 15 distinct radii from 2dp to 50dp (including 6, 8, 10, 14, 18, 20, 22, 26dp) | Lack of unified token hierarchy; arbitrary rounding throughout. |
| **4. Containment** | `VelunaraGroup` (Segmented connected rows) | Generic `Card`, raw `Surface`, plain `Box` with background | Broken vertical rhythm; disjointed list row presentations. |
| **5. Dialogs** | `VelunaraDialog` / `VelunaraMaterialAlertDialog` | Raw `AlertDialog` (49 files), `Dialog(` (78 files), `BasicAlertDialog` (4 files) | Inconsistent window dimming, clipping on landscape, missing safe insets. |
| **6. Sheets** | `VelunaraSheet` (Unified glass/tonal sheet) | Raw `ModalBottomSheet` (31 files) | Raw sheets lack glass backdrops, drag-settle springs, and max-width caps. |
| **7. Switches** | `IconSwitch` (check/cross icons in thumb) | Standard `Switch` (plain thumb) | 50/50 split across settings screens; jarring functional difference. |
| **8. Button Bars** | Connected asymmetric pair (50dp/6dp & 6dp/50dp) | Dual 12dp buttons, stacked vertical buttons, flat text buttons | Action confirmations look completely different between dialogs. |
| **9. Colors** | M3 Semantic tokens (`primary`, `surfaceContainer*`) | 379 hardcoded color calls (`Color.White`, `Color.Black`, hex codes) | Causes dark-theme bugs (black/white clashing pills) and broken AMOLED mode. |
| **10. Motion** | `VelunaraSpring` (`spatial`, `enter`, `press`) | 92 ad-hoc `spring(...)` / `tween(...)` inline declarations | Inconsistent physics: some screens bounce excessively while others are stiff. |

---
*UI Inventory complete. Proceeding to Checkpoint (Step 2).*

## Integración 1.0.4 del sistema de diseño

| Área | Estado | Evidencia |
| --- | --- | --- |
| Paletas y tokens | Integrada y verificada por compilación | Cinco paletas compiladas. Generación reproducible y contraste de los pares del ZIP comprobados. |
| Iconos y fondos | Integrada y verificada en la APK | Recursos de cinco fondos estáticos y variantes adaptativas Android 13 inspeccionados con AAPT2. |
| Ajustes y menú | Parcialmente verificada | Ajustes y menú de la versión anterior abiertos en el teléfono para localizar etiquetas. Los nuevos recursos EN/ES están en la APK. |
| Permisos y diálogos | Pendiente de prueba física | Botones de permisos bajo la descripción con mínimo de 48 dp. Acciones de diálogo con salto de línea. Previews disponibles. |
| Pestañas, biblioteca, IA, errores y gestos | Parcial | Tema compartido aplicado. Validación visual y de navegación por cada pantalla pendiente. |
| Fondos animados nuevos | Pendiente | El ZIP aporta cinco PNG estáticos. |
| GitHub Release | Pendiente | No hay remoto oficial comprobado ni credenciales disponibles para publicar. |

- `:app:assembleDebug` completado. APK ARM64 con ID `com.velunara.browser`, versión 1.0.4 y código 5. Firma v2 verificada y certificado idéntico al de la APK 1.0.3 local.
- SHA-256 ARM64 `2fd63b934b0d89bda6408c55a072a033ef7d79da5421fce3b19d43164666c538`.
- Comprobaciones de tokens, contraste, reglas de diseño y desbordamiento aprobadas. El chequeo de lecturas de preferencias en Compose sigue señalando usos del proyecto.
- JVM ejecutó 506 pruebas con 42 fallos. La prueba actualizada de subtítulos de Ajustes pasó. Los fallos incluyen cobertura de traducciones, pruebas que dependen del entorno Android y aserciones de navegación, IA y descargas.
- APK y suma accesibles desde Descargas/Buddy. Se verificaron los recursos empaquetados. La actualización instalada y la matriz física de pantallas quedan pendientes.
- Android Lint ejecutado tras resolver sus dependencias. El resultado registra 312 errores, 2819 advertencias y 26 sugerencias. El primer error es `MissingPermission` en la publicación de notificaciones web (`PetalWebNotificationDelegate.kt:193`). El informe completo está en `app/build/reports/lint-results-debug.html`.

## Reparaciones 1.0.5

La compilación de depuración pasó. La validación JVM registró 30 fallos de 506 pruebas frente a los 42 anteriores. Pasaron las pruebas del límite de velocidad de descargas y las pruebas de visión con el contexto Android simulado correctamente. Quedan pruebas JVM que necesitan componentes de Android, traducciones incompletas y aserciones de comportamiento por investigar.

Android Lint registró 21 errores frente a los 312 anteriores. Quedan siete avisos tratados como error por restricciones de hilo, nueve por API restringida, cuatro por tintes en vistas de autollenado y uno por la regla de visibilidad de paquetes aplicada a la directiva de exclusión del manifiesto. El informe local de Lint contiene las ubicaciones exactas.
