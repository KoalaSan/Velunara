package com.velunara.browser.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.velunara.browser.ui.theme.layout.VelunaraCornerShape
import com.velunara.browser.ui.theme.layout.VelunaraShapeType
import com.velunara.browser.ui.theme.layout.cornerShape
import com.velunara.browser.ui.theme.layout.pillShape

/**
 * VelunaraShapes
 * Authoritative Single Source of Truth for all Design System Shapes and Surfaces
 * in Velunara Browser. Unifies Material 3 Expressive shapes, squircle continuous-curvature
 * surfaces, dynamic corner models (Cut, Scoop, Notch, Squircle), and button presets.
 */
object VelunaraShapes {

    // Continuous Curvature ("Squircle") Surfaces
    val Card: Shape get() = VelunaraSmoothShapes.Card
    val CardHero: Shape get() = VelunaraSmoothShapes.CardHero
    val CardPressed: Shape get() = VelunaraSmoothShapes.CardPressed
    val Sheet: Shape get() = VelunaraSmoothShapes.Sheet
    val Dialog: Shape get() = VelunaraSmoothShapes.Dialog
    val Action: Shape get() = VelunaraSmoothShapes.Action
    val ActionCompact: Shape get() = VelunaraSmoothShapes.ActionCompact
    val OmniboxField: Shape get() = VelunaraSmoothShapes.OmniboxField
    val TabItem: Shape get() = VelunaraSmoothShapes.TabItem
    val Snackbar: Shape get() = VelunaraSmoothShapes.Snackbar
    val MenuSurface: Shape get() = VelunaraSmoothShapes.MenuSurface
    val QuickActions: Shape get() = VelunaraSmoothShapes.QuickActions

    // Standard Geometric Primitives
    val Pill: CornerBasedShape = RoundedCornerShape(50)
    val Circle: CornerBasedShape = RoundedCornerShape(50)
    val RoundedSmall: CornerBasedShape = RoundedCornerShape(12.dp)
    val RoundedMedium: CornerBasedShape = RoundedCornerShape(20.dp)
    val RoundedLarge: CornerBasedShape = RoundedCornerShape(28.dp)
    val RoundedExtraLarge: CornerBasedShape = RoundedCornerShape(36.dp)

    // Material 3 Expressive 35 Shapes Catalog
    val M3 get() = VelunaraMaterialShapes
    val allM3Shapes get() = VelunaraMaterialShapes.allShapes

    // Dynamic Dynamic Corner Factory
    fun dynamic(
        type: VelunaraShapeType = VelunaraShapeType.SMOOTH,
        radius: Dp = 20.dp,
        multiplier: Float = 1f
    ): CornerBasedShape = type.cornerShape(radius, multiplier = multiplier)

    fun dynamicPill(type: VelunaraShapeType = VelunaraShapeType.SMOOTH): CornerBasedShape =
        type.pillShape()

    // Squircle Helper
    fun squircle(radius: Dp): Shape = SmoothRoundedShape(radius)
    fun squircle(
        topStart: Dp = 0.dp,
        topEnd: Dp = 0.dp,
        bottomEnd: Dp = 0.dp,
        bottomStart: Dp = 0.dp
    ): Shape = SmoothRoundedShape(topStart, topEnd, bottomEnd, bottomStart)
}

// CompositionLocal for active VelunaraShapes.
val LocalVelunaraShapes = staticCompositionLocalOf { VelunaraShapes }
