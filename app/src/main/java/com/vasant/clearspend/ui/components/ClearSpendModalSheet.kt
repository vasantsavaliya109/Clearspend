package com.vasant.clearspend.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vasant.clearspend.ui.theme.ClearSpendColors

/**
 * Keyboard-resilient, IME-safe ModalBottomSheet shell used across all ClearSpend input sheets.
 *
 * Fixes the classic Compose ModalBottomSheet + Android IME bug:
 * 1. Disables ModalBottomSheet's default contentWindowInsets (`WindowInsets(0)`) so IME/nav insets
 *    are NEVER double-applied.
 * 2. Applies a single, clean `.navigationBarsPadding().imePadding()` on the outer sheet Column.
 * 3. Uses a 3-zone structure:
 *    - Fixed top header (drag handle pill + title + subtitle + accessible Close button)
 *    - Scrollable middle body (`Modifier.weight(1f, fill = false).verticalScroll(scrollState)`)
 *      that gracefully compresses when the keyboard opens and expands back when it closes.
 *    - Sticky bottom footer (inline validation error + full-width primary CTA button) that stays
 *      docked above the keyboard while typing and immediately settles cleanly when the keyboard closes.
 * 4. Watches `WindowInsets.ime` transitions (open -> closed) and smoothly clamps/recovers scroll
 *    position so closing the keyboard never leaves clipped fields or orphaned blank space.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClearSpendModalSheet(
    title: String,
    onDismiss: () -> Unit,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    headerIcon: ImageVector? = null,
    primaryActionIcon: ImageVector? = null,
    primaryActionColor: Color = ClearSpendColors.SoftIndigo,
    primaryActionEnabled: Boolean = true,
    primaryActionTestTag: String = "sheet_primary_action",
    errorMessage: String? = null,
    scrollState: ScrollState = rememberScrollState(),
    secondaryFooterContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Track IME visibility so we can smoothly recover layout/scroll when keyboard closes
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val isImeVisible = imeBottomPx > 0
    var wasImeVisible by remember { mutableStateOf(false) }

    LaunchedEffect(isImeVisible) {
        if (isImeVisible) {
            wasImeVisible = true
        } else if (wasImeVisible) {
            wasImeVisible = false
            // Clamp scroll offset to the newly expanded viewport maxValue so no blank gap or clipping remains
            val clampedTarget = scrollState.value.coerceAtMost(scrollState.maxValue)
            if (scrollState.value != clampedTarget) {
                scrollState.animateScrollTo(clampedTarget)
            } else if (scrollState.maxValue == 0 && scrollState.value > 0) {
                scrollState.animateScrollTo(0)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            keyboardController?.hide()
            focusManager.clearFocus()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = ClearSpendColors.PureWhite,
        contentColor = ClearSpendColors.NavyInk,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) },
        modifier = modifier.statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // 1. Fixed Header with crisp drag pill, icon/title/subtitle, and close button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ClearSpendColors.PureWhite)
                    .padding(top = 10.dp, bottom = 12.dp, start = 20.dp, end = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(end = 8.dp, bottom = 10.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(ClearSpendColors.BorderSand)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (headerIcon != null) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ClearSpendColors.Lavender),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = headerIcon,
                                    contentDescription = null,
                                    tint = ClearSpendColors.SoftIndigo,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineMedium,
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
                    }
                    IconButton(
                        onClick = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            onDismiss()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sheet_close_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(ClearSpendColors.WarmIvory),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close sheet",
                                tint = ClearSpendColors.NavyInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = ClearSpendColors.BorderSand)

            // 2. Scrollable Middle Body — dynamically shrinks while keyboard is open, expands cleanly on close
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content
            )

            // 3. Sticky Footer — always visible & reachable both when keyboard is open and when closed
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                color = ClearSpendColors.PureWhite,
                shadowElevation = 6.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = ClearSpendColors.BorderSand)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnimatedVisibility(
                            visible = !errorMessage.isNullOrBlank(),
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ClearSpendColors.RoseTint,
                                border = BorderStroke(1.dp, ClearSpendColors.SoftRose.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = ClearSpendColors.DeepRose,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = errorMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = ClearSpendColors.DeepRose,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        secondaryFooterContent?.invoke()

                        Button(
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                onPrimaryAction()
                            },
                            enabled = primaryActionEnabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag(primaryActionTestTag),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryActionColor,
                                contentColor = ClearSpendColors.PureWhite,
                                disabledContainerColor = ClearSpendColors.BorderSand,
                                disabledContentColor = ClearSpendColors.NeutralGrey
                            )
                        ) {
                            if (primaryActionIcon != null) {
                                Icon(
                                    imageVector = primaryActionIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = primaryActionLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
