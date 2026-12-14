package com.vasant.clearspend.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vasant.clearspend.ui.theme.ClearSpendColors
import com.vasant.clearspend.util.MoneyUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ClearSpendCard(
    modifier: Modifier = Modifier,
    containerColor: Color = ClearSpendColors.PureWhite,
    borderColor: Color = ClearSpendColors.BorderSand,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 1.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 1.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/**
 * Smoothly counts integer paise values for dashboard KPIs without floating-point drift.
 */
@Composable
fun AnimatedMoneyText(
    amountPaise: Long,
    currencyCode: String = "INR",
    style: TextStyle = MaterialTheme.typography.headlineLarge,
    color: Color = ClearSpendColors.NavyInk,
    showPlusSign: Boolean = false,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberIsReducedMotionEnabled()
    val clampedTarget = amountPaise.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
    val animatedPaise by animateIntAsState(
        targetValue = clampedTarget,
        animationSpec = if (reducedMotion) tween(0) else tween(520, easing = FastOutSlowInEasing),
        label = "animated_money"
    )
    val displayPaise = if (amountPaise > Int.MAX_VALUE || amountPaise < Int.MIN_VALUE) amountPaise else animatedPaise.toLong()
    Text(
        text = MoneyUtils.formatPaise(displayPaise, currencyCode, showPlusSign = showPlusSign),
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

fun categoryIconForKey(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "directions_bus", "transport" -> Icons.Rounded.DirectionsBus
    "restaurant", "food" -> Icons.Rounded.Restaurant
    "free_breakfast", "breakfast" -> Icons.Rounded.FreeBreakfast
    "lunch_dining", "lunch" -> Icons.Rounded.LunchDining
    "dinner_dining", "dinner" -> Icons.Rounded.DinnerDining
    "shopping_bag", "shopping" -> Icons.Rounded.ShoppingBag
    "school", "education" -> Icons.Rounded.School
    "account_balance", "college fees" -> Icons.Rounded.AccountBalance
    "menu_book", "books and stationery" -> Icons.Rounded.MenuBook
    "movie", "entertainment" -> Icons.Rounded.Movie
    "smartphone", "mobile recharge" -> Icons.Rounded.Smartphone
    "wifi", "internet" -> Icons.Rounded.Wifi
    "person", "personal" -> Icons.Rounded.Person
    "medical_services", "health" -> Icons.Rounded.MedicalServices
    "account_balance_wallet", "pocket money" -> Icons.Rounded.AccountBalanceWallet
    "workspace_premium", "scholarship" -> Icons.Rounded.WorkspacePremium
    "family_restroom", "family allowance" -> Icons.Rounded.FamilyRestroom
    "work", "part-time work" -> Icons.Rounded.Work
    "laptop", "freelancing" -> Icons.Rounded.Laptop
    "card_giftcard", "gift" -> Icons.Rounded.CardGiftcard
    "replay", "refund" -> Icons.Rounded.Replay
    "payments", "other income" -> Icons.Rounded.Payments
    "savings" -> Icons.Rounded.Savings
    "groups" -> Icons.Rounded.Groups
    else -> Icons.Rounded.Category
}

fun safeParseColorHex(hex: String, fallback: Color = ClearSpendColors.SoftIndigo): Color {
    return try {
        val parsed = android.graphics.Color.parseColor(hex)
        Color(parsed)
    } catch (_: Exception) {
        fallback
    }
}

@Composable
fun CategoryIconBadge(
    iconKey: String,
    colorHex: String = "#6658B5",
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp
) {
    val tint = safeParseColorHex(colorHex)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(13.dp))
            .background(tint.copy(alpha = 0.13f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = categoryIconForKey(iconKey),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = backgroundColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

/**
 * Keyboard-aware OutlinedTextField with automatic BringIntoViewRequester so focused fields
 * smoothly scroll into view when the Android soft keyboard opens inside bottom sheets or forms.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClearSpendTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    prefixText: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: ImageVector? = null,
    isError: Boolean = false,
    supportingText: String? = null,
    testTag: String? = null
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isNotBlank()) ({ Text(placeholder, color = ClearSpendColors.NeutralGrey) }) else null,
        prefix = if (prefixText != null) ({ Text(prefixText, fontWeight = FontWeight.SemiBold, color = ClearSpendColors.NavyInk) }) else null,
        leadingIcon = leadingIcon?.let {
            { Icon(it, contentDescription = null, tint = if (isError) ClearSpendColors.DeepRose else ClearSpendColors.SoftIndigo, modifier = Modifier.size(19.dp)) }
        },
        isError = isError,
        supportingText = supportingText?.let { msg ->
            { Text(msg, color = if (isError) ClearSpendColors.DeepRose else ClearSpendColors.NeutralGrey) }
        },
        singleLine = singleLine,
        maxLines = maxLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ClearSpendColors.SoftIndigo,
            unfocusedBorderColor = ClearSpendColors.BorderSand,
            errorBorderColor = ClearSpendColors.DeepRose,
            focusedContainerColor = ClearSpendColors.PureWhite,
            unfocusedContainerColor = ClearSpendColors.PureWhite,
            errorContainerColor = ClearSpendColors.PureWhite,
            focusedLabelColor = ClearSpendColors.SoftIndigo,
            errorLabelColor = ClearSpendColors.DeepRose,
            cursorColor = ClearSpendColors.SoftIndigo
        ),
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .onFocusEvent { focusState ->
                if (focusState.isFocused) {
                    coroutineScope.launch {
                        // Wait briefly for IME animation insets to settle before requesting bring-into-view
                        delay(180)
                        bringIntoViewRequester.bringIntoView()
                    }
                }
            }
            .let { if (testTag != null) it.testTag(testTag) else it }
    )
}

@Composable
fun ClearSpendEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberIsReducedMotionEnabled()
    val infinite = rememberInfiniteTransition(label = "empty_pulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = if (reducedMotion) 1f else 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "empty_alpha"
    )

    ClearSpendCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = ClearSpendColors.PureWhite,
        contentPadding = PaddingValues(28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(ClearSpendColors.Lavender),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ClearSpendColors.SoftIndigo,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ClearSpendColors.NavyInk,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = ClearSpendColors.NeutralGrey,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ClearSpendSkeletonCard(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "skeleton")
    val alpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "skeleton_alpha"
    )
    ClearSpendCard(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(14.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(ClearSpendColors.Lavender.copy(alpha = alpha))
        )
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ClearSpendColors.SurfaceWarm.copy(alpha = alpha))
        )
    }
}

@Composable
fun ConfirmDestructiveDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ClearSpendColors.PureWhite,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ClearSpendColors.RoseTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ClearSpendColors.DeepRose)
            }
        },
        title = { Text(title, color = ClearSpendColors.NavyInk, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, color = ClearSpendColors.NeutralGrey, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.DeepRose),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
            ) {
                Text("Cancel", color = ClearSpendColors.NavyInk)
            }
        }
    )
}

@Composable
fun SuccessConfirmationBanner(
    message: String?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.95f),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = ClearSpendColors.NavyInk,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = ClearSpendColors.Lavender,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = ClearSpendColors.PureWhite
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = ClearSpendColors.NavyInk
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ClearSpendColors.SoftIndigo
                )
            }
        }
    }
}
