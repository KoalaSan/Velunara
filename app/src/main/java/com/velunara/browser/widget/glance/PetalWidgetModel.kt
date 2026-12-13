package com.velunara.browser.widget.glance

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color as AndroidColor
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.MaterialShapes
import androidx.graphics.shapes.RoundedPolygon
import com.velunara.browser.R
import com.velunara.browser.widget.VelunaraSearchWidgetProvider

/**
 * The three Velunara home-screen widgets. Each one keeps its own saved customization (see [VelunaraWidgetConfigStore]),
 * the same way the reference app keeps one saved design per widget design.
 */
enum class VelunaraWidgetKind(
    val key: String,
    @StringRes val nameRes: Int,
    // How many action buttons the bar can hold.
    val barSlots: Int,
    // How many shortcut tiles the widget shows when it is tall enough (0 = no tiles).
    val tileSlots: Int
) {
    VELUNARA1("velunara1", R.string.widget_search_velunara1_name, barSlots = 3, tileSlots = 4),
    VELUNARA2("velunara2", R.string.widget_search_velunara2_name, barSlots = 3, tileSlots = 0),
    VELUNARA3("velunara3", R.string.widget_search_velunara3_name, barSlots = 2, tileSlots = 0);

    // The widget's receiver, for pinning it from the settings screen.
    val receiverClass: Class<*>
        get() = when (this) {
            VELUNARA1 -> VelunaraSearchVelunara1WidgetReceiver::class.java
            VELUNARA2 -> VelunaraSearchVelunara2WidgetReceiver::class.java
            VELUNARA3 -> VelunaraSearchVelunara3WidgetReceiver::class.java
        }

    companion object {
        fun fromKey(key: String?): VelunaraWidgetKind = entries.firstOrNull { it.key == key } ?: VELUNARA1
    }
}

// Everything a widget button or tile can do. [NONE] leaves the slot empty.
enum class VelunaraWidgetAction(
    val id: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val intentAction: String?
) {
    SEARCH("search", R.string.ui_search, R.drawable.widget_ic_search, VelunaraSearchWidgetProvider.ACTION_OPEN_SEARCH),
    AI("ai", R.string.ui_velunara_ai_search, R.drawable.widget_ic_auto_awesome, VelunaraSearchWidgetProvider.ACTION_OPEN_AI_SEARCH),
    VOICE("voice", R.string.ui_voice_search_2, R.drawable.widget_ic_mic, VelunaraSearchWidgetProvider.ACTION_OPEN_VOICE),
    LENS("lens", R.string.ui_visual_camera_scanner, R.drawable.widget_ic_lens_camera, VelunaraSearchWidgetProvider.ACTION_OPEN_LENS),
    NEW_TAB("new_tab", R.string.ui_new_tab, R.drawable.widget_ic_tab_plus, VelunaraSearchWidgetProvider.ACTION_OPEN_NEW_TAB),
    BOOKMARKS("bookmarks", R.string.ui_bookmarks, R.drawable.widget_ic_bookmark, VelunaraSearchWidgetProvider.ACTION_OPEN_BOOKMARKS),
    DOWNLOADS("downloads", R.string.ui_downloads, R.drawable.ic_download, VelunaraSearchWidgetProvider.ACTION_OPEN_DOWNLOADS),
    INCOGNITO("incognito", R.string.ui_private, R.drawable.widget_ic_incognito, VelunaraSearchWidgetProvider.ACTION_OPEN_INCOGNITO),
    NONE("none", R.string.pw_action_none, 0, null);

    val isEmpty: Boolean get() = this == NONE

    companion object {
        fun fromId(id: String?): VelunaraWidgetAction = entries.firstOrNull { it.id == id } ?: NONE

        // What the pickers offer for a slot (search is the bar itself, so it's not a slot action).
        val pickable: List<VelunaraWidgetAction> = listOf(AI, VOICE, LENS, NEW_TAB, BOOKMARKS, DOWNLOADS, INCOGNITO, NONE)
    }
}

/**
 * Material 3 Expressive shapes the widgets can use for the badge, the buttons and the tiles. The cookies come first
 * because they are the widgets' signature; the polygons are the real [MaterialShapes] ones.
 */
enum class VelunaraWidgetShape(val id: String, val label: String) {
    COOKIE_9("cookie9", "Cookie 9"),
    COOKIE_12("cookie12", "Cookie 12"),
    COOKIE_7("cookie7", "Cookie 7"),
    COOKIE_6("cookie6", "Cookie 6"),
    COOKIE_4("cookie4", "Cookie 4"),
    CLOVER_4("clover4", "Clover 4"),
    CLOVER_8("clover8", "Clover 8"),
    SOFT_BURST("soft_burst", "Soft burst"),
    SUNNY("sunny", "Sunny"),
    VERY_SUNNY("very_sunny", "Very sunny"),
    FLOWER("flower", "Flower"),
    PUFFY("puffy", "Puffy"),
    CIRCLE("circle", "Circle"),
    SQUARE("square", "Square");

    fun polygon(): RoundedPolygon = when (this) {
        COOKIE_9 -> MaterialShapes.Cookie9Sided
        COOKIE_12 -> MaterialShapes.Cookie12Sided
        COOKIE_7 -> MaterialShapes.Cookie7Sided
        COOKIE_6 -> MaterialShapes.Cookie6Sided
        COOKIE_4 -> MaterialShapes.Cookie4Sided
        CLOVER_4 -> MaterialShapes.Clover4Leaf
        CLOVER_8 -> MaterialShapes.Clover8Leaf
        SOFT_BURST -> MaterialShapes.SoftBurst
        SUNNY -> MaterialShapes.Sunny
        VERY_SUNNY -> MaterialShapes.VerySunny
        FLOWER -> MaterialShapes.Flower
        PUFFY -> MaterialShapes.Puffy
        CIRCLE -> MaterialShapes.Circle
        SQUARE -> MaterialShapes.Square
    }

    companion object {
        fun fromId(id: String?, default: VelunaraWidgetShape): VelunaraWidgetShape =
            entries.firstOrNull { it.id == id } ?: default
    }
}

enum class VelunaraColorMode { APP_THEME, CUSTOM }

// Corner radius steps for the bar, in dp; [RADIUS_FULL] is a fully round pill at any height.
const val VELUNARA_RADIUS_FULL = 100
val VELUNARA_RADIUS_STEPS: List<Int> = (0..40 step 4).toList() + VELUNARA_RADIUS_FULL
const val VELUNARA_MAX_OUTLINE = 4
const val VELUNARA_MAX_TRANSPARENCY = 60

/**
 * Everything the user customizes for one widget. Color ints use 0 for "follow the theme".
 * Hue is 0..360, saturation and brightness are 0..100, transparency is 0..[VELUNARA_MAX_TRANSPARENCY] (percent).
 */
data class VelunaraWidgetConfig(
    val kind: VelunaraWidgetKind,
    val colorMode: VelunaraColorMode = VelunaraColorMode.APP_THEME,
    val hue: Float = 335f,
    val saturation: Float = 70f,
    val brightness: Float = 85f,
    val transparency: Int = 0,
    val cornerRadius: Int = VELUNARA_RADIUS_FULL,
    val outline: Int = 0,
    val showBadge: Boolean = true,
    val badgeText: String = "P",
    val badgeShape: VelunaraWidgetShape = VelunaraWidgetShape.COOKIE_9,
    val buttonShape: VelunaraWidgetShape = VelunaraWidgetShape.COOKIE_12,
    val tileShape: VelunaraWidgetShape = VelunaraWidgetShape.COOKIE_9,
    // Empty means the widget's built-in hint.
    val hint: String = "",
    val barActions: List<VelunaraWidgetAction> = emptyList(),
    val tiles: List<VelunaraWidgetAction> = emptyList(),
    val syncColors: Boolean = false,
    val syncColor: Int = 0,
    val badgeColor: Int = 0,
    val barColors: List<Int> = List(4) { 0 },
    val tileColors: List<Int> = List(4) { 0 }
) {
    // The seed the Custom color mode feeds the Material color algorithm.
    val seedColor: Int
        get() = AndroidColor.HSVToColor(
            floatArrayOf(
                hue.coerceIn(0f, 360f),
                (saturation / 100f).coerceIn(0f, 1f),
                (brightness / 100f).coerceIn(0.25f, 1f)
            )
        )

    @StringRes
    fun hintRes(): Int = if (kind == VelunaraWidgetKind.VELUNARA3) R.string.ui_search_or_type_url_2 else R.string.ui_search

    // The action for bar slot [index], honouring the widget's slot count.
    fun barAction(index: Int): VelunaraWidgetAction = barActions.getOrNull(index) ?: VelunaraWidgetAction.NONE
    fun tile(index: Int): VelunaraWidgetAction = tiles.getOrNull(index) ?: VelunaraWidgetAction.NONE

    fun barColor(index: Int): Int = if (syncColors) syncColor else barColors.getOrElse(index) { 0 }
    fun tileColor(index: Int): Int = if (syncColors) syncColor else tileColors.getOrElse(index) { 0 }

    companion object {
        fun defaults(kind: VelunaraWidgetKind): VelunaraWidgetConfig = when (kind) {
            VelunaraWidgetKind.VELUNARA1 -> VelunaraWidgetConfig(
                kind = kind,
                badgeShape = VelunaraWidgetShape.COOKIE_9,
                buttonShape = VelunaraWidgetShape.COOKIE_12,
                tileShape = VelunaraWidgetShape.COOKIE_9,
                barActions = listOf(VelunaraWidgetAction.AI, VelunaraWidgetAction.VOICE, VelunaraWidgetAction.LENS),
                tiles = listOf(
                    VelunaraWidgetAction.NEW_TAB, VelunaraWidgetAction.BOOKMARKS,
                    VelunaraWidgetAction.DOWNLOADS, VelunaraWidgetAction.INCOGNITO
                )
            )
            VelunaraWidgetKind.VELUNARA2 -> VelunaraWidgetConfig(
                kind = kind,
                showBadge = false,
                buttonShape = VelunaraWidgetShape.COOKIE_9,
                barActions = listOf(VelunaraWidgetAction.AI, VelunaraWidgetAction.INCOGNITO, VelunaraWidgetAction.LENS)
            )
            VelunaraWidgetKind.VELUNARA3 -> VelunaraWidgetConfig(
                kind = kind,
                badgeShape = VelunaraWidgetShape.COOKIE_12,
                buttonShape = VelunaraWidgetShape.COOKIE_9,
                barActions = listOf(VelunaraWidgetAction.AI, VelunaraWidgetAction.NONE)
            )
        }
    }
}

// Reads and writes [VelunaraWidgetConfig]s. The only place that knows the key names.
object VelunaraWidgetConfigStore {
    private const val PREFS = "velunara_widget_config"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hasSaved(context: Context, kind: VelunaraWidgetKind): Boolean =
        prefs(context).getBoolean("${kind.key}_saved", false)

    fun load(context: Context, kind: VelunaraWidgetKind): VelunaraWidgetConfig {
        val d = VelunaraWidgetConfig.defaults(kind)
        val p = prefs(context)
        if (!p.getBoolean("${kind.key}_saved", false)) return d
        val k = kind.key

        fun actions(key: String, size: Int, fallback: List<VelunaraWidgetAction>): List<VelunaraWidgetAction> {
            val raw = p.getString("${k}_$key", null) ?: return fallback
            val parsed = raw.split(",").map { VelunaraWidgetAction.fromId(it.trim()) }
            return List(size) { parsed.getOrNull(it) ?: VelunaraWidgetAction.NONE }
        }
        fun colors(key: String): List<Int> {
            val raw = p.getString("${k}_$key", null) ?: return List(4) { 0 }
            val parsed = raw.split(",").map { it.trim().toIntOrNull() ?: 0 }
            return List(4) { parsed.getOrNull(it) ?: 0 }
        }

        return d.copy(
            colorMode = if (p.getString("${k}_color_mode", null) == "custom") VelunaraColorMode.CUSTOM else VelunaraColorMode.APP_THEME,
            hue = p.getFloat("${k}_hue", d.hue).coerceIn(0f, 360f),
            saturation = p.getFloat("${k}_saturation", d.saturation).coerceIn(0f, 100f),
            brightness = p.getFloat("${k}_brightness", d.brightness).coerceIn(0f, 100f),
            transparency = p.getInt("${k}_transparency", d.transparency).coerceIn(0, VELUNARA_MAX_TRANSPARENCY),
            cornerRadius = p.getInt("${k}_corner", d.cornerRadius).let { v ->
                VELUNARA_RADIUS_STEPS.minByOrNull { kotlin.math.abs(it - v) } ?: d.cornerRadius
            },
            outline = p.getInt("${k}_outline", d.outline).coerceIn(0, VELUNARA_MAX_OUTLINE),
            showBadge = p.getBoolean("${k}_show_badge", d.showBadge),
            badgeText = (p.getString("${k}_badge_text", d.badgeText) ?: d.badgeText).take(2),
            badgeShape = VelunaraWidgetShape.fromId(p.getString("${k}_badge_shape", null), d.badgeShape),
            buttonShape = VelunaraWidgetShape.fromId(p.getString("${k}_button_shape", null), d.buttonShape),
            tileShape = VelunaraWidgetShape.fromId(p.getString("${k}_tile_shape", null), d.tileShape),
            hint = p.getString("${k}_hint", d.hint) ?: d.hint,
            barActions = actions("bar_actions", kind.barSlots, d.barActions),
            tiles = actions("tiles", kind.tileSlots, d.tiles),
            syncColors = p.getBoolean("${k}_sync_colors", false),
            syncColor = p.getInt("${k}_sync_color", 0),
            badgeColor = p.getInt("${k}_badge_color", 0),
            barColors = colors("bar_colors"),
            tileColors = colors("tile_colors")
        )
    }

    fun save(context: Context, cfg: VelunaraWidgetConfig) {
        val k = cfg.kind.key
        prefs(context).edit()
            .putBoolean("${k}_saved", true)
            .putString("${k}_color_mode", if (cfg.colorMode == VelunaraColorMode.CUSTOM) "custom" else "app")
            .putFloat("${k}_hue", cfg.hue)
            .putFloat("${k}_saturation", cfg.saturation)
            .putFloat("${k}_brightness", cfg.brightness)
            .putInt("${k}_transparency", cfg.transparency)
            .putInt("${k}_corner", cfg.cornerRadius)
            .putInt("${k}_outline", cfg.outline)
            .putBoolean("${k}_show_badge", cfg.showBadge)
            .putString("${k}_badge_text", cfg.badgeText.take(2))
            .putString("${k}_badge_shape", cfg.badgeShape.id)
            .putString("${k}_button_shape", cfg.buttonShape.id)
            .putString("${k}_tile_shape", cfg.tileShape.id)
            .putString("${k}_hint", cfg.hint)
            .putString("${k}_bar_actions", cfg.barActions.joinToString(",") { it.id })
            .putString("${k}_tiles", cfg.tiles.joinToString(",") { it.id })
            .putBoolean("${k}_sync_colors", cfg.syncColors)
            .putInt("${k}_sync_color", cfg.syncColor)
            .putInt("${k}_badge_color", cfg.badgeColor)
            .putString("${k}_bar_colors", cfg.barColors.joinToString(","))
            .putString("${k}_tile_colors", cfg.tileColors.joinToString(","))
            .apply()
        VelunaraWidgetShapes.clear()
        VelunaraSearchGlanceWidgetUpdater.refresh(context)
    }

    fun reset(context: Context, kind: VelunaraWidgetKind) {
        val k = kind.key
        val p = prefs(context)
        val editor = p.edit()
        p.all.keys.filter { it.startsWith("${k}_") }.forEach { editor.remove(it) }
        editor.apply()
        VelunaraWidgetShapes.clear()
        VelunaraSearchGlanceWidgetUpdater.refresh(context)
    }
}
