package com.vasant.clearspend.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vasant.clearspend.R
import com.vasant.clearspend.security.SecurityManager
import com.vasant.clearspend.ui.components.rememberIsReducedMotionEnabled
import com.vasant.clearspend.ui.theme.ClearSpendColors
import kotlinx.coroutines.delay

@Composable
fun ClearSpendSplashScreen(onFinished: () -> Unit) {
    val reducedMotion = rememberIsReducedMotionEnabled()
    var started by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        started = true
        delay(if (reducedMotion) 400L else 1250L)
        onFinished()
    }

    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.72f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessLow),
        label = "splash_scale"
    )
    val textAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = if (reducedMotion) tween(0) else tween(650, easing = FastOutSlowInEasing),
        label = "splash_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .systemBarsPadding()
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.clearspend_icon_fg),
                contentDescription = "ClearSpend logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(104.dp)
                    .scale(logoScale)
                    .clip(RoundedCornerShape(28.dp))
            )
            Spacer(Modifier.height(22.dp))
            Text(
                text = "ClearSpend",
                style = MaterialTheme.typography.displayLarge,
                color = ClearSpendColors.NavyInk,
                modifier = Modifier.alpha(textAlpha)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Your Money. Your Friends. Your Clarity.",
                style = MaterialTheme.typography.titleMedium,
                color = ClearSpendColors.SoftIndigo,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(textAlpha)
            )
        }

        Text(
            text = "Made by Vasant",
            style = MaterialTheme.typography.labelMedium,
            color = ClearSpendColors.NeutralGrey,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
                .alpha(textAlpha)
        )
    }
}

@Composable
fun AppLockScreen(
    pinHashRecord: String,
    biometricEnabled: Boolean,
    onRequestBiometric: () -> Unit,
    onUnlocked: () -> Unit
) {
    // Prevent bypassing the PIN lock screen via hardware/gesture back press
    BackHandler(enabled = true) { /* Consume back while locked */ }

    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled) {
            onRequestBiometric()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .systemBarsPadding()
            .testTag("app_lock_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(ClearSpendColors.Lavender),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = ClearSpendColors.SoftIndigo, modifier = Modifier.size(30.dp))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Unlock ClearSpend", style = MaterialTheme.typography.headlineMedium, color = ClearSpendColors.NavyInk)
                Text("Enter your security PIN", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
            }

            // PIN dots
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(6) { idx ->
                    val filled = idx < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(if (filled) ClearSpendColors.SoftIndigo else ClearSpendColors.BorderSand)
                    )
                }
            }

            if (errorMessage != null) {
                Text(errorMessage!!, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.DeepRose)
            }

            // Numeric Keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("BIO", "0", "DEL")
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        row.forEach { key ->
                            Surface(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        errorMessage = null
                                        when (key) {
                                            "DEL" -> if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                                            "BIO" -> if (biometricEnabled) onRequestBiometric()
                                            else -> {
                                                if (enteredPin.length < 6) {
                                                    val next = enteredPin + key
                                                    enteredPin = next
                                                    if (next.length >= 4 && SecurityManager.verifyPin(next, pinHashRecord)) {
                                                        onUnlocked()
                                                    } else if (next.length == 6) {
                                                        errorMessage = "Incorrect PIN. Try again."
                                                        enteredPin = ""
                                                    }
                                                }
                                            }
                                        }
                                    },
                                shape = CircleShape,
                                color = ClearSpendColors.PureWhite,
                                border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when (key) {
                                        "DEL" -> Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace", tint = ClearSpendColors.NavyInk)
                                        "BIO" -> Icon(
                                            Icons.Rounded.Fingerprint,
                                            contentDescription = "Biometric unlock",
                                            tint = if (biometricEnabled) ClearSpendColors.SoftIndigo else ClearSpendColors.BorderSand,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        else -> Text(
                                            key,
                                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = ClearSpendColors.NavyInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (enteredPin.length >= 4) {
                Button(
                    onClick = {
                        if (SecurityManager.verifyPin(enteredPin, pinHashRecord)) {
                            onUnlocked()
                        } else {
                            errorMessage = "Incorrect PIN. Try again."
                            enteredPin = ""
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo)
                ) { Text("Unlock") }
            }
        }
    }
}
