package com.velunara.browser.ui.theme.layout

import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.velunara.browser.ui.theme.ExpressiveShapeHolder
import com.velunara.browser.ui.theme.VelunaraMaterialShapes

/**
 * Containment's own shape style. [FOLLOW_APP] keeps containment in sync with the app-wide
 * "Shapes Type"; every other entry overrides it for containment only (rows, cards, chips, hero surfaces).
 */
enum class VelunaraContainmentShapeChoice(val key: String, val title: String, val subtitle: String, val type: VelunaraShapeType?) {
    FOLLOW_APP("FOLLOW", "Follow Shapes Type", "Containment uses the app-wide shape style", null),
    ROUNDED("ROUNDED", VelunaraShapeType.ROUNDED.title, VelunaraShapeType.ROUNDED.subtitle, VelunaraShapeType.ROUNDED),
    CUT("CUT", VelunaraShapeType.CUT.title, VelunaraShapeType.CUT.subtitle, VelunaraShapeType.CUT),
    SQUIRCLE("SQUIRCLE", VelunaraShapeType.SQUIRCLE.title, VelunaraShapeType.SQUIRCLE.subtitle, VelunaraShapeType.SQUIRCLE),
    SMOOTH("SMOOTH", VelunaraShapeType.SMOOTH.title, VelunaraShapeType.SMOOTH.subtitle, VelunaraShapeType.SMOOTH),
    WAVY("WAVY", VelunaraShapeType.WAVY.title, VelunaraShapeType.WAVY.subtitle, VelunaraShapeType.WAVY),
    SCOOP("SCOOP", VelunaraShapeType.SCOOP.title, VelunaraShapeType.SCOOP.subtitle, VelunaraShapeType.SCOOP),
    NOTCH("NOTCH", VelunaraShapeType.NOTCH.title, VelunaraShapeType.NOTCH.subtitle, VelunaraShapeType.NOTCH);

    companion object {
        fun fromKey(key: String?): VelunaraContainmentShapeChoice =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FOLLOW_APP
    }
}

/**
 * Shape of the icon container ("badge") behind every containment icon. The Material 3 Expressive
 * polygons (cookie, sunny, flower, clover...) are the same family the Expressive Keyboard uses for its
 * icon tiles. [FOLLOW] draws the classic 14dp tile in the containment shape style, so existing screens
 * look exactly as before until the user picks something else.
 */
enum class VelunaraBadgeShape(
    val key: String,
    val title: String,
    val subtitle: String,
    private val holder: (() -> ExpressiveShapeHolder)?,
) {
    MIXED("MIXED", "Mixed (random)", "A different Expressive shape for each icon, stable across launches", null),
    FOLLOW("FOLLOW", "Follow containment", "Rounded tile in the containment shape style", null),
    CIRCLE("CIRCLE", "Circle", "Classic round icon container", { VelunaraMaterialShapes.Circle }),
    ROUNDED_SQUARE("ROUNDED_SQUARE", "Soft square", "Expressive rounded square", { VelunaraMaterialShapes.RoundedSquare }),
    COOKIE_12("COOKIE_12", "Cookie", "Twelve gentle waves", { VelunaraMaterialShapes.Cookie12Sided }),
    COOKIE_9("COOKIE_9", "Cookie 9", "Nine rounded waves", { VelunaraMaterialShapes.Cookie9Sided }),
    SUNNY("SUNNY", "Sunny", "Eight-point sunburst", { VelunaraMaterialShapes.Sunny }),
    FLOWER("FLOWER", "Flower", "Six soft velunaras", { VelunaraMaterialShapes.Flower }),
    CLOVER_4("CLOVER_4", "Clover", "Four-leaf clover", { VelunaraMaterialShapes.Clover4Leaf }),
    SOFT_BURST("SOFT_BURST", "Soft burst", "Rounded starburst", { VelunaraMaterialShapes.SoftBurst }),
    PUFFY("PUFFY", "Puffy", "Pillowy blob", { VelunaraMaterialShapes.Puffy }),
    SCALLOP("SCALLOP", "Scallop", "Scalloped edge", { VelunaraMaterialShapes.Scallop });

    // True when this badge is a Material 3 Expressive polygon rather than a corner-based tile.
    val isPolygon: Boolean get() = holder != null

    /**
     * [seed] only matters for [MIXED]: the same seed always yields the same shape, so an icon keeps its
     * shape across recompositions and launches while neighbouring icons differ.
     */
    fun shape(type: VelunaraShapeType, cornerMultiplier: Float, seed: Int = 0): Shape = when {
        this == MIXED -> mixedPool[Math.floorMod(seed, mixedPool.size)].invoke().toShape()
        holder != null -> holder.invoke().toShape()
        else -> type.cornerShape(14.dp, multiplier = cornerMultiplier)
    }

    companion object {
        // Expressive shapes only (no plain circle or square), as in the Expressive Keyboard.
        private val mixedPool: List<() -> ExpressiveShapeHolder> = listOf(
            { VelunaraMaterialShapes.Cookie12Sided },
            { VelunaraMaterialShapes.Sunny },
            { VelunaraMaterialShapes.Flower },
            { VelunaraMaterialShapes.Clover4Leaf },
            { VelunaraMaterialShapes.Cookie9Sided },
            { VelunaraMaterialShapes.SoftBurst },
            { VelunaraMaterialShapes.Puffy },
            { VelunaraMaterialShapes.Scallop },
        )

        fun fromKey(key: String?): VelunaraBadgeShape =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MIXED
    }
}
