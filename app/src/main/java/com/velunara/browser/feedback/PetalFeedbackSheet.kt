package com.velunara.browser.feedback

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.velunara.browser.appicon.VelunaraAppIcons
import com.velunara.browser.haptics.VelunaraHapticEngine
import com.velunara.browser.ui.components.ExpressiveSplitButton
import com.velunara.browser.ui.components.VelunaraSpring
import com.velunara.browser.ui.components.SplitButtonVariant
import com.velunara.browser.ui.containment.*
import com.velunara.browser.ui.kit.TextButton
import com.velunara.browser.ui.kit.TextField
import com.velunara.browser.ui.theme.ExpressiveButtonShape
import com.velunara.browser.ui.theme.VelunaraText
import java.text.NumberFormat

/**
 * Unified Material 3 Expressive + Liquid Glass Feedback & Stars Sheet for Google Play Store and GitHub.
 *
 * Uses [VelunaraSheet], [VelunaraSheetCard], [velunaraSheetSurface], [ExpressiveSplitButton], and
 * [VelunaraPopupMenu] so both container backdrop blur/refraction and split-button menus adapt
 * smoothly to Liquid Glass and M3E themes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraFeedbackSheet(
    onDismiss: () -> Unit,
    isAutoPrompt: Boolean = false,
    initialStars: Int = 0,
    onMessage: (String) -> Unit = {},
    onOpenReviews: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val activity: Activity? = remember(context) { VelunaraAppIcons.findActivity(context) }
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val haptics = remember(context) { VelunaraHapticEngine.getInstance(context) }
    val cs = MaterialTheme.colorScheme
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")

    var selectedStars by remember { mutableIntStateOf(initialStars.coerceIn(0, 5)) }
    var feedbackNote by remember { mutableStateOf("") }
    var playRated by remember { mutableStateOf(sp.getBoolean(VelunaraFeedbackManager.PREF_PLAY_RATED, false)) }
    var githubStarred by remember { mutableStateOf(sp.getBoolean(VelunaraFeedbackManager.PREF_GITHUB_STARRED, false)) }
    var githubStarsCount by remember { mutableStateOf(VelunaraFeedbackManager.cachedGitHubStars(sp)) }

    var playMenuExpanded by remember { mutableStateOf(false) }
    var githubMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (isAutoPrompt) {
            VelunaraFeedbackManager.markPromptShown(sp)
        }
        val fresh = VelunaraFeedbackManager.fetchGitHubStarsIfNeeded(sp)
        if (fresh != null) {
            githubStarsCount = fresh
        }
    }

    val starLabels = remember {
        listOf(
            "Needs work",
            "Could be better",
            "Decent",
            "Really good!",
            "Love it!"
        )
    }

    VelunaraSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VelunaraSheetHeader(
                title = if (isAutoPrompt) "Enjoying Velunara?" else "Rate & Star Velunara",
                subtitle = "Review on Google Play or send a diagnostic report you can inspect first",
                leading = {
                    val badgeContainer = cs.primaryContainer
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(ExpressiveButtonShape)
                            .background(badgeContainer)
                            .then(
                                if (isGlass) Modifier.liquidGlassChrome(
                                    shape = ExpressiveButtonShape,
                                    enabled = true,
                                    sheenIntensity = 0.55f,
                                    tintColor = badgeContainer
                                ) else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selectedStars >= 4) Icons.Rounded.AutoAwesome else Icons.Rounded.Star,
                            contentDescription = null,
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                },
            )

            // 1..5 Star Rating Card
            VelunaraSheetCard(
                color = cs.surfaceContainerHighest,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your rating",
                        style = VelunaraText.sectionHeader,
                        color = cs.onSurface
                    )
                    if (selectedStars in 1..5) {
                        Surface(
                            shape = CircleShape,
                            color = if (VelunaraFeedbackManager.isPositiveRating(selectedStars)) cs.primaryContainer else cs.secondaryContainer,
                            contentColor = if (VelunaraFeedbackManager.isPositiveRating(selectedStars)) cs.onPrimaryContainer else cs.onSecondaryContainer
                        ) {
                            Text(
                                text = "${selectedStars}★ · ${starLabels[selectedStars - 1]}",
                                style = VelunaraText.badge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..5).forEach { star ->
                        val active = star <= selectedStars
                        val tileContainer by animateColorAsState(
                            targetValue = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
                            animationSpec = VelunaraSpring.quick(),
                            label = "star_bg_$star"
                        )
                        val starTint by animateColorAsState(
                            targetValue = if (active) cs.primary else cs.onSurfaceVariant,
                            animationSpec = VelunaraSpring.quick(),
                            label = "star_fg_$star"
                        )
                        val starScale by animateFloatAsState(
                            targetValue = if (star == selectedStars) 1.06f else 1f,
                            animationSpec = VelunaraSpring.quick(),
                            label = "star_scale_$star"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .graphicsLayer {
                                    scaleX = starScale
                                    scaleY = starScale
                                }
                                .velunaraSheetSurface(
                                    shape = ExpressiveButtonShape,
                                    color = tileContainer,
                                    onClick = {
                                        selectedStars = star
                                        haptics.play(VelunaraHapticEngine.Pattern.CLICK, 0.75f)
                                    },
                                    role = Role.Button,
                                    sheen = if (active) 0.55f else 0.25f
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (active) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "$star stars",
                                tint = starTint,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = selectedStars in 1..3,
                    enter = fadeIn(VelunaraSpring.calm()) + expandVertically(VelunaraSpring.calm()),
                    exit = fadeOut(VelunaraSpring.calm()) + shrinkVertically(VelunaraSpring.calm())
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Tell us what felt rough so we can fix it directly (Play Store review remains available in the menu too).",
                            style = VelunaraText.rowSubtitle,
                            color = cs.onSurfaceVariant
                        )
                        TextField(
                            value = feedbackNote,
                            onValueChange = { feedbackNote = it },
                            label = { Text("Optional feedback note") },
                            placeholder = { Text("Slow page, UI glitch, missing feature...") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(16.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = if (isGlass) velunaraGroupSurfaceColor() else cs.surfaceContainerHigh,
                                unfocusedContainerColor = if (isGlass) velunaraGroupSurfaceColor() else cs.surfaceContainerHigh,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            glass = false
                        )
                    }
                }

                AnimatedVisibility(
                    visible = selectedStars >= 4,
                    enter = fadeIn(VelunaraSpring.calm()) + expandVertically(VelunaraSpring.calm()),
                    exit = fadeOut(VelunaraSpring.calm()) + shrinkVertically(VelunaraSpring.calm())
                ) {
                    Text(
                        text = "Thank you! Your stars help others discover Velunara on Google Play and support open-source development on GitHub.",
                        style = VelunaraText.rowSubtitle,
                        color = cs.primary,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            // Public reviews shared with the website (/reviews)
            if (onOpenReviews != null) {
                VelunaraSheetCard(
                    color = cs.surfaceContainerHighest,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    VelunaraSheetSectionLabel("Public reviews", modifier = Modifier.padding(0.dp))
                    Text(
                        text = "Post a review everyone can read, in the app and on Velunara's website. No account needed.",
                        style = VelunaraText.rowSubtitle,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                    )
                    com.velunara.browser.ui.kit.FilledTonalButton(onClick = onOpenReviews) {
                        Icon(Icons.Rounded.Reviews, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Read & write reviews", style = VelunaraText.button)
                    }
                }
            }

            // Platform Action Cards with ExpressiveSplitButton + VelunaraPopupMenu
            VelunaraSheetCard(
                color = cs.surfaceContainerHighest,
                contentPadding = PaddingValues(14.dp)
            ) {
                // Google Play Store Split Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VelunaraSheetSectionLabel("Google Play & Feedback", modifier = Modifier.padding(0.dp))
                    if (playRated) {
                        Surface(
                            shape = CircleShape,
                            color = cs.primaryContainer,
                            contentColor = cs.onPrimaryContainer
                        ) {
                            Text(
                                text = "Thanked",
                                style = VelunaraText.badge,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                Box(modifier = Modifier.fillMaxWidth()) {
                    val isLowStar = selectedStars in 1..3
                    ExpressiveSplitButton(
                        label = if (isLowStar) "Send Private Feedback" else "Rate on Play Store",
                        icon = if (isLowStar) Icons.Rounded.Mail else Icons.Rounded.Star,
                        variant = SplitButtonVariant.FILLED,
                        isMenuExpanded = playMenuExpanded,
                        onPrimaryClick = {
                            val stars = if (selectedStars in 1..5) selectedStars else 5
                            VelunaraFeedbackManager.markPlayRated(sp, stars)
                            playRated = true
                            if (isLowStar) {
                                VelunaraFeedbackManager.sendFeedbackReport(context, stars, feedbackNote)
                                onMessage("Opening feedback composer with diagnostics")
                                onDismiss()
                            } else {
                                VelunaraFeedbackManager.requestPlayReview(activity, context) { openedFallback ->
                                    if (openedFallback) {
                                        onMessage("Opening Velunara on Google Play")
                                    } else {
                                        onMessage("Thanks for rating Velunara!")
                                    }
                                }
                                onDismiss()
                            }
                        },
                        onMenuClick = { playMenuExpanded = true },
                        modifier = Modifier.wrapContentWidth()
                    )

                    VelunaraPopupMenu(
                        expanded = playMenuExpanded,
                        onDismissRequest = { playMenuExpanded = false }
                    ) {
                        VelunaraPopupMenuItem(
                            text = { Text("Open Play Store Listing", style = VelunaraText.button) },
                            leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null) },
                            onClick = {
                                playMenuExpanded = false
                                VelunaraFeedbackManager.markPlayRated(sp, if (selectedStars in 1..5) selectedStars else 5)
                                playRated = true
                                VelunaraFeedbackManager.openPlayStoreListing(context)
                                onDismiss()
                            }
                        )
                        VelunaraPopupMenuItem(
                            text = { Text("Send Feedback & Diagnostics", style = VelunaraText.button) },
                            leadingIcon = { Icon(Icons.Rounded.Mail, contentDescription = null) },
                            onClick = {
                                playMenuExpanded = false
                                VelunaraFeedbackManager.sendFeedbackReport(context, selectedStars, feedbackNote)
                                onDismiss()
                            }
                        )
                        if (isAutoPrompt) {
                            VelunaraMenuDivider()
                            VelunaraPopupMenuItem(
                                text = { Text("Don't ask again", style = VelunaraText.button) },
                                leadingIcon = { Icon(Icons.Rounded.NotificationsOff, contentDescription = null) },
                                destructive = true,
                                onClick = {
                                    playMenuExpanded = false
                                    VelunaraFeedbackManager.markOptOut(sp)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }


            }

            if (isAutoPrompt) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            VelunaraFeedbackManager.markOptOut(sp)
                            onDismiss()
                        }
                    ) {
                        Text("Don't ask again")
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Remind me later")
                    }
                }
            }
        }
    }
}
