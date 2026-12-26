package com.velunara.browser.passwords

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import com.velunara.browser.ui.theme.VelunaraText
import android.app.Dialog
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import com.velunara.browser.ui.components.VelunaraSpring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.IconButton
import com.velunara.browser.ui.kit.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.velunara.browser.R
import com.velunara.browser.haptics.VelunaraHapticEngine
import com.velunara.browser.live.VelunaraLiveActionBus
import com.velunara.browser.ui.components.rememberReduceMotion
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.glass.*
import kotlinx.coroutines.delay

/**
 * VelunaraSavePasswordSheet
 *
 * Material 3 Expressive interactive bottom sheet for in-browser password saving,
 * featuring smooth morphing transitions directly into Velunara NowBar with spring physics.
 */
object VelunaraSavePasswordSheet {

    fun show(
        activity: ComponentActivity,
        domain: String,
        initialUsername: String,
        initialPassword: String,
        onSave: (username: String, password: String) -> Unit,
        onNeverSave: () -> Unit = {},
        onDismiss: () -> Unit = {}
    ) {
        val resolved = java.util.concurrent.atomic.AtomicBoolean(false)
        fun completeOnce(block: () -> Unit) {
            if (resolved.compareAndSet(false, true)) {
                block()
            }
        }
        activity.runOnUiThread {
            if (activity.isFinishing || activity.isDestroyed) {
                completeOnce(onDismiss)
                return@runOnUiThread
            }
            try {
                val dialog = Dialog(activity, R.style.VelunaraContextMenuDialogTheme)
                val composeView = ComposeView(activity).apply {
                    setViewTreeLifecycleOwner(activity)
                    setViewTreeViewModelStoreOwner(activity)
                    setViewTreeSavedStateRegistryOwner(activity)
                    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                    setContent {
                        val hostSource = activity.findViewById<android.view.View>(com.velunara.browser.R.id.main)
                            ?: activity.findViewById(android.R.id.content)
                        CompositionLocalProvider(LocalVelunaraGlassSource provides hostSource) {
                            com.velunara.browser.ui.theme.VelunaraExpressiveTheme {
                                SavePasswordSheetContent(
                                    domain = domain,
                                    initialUsername = initialUsername,
                                    initialPassword = initialPassword,
                                    onSave = { u, p -> completeOnce { onSave(u, p) } },
                                    onNever = {
                                        completeOnce(onNeverSave)
                                        dialog.dismiss()
                                    },
                                    onDismiss = {
                                        completeOnce(onDismiss)
                                    },
                                    onExitAnimationFinished = {
                                        dialog.dismiss()
                                    }
                                )
                            }
                        }
                    }
                }
                dialog.setContentView(composeView)
                dialog.window?.let { win ->
                    win.setLayout(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    win.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                    win.setWindowAnimations(0)
                }
                dialog.setOnCancelListener { completeOnce(onDismiss) }
                dialog.setOnDismissListener { completeOnce(onDismiss) }
                dialog.show()
            } catch (t: Throwable) {
                android.util.Log.w("VelunaraSavePasswordSheet", "Failed to show save password sheet", t)
                completeOnce(onDismiss)
            }
        }
    }
}

@Composable
private fun SavePasswordSheetContent(
    domain: String,
    initialUsername: String,
    initialPassword: String,
    onSave: (String, String) -> Unit,
    onNever: () -> Unit,
    onDismiss: () -> Unit,
    onExitAnimationFinished: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptic = remember { VelunaraHapticEngine.getInstance(context) }
    var username by remember { mutableStateOf(initialUsername) }
    var password by remember { mutableStateOf(initialPassword) }
    var passwordVisible by remember { mutableStateOf(false) }

    val cleanDomain = remember(domain) {
        domain.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .substringBefore('/')
            .substringBefore(':')
    }

    var isClosing by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val reduceMotion = rememberReduceMotion()

    // Scrim fade animation
    val scrimAlpha by animateFloatAsState(
        targetValue = if (isClosing) 0f else 0.52f,
        animationSpec = VelunaraSpring.calm(),
        label = "scrimAlpha"
    )

    val scale by animateFloatAsState(
        targetValue = if (isClosing && !reduceMotion) 0.92f else 1f,
        animationSpec = VelunaraSpring.calm(),
        label = "scale"
    )

    val translationY by animateFloatAsState(
        targetValue = if (isClosing && !reduceMotion) with(density) { 320.dp.toPx() } else 0f,
        animationSpec = VelunaraSpring.calm(),
        label = "transY"
    )

    val alpha by animateFloatAsState(
        targetValue = if (isClosing) 0f else 1f,
        animationSpec = VelunaraSpring.calm(),
        label = "alpha"
    )

    LaunchedEffect(isClosing) {
        if (isClosing) {
            delay(280L)
            onExitAnimationFinished()
        }
    }

    val isGlass = com.velunara.browser.ui.containment.isLiquidGlassEnabled("sp_liquid_glass_containments")
    val sheen = rememberGlassSheen(isGlass)
    val sheetShape = RoundedCornerShape(
        topStart = 32.dp,
        topEnd = 32.dp,
        bottomStart = 0.dp,
        bottomEnd = 0.dp
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Scrim backdrop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (!isClosing) {
                        isClosing = true
                        onDismiss()
                    }
                }
        )

        // Sheet Container
        VelunaraGlassContainer(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    this.scaleX = scale
                    this.scaleY = scale
                    this.translationY = translationY
                    this.alpha = alpha
                },
            enabled = isGlass,
            live = true
        ) {
            Surface(
                shape = sheetShape,
                color = if (isGlass) com.velunara.browser.ui.containment.velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = if (isGlass) 0.dp else 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .liquidGlassChrome(shape = sheetShape, enabled = isGlass, sheenIntensity = sheen)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Drag Handle
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 4.dp)
                            .clip(ExpressiveButtonShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Header with expressive key icon badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Save password?",
                                style = VelunaraText.sheetTitle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = cleanDomain,
                                style = VelunaraText.pageSubtitle,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = {
                                if (!isClosing) {
                                    isClosing = true
                                    onDismiss()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Editable Fields Container (PixelMusic / M3 Containment)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Username field
                            com.velunara.browser.ui.kit.TextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text("Username or Email") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = com.velunara.browser.ui.containment.velunaraFilledTextFieldColors()
                            )

                            // Password field
                            com.velunara.browser.ui.kit.TextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Password") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = com.velunara.browser.ui.containment.velunaraFilledTextFieldColors()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Action Buttons (PixelMusic inspired tactile expressive layout)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Secondary action: "Never for this site"
                        com.velunara.browser.ui.kit.FilledTonalButton(
                            onClick = {
                                if (!isClosing) {
                                    onNever()
                                }
                            },
                            enabled = !isClosing,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Never",
                                style = VelunaraText.button,
                                maxLines = 1
                            )
                        }

                        // Primary action: "Save"
                        Button(
                            onClick = {
                                if (!isClosing) {
                                    VelunaraLiveActionBus.postCredentialSaved(
                                        domain = cleanDomain,
                                        username = username,
                                        password = password,
                                        isUpdate = false
                                    )
                                    onSave(username, password)
                                    isClosing = true
                                }
                            },
                            enabled = !isClosing,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Save",
                                style = VelunaraText.button,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
