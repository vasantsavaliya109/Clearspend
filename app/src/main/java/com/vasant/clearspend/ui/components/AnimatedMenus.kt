package com.vasant.clearspend.ui.components

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.vasant.clearspend.ui.theme.ClearSpendColors
import kotlinx.coroutines.delay

/**
 * Checks Android's system reduced-motion setting (ANIMATOR_DURATION_SCALE == 0f).
 */
@Composable
fun rememberIsReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (_: Exception) {
            false
        }
    }
}

data class ClearSpendMenuAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val subtitle: String? = null,
    val isDestructive: Boolean = false,
    val tint: Color? = null,
    val onClick: () -> Unit
)

/**
 * 1. ANIMATED CONTEXT MENU
 * Dimmed scrim + scale/fade/direction-aware slide surface + staggered item reveals + outside-tap & back-press dismiss.
 */
@Composable
fun AnimatedContextMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    title: String? = null,
    subtitle: String? = null,
    actions: List<ClearSpendMenuAction>
) {
    if (!expanded) return
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberIsReducedMotionEnabled()
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        visible = true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ClearSpendColors.ScrimInk)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = if (reducedMotion) fadeIn(tween(1)) else {
                    fadeIn(tween(180)) +
                        scaleIn(initialScale = 0.90f, animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)) +
                        slideInVertically(initialOffsetY = { it / 12 }, animationSpec = tween(220, easing = FastOutSlowInEasing))
                },
                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.94f, animationSpec = tween(140))
            ) {
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(min = 260.dp, max = 340.dp)
                        .shadow(18.dp, RoundedCornerShape(24.dp), ambientColor = ClearSpendColors.NavyInk.copy(alpha = 0.14f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    shape = RoundedCornerShape(24.dp),
                    color = ClearSpendColors.PureWhite,
                    border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
                ) {
                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                        if (!title.isNullOrBlank()) {
                            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ClearSpendColors.NavyInk,
                                    maxLines = 1
                                )
                                if (!subtitle.isNullOrBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ClearSpendColors.NeutralGrey,
                                        maxLines = 1
                                    )
                                }
                            }
                            HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(vertical = 4.dp))
                        }
                        actions.forEachIndexed { index, action ->
                            StaggeredMenuItemRow(
                                action = action,
                                index = index,
                                reducedMotion = reducedMotion,
                                onSelect = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDismiss()
                                    action.onClick()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 2. PREMIUM POPUP MENU (Contextual three-dot floating menu)
 */
@Composable
fun PremiumPopupMenu(
    actions: List<ClearSpendMenuAction>,
    modifier: Modifier = Modifier,
    contentDescriptionText: String = "More options",
    testTagPrefix: String = "popup_menu"
) {
    var expanded by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberIsReducedMotionEnabled()

    val rotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "popup_icon_rotation"
    )

    Box(modifier = modifier) {
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                expanded = !expanded
            },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("${testTagPrefix}_trigger")
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = contentDescriptionText,
                tint = if (expanded) ClearSpendColors.SoftIndigo else ClearSpendColors.NeutralGrey,
                modifier = Modifier.rotate(rotation)
            )
        }

        if (expanded) {
            var showContent by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { showContent = true }

            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, 12),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(
                    focusable = true,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true,
                    clippingEnabled = true
                )
            ) {
                AnimatedVisibility(
                    visible = showContent,
                    enter = if (reducedMotion) fadeIn(tween(1)) else {
                        fadeIn(tween(150)) +
                            scaleIn(
                                initialScale = 0.86f,
                                transformOrigin = TransformOrigin(1f, 0f),
                                animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium)
                            )
                    },
                    exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.90f, transformOrigin = TransformOrigin(1f, 0f))
                ) {
                    Surface(
                        modifier = Modifier
                            .widthIn(min = 200.dp, max = 248.dp)
                            .shadow(14.dp, RoundedCornerShape(18.dp), ambientColor = ClearSpendColors.NavyInk.copy(alpha = 0.14f)),
                        shape = RoundedCornerShape(18.dp),
                        color = ClearSpendColors.PureWhite,
                        border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
                    ) {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            actions.forEachIndexed { index, action ->
                                if (action.isDestructive && index > 0) {
                                    HorizontalDivider(
                                        color = ClearSpendColors.BorderSand,
                                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 12.dp)
                                    )
                                }
                                StaggeredMenuItemRow(
                                    action = action,
                                    index = index,
                                    reducedMotion = reducedMotion,
                                    compact = true,
                                    onSelect = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        expanded = false
                                        action.onClick()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 3. MORPHING FLOATING ACTION MENU (Expandable Quick-Add FAB)
 */
@Composable
fun MorphingFloatingActionMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    actions: List<ClearSpendMenuAction>,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberIsReducedMotionEnabled()

    if (expanded) {
        BackHandler { onExpandedChange(false) }
    }

    val transition = updateTransition(targetState = expanded, label = "morphing_fab_transition")

    val panelCorner by transition.animateDp(
        transitionSpec = {
            if (reducedMotion) tween(0) else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "fab_corner"
    ) { isExpanded -> if (isExpanded) 24.dp else 18.dp }

    val panelElevation by transition.animateDp(
        transitionSpec = { if (reducedMotion) tween(0) else tween(220) },
        label = "fab_elevation"
    ) { isExpanded -> if (isExpanded) 16.dp else 6.dp }

    val containerColor by transition.animateColor(
        transitionSpec = { if (reducedMotion) tween(0) else tween(200) },
        label = "fab_color"
    ) { isExpanded -> if (isExpanded) ClearSpendColors.PureWhite else ClearSpendColors.SoftIndigo }

    val borderColor by transition.animateColor(
        transitionSpec = { if (reducedMotion) tween(0) else tween(200) },
        label = "fab_border"
    ) { isExpanded -> if (isExpanded) ClearSpendColors.BorderSand else Color.Transparent }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(if (reducedMotion) tween(1) else tween(200)),
            exit = fadeOut(if (reducedMotion) tween(1) else tween(160))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ClearSpendColors.ScrimInk)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onExpandedChange(false) }
                    )
            )
        }

        Box(
            modifier = modifier
                .align(Alignment.BottomEnd),
            contentAlignment = Alignment.BottomEnd
        ) {
            Surface(
                modifier = Modifier
                    .shadow(
                        elevation = panelElevation,
                        shape = RoundedCornerShape(panelCorner),
                        ambientColor = ClearSpendColors.SoftIndigo.copy(alpha = 0.25f)
                    )
                    .animateContentSize(
                        animationSpec = if (reducedMotion) tween(0) else spring(
                            dampingRatio = 0.78f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                shape = RoundedCornerShape(panelCorner),
                color = containerColor,
                border = BorderStroke(1.dp, borderColor)
            ) {
                AnimatedContent(
                    targetState = expanded,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                        } else {
                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, transformOrigin = TransformOrigin(1f, 1f))) togetherWith
                                (fadeOut(tween(110)) + scaleOut(targetScale = 0.94f, transformOrigin = TransformOrigin(1f, 1f)))
                        }
                    },
                    label = "fab_morph_content"
                ) { isExpanded ->
                    if (!isExpanded) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clickable(
                                    role = Role.Button,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onExpandedChange(true)
                                    }
                                )
                                .testTag("quick_add_fab")
                                .semantics { contentDescription = "Open Quick Add Menu" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = ClearSpendColors.PureWhite,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .width(276.dp)
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.padding(start = 6.dp)) {
                                    Text(
                                        text = "Quick Add",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ClearSpendColors.NavyInk
                                    )
                                    Text(
                                        text = "Record in seconds",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ClearSpendColors.NeutralGrey
                                    )
                                }
                                Surface(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            role = Role.Button,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onExpandedChange(false)
                                            }
                                        )
                                        .testTag("quick_add_close"),
                                    color = ClearSpendColors.Lavender,
                                    shape = CircleShape
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Close Quick Add Menu",
                                            tint = ClearSpendColors.DeepIndigo,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = ClearSpendColors.BorderSand)
                            Spacer(modifier = Modifier.height(6.dp))

                            actions.forEachIndexed { index, action ->
                                StaggeredMenuItemRow(
                                    action = action,
                                    index = index,
                                    reducedMotion = reducedMotion,
                                    onSelect = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onExpandedChange(false)
                                        action.onClick()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4. ANIMATED DROPDOWN MENU
 */
@Composable
fun <T> AnimatedDropdownMenu(
    label: String,
    selectedItem: T,
    items: List<T>,
    itemLabel: (T) -> String,
    onItemSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    testTag: String = "animated_dropdown"
) {
    var expanded by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberIsReducedMotionEnabled()

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "dropdown_chevron"
    )

    Column(modifier = modifier) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = ClearSpendColors.NeutralGrey,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        expanded = !expanded
                    }
                )
                .testTag(testTag),
            shape = RoundedCornerShape(14.dp),
            color = ClearSpendColors.PureWhite,
            border = BorderStroke(1.dp, if (expanded) ClearSpendColors.SoftIndigo else ClearSpendColors.BorderSand)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = ClearSpendColors.SoftIndigo,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = itemLabel(selectedItem),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = ClearSpendColors.NavyInk,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Toggle options",
                    tint = if (expanded) ClearSpendColors.SoftIndigo else ClearSpendColors.NeutralGrey,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = if (reducedMotion) fadeIn(tween(1)) else {
                fadeIn(tween(160)) + expandVertically(animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow))
            },
            exit = if (reducedMotion) fadeOut(tween(1)) else fadeOut(tween(120)) + shrinkVertically(tween(160))
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .shadow(8.dp, RoundedCornerShape(16.dp), ambientColor = ClearSpendColors.NavyInk.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(16.dp),
                color = ClearSpendColors.PureWhite,
                border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
            ) {
                Column(modifier = Modifier.padding(6.dp)) {
                    items.forEach { item ->
                        val isSelected = item == selectedItem
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) ClearSpendColors.Lavender else Color.Transparent)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onItemSelected(item)
                                    expanded = false
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = itemLabel(item),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (isSelected) ClearSpendColors.DeepIndigo else ClearSpendColors.NavyInk
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(ClearSpendColors.SoftIndigo)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 5. MORPHING CONTEXT MENU
 */
@Composable
fun MorphingContextMenu(
    triggerLabel: String,
    triggerIcon: ImageVector,
    actions: List<ClearSpendMenuAction>,
    modifier: Modifier = Modifier,
    testTag: String = "morphing_context_menu"
) {
    var expanded by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberIsReducedMotionEnabled()

    val transition = updateTransition(targetState = expanded, label = "morph_ctx_menu")
    val radius by transition.animateDp(
        transitionSpec = { if (reducedMotion) tween(0) else spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow) },
        label = "morph_ctx_radius"
    ) { if (it) 20.dp else 14.dp }

    val bgColor by transition.animateColor(
        transitionSpec = { if (reducedMotion) tween(0) else tween(200) },
        label = "morph_ctx_bg"
    ) { if (it) ClearSpendColors.PureWhite else ClearSpendColors.Lavender }

    Surface(
        modifier = modifier
            .animateContentSize(
                animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
            ),
        shape = RoundedCornerShape(radius),
        color = bgColor,
        border = BorderStroke(1.dp, if (expanded) ClearSpendColors.BorderSand else ClearSpendColors.SoftIndigo.copy(alpha = 0.18f))
    ) {
        if (!expanded) {
            Row(
                modifier = Modifier
                    .clickable(role = Role.Button) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        expanded = true
                    }
                    .padding(horizontal = 14.dp, vertical = 11.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = triggerIcon,
                    contentDescription = null,
                    tint = ClearSpendColors.DeepIndigo,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = triggerLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ClearSpendColors.DeepIndigo
                )
            }
        } else {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = triggerLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = ClearSpendColors.NavyInk,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    IconButton(
                        onClick = { expanded = false },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close actions",
                            tint = ClearSpendColors.NeutralGrey,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                actions.forEachIndexed { idx, action ->
                    StaggeredMenuItemRow(
                        action = action,
                        index = idx,
                        reducedMotion = reducedMotion,
                        compact = true,
                        onSelect = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            expanded = false
                            action.onClick()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StaggeredMenuItemRow(
    action: ClearSpendMenuAction,
    index: Int,
    reducedMotion: Boolean,
    compact: Boolean = false,
    onSelect: () -> Unit
) {
    var visible by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(action.id) {
        if (!reducedMotion) {
            delay((index * 28L).coerceAtMost(180L))
            visible = true
        }
    }

    val fgColor = when {
        action.isDestructive -> ClearSpendColors.DeepRose
        action.tint != null -> action.tint
        else -> ClearSpendColors.NavyInk
    }
    val badgeBg = when {
        action.isDestructive -> ClearSpendColors.RoseTint
        action.tint != null -> action.tint.copy(alpha = 0.12f)
        else -> ClearSpendColors.Lavender
    }
    val iconColor = when {
        action.isDestructive -> ClearSpendColors.DeepRose
        action.tint != null -> action.tint
        else -> ClearSpendColors.SoftIndigo
    }

    AnimatedVisibility(
        visible = visible,
        enter = if (reducedMotion) fadeIn(tween(1)) else {
            fadeIn(tween(160)) + slideInVertically(initialOffsetY = { 16 }, animationSpec = tween(180, easing = FastOutSlowInEasing))
        },
        exit = fadeOut(tween(80)) + slideOutVertically(targetOffsetY = { 8 })
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onSelect)
                .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 9.dp else 10.dp)
                .testTag("menu_action_${action.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 32.dp else 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(if (compact) 17.dp else 19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = fgColor,
                    maxLines = 1
                )
                if (!action.subtitle.isNullOrBlank()) {
                    Text(
                        text = action.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = ClearSpendColors.NeutralGrey,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
