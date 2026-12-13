package com.velunara.browser.extensions

import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import com.velunara.browser.ui.containment.liquidGlassChrome
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.velunara.browser.engine.gecko.VelunaraEngineStore
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme
import mozilla.components.concept.engine.EngineSession
import androidx.compose.material3.ModalBottomSheet

/**
 * VelunaraExtensionPopupSheet
 * Pure Compose ModalBottomSheet hosting an [EngineView] to display interactive WebExtension
 * popups (e.g., uBlock Origin dashboard, Bitwarden unlock & vault, Dark Reader toggles).
 */
object VelunaraExtensionPopupSheet {

    @OptIn(ExperimentalMaterial3Api::class)
    @JvmStatic
    fun show(
        activity: ComponentActivity,
        popupSession: EngineSession,
        onDismiss: () -> Unit = {}
    ) {
        val decorView = activity.window?.decorView as? ViewGroup ?: return
        lateinit var composeView: ComposeView

        val dismissAction: () -> Unit = {
            if (composeView.parent != null) {
                decorView.removeView(composeView)
            }
            onDismiss()
        }

        composeView = ComposeView(activity).apply {
            setViewTreeLifecycleOwner(activity)
            setViewTreeViewModelStoreOwner(activity)
            setViewTreeSavedStateRegistryOwner(activity)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
            setContent {
                val isGlass = com.velunara.browser.ui.containment.isLiquidGlassEnabled("sp_liquid_glass_containments")
                val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)
                val sheetShape = BottomSheetDefaults.ExpandedShape
                val hostSource = activity.findViewById<android.view.View>(com.velunara.browser.R.id.main)
                    ?: activity.findViewById(android.R.id.content)

                androidx.compose.runtime.CompositionLocalProvider(
                    com.velunara.browser.ui.glass.LocalVelunaraGlassSource provides hostSource
                ) {
                    VelunaraExpressiveTheme {
                        com.velunara.browser.ui.containment.VelunaraSheet(
        onDismissRequest = dismissAction,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (isGlass) null else MaterialTheme.colorScheme.surfaceContainerHigh,
        blurSurface = com.velunara.browser.ui.blur.VelunaraBlurSurface.SHEETS,
    ) {

                                    AndroidView(
                                        factory = { ctx ->
                                            val engineView = VelunaraEngineStore.createEngineView(ctx)
                                            engineView.render(popupSession)
                                            engineView.asView()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 200.dp, max = 500.dp)
                                    )
                                
    }
                    }
                }
            }
        }

        decorView.addView(
            composeView,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }
}
