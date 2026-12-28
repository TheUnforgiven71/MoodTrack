package com.moodtrack.app.ui.components.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodtrack.app.R

private const val PIN_LENGTH = 4

@Composable
fun PinLockOverlay(
    hapticsEnabled: Boolean,
    verifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    var entered by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.pin_unlock_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.pin_unlock_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            PinDotsRow(filledCount = entered.length, isError = showError)

            if (showError) {
                Text(
                    text = stringResource(R.string.pin_error_wrong),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }

            PinNumericPad(
                hapticsEnabled = hapticsEnabled,
                onDigit = { digit ->
                    if (entered.length < PIN_LENGTH) {
                        showError = false
                        val next = entered + digit
                        entered = next
                        if (next.length == PIN_LENGTH) {
                            if (verifyPin(next)) {
                                onUnlocked()
                            } else {
                                showError = true
                                entered = ""
                            }
                        }
                    }
                },
                onBackspace = {
                    if (entered.isNotEmpty()) {
                        showError = false
                        entered = entered.dropLast(1)
                    }
                }
            )
        }
    }
}

enum class PinDialogMode {
    SETUP,
    VERIFY_TO_DISABLE
}

@Composable
fun PinCodeDialog(
    mode: PinDialogMode,
    hapticsEnabled: Boolean,
    verifyPin: (String) -> Boolean,
    onPinCreated: (String) -> Unit,
    onVerifiedDisable: () -> Unit,
    onDismiss: () -> Unit
) {
    var firstEntry by remember { mutableStateOf("") }
    var entered by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    val titleRes = when {
        mode == PinDialogMode.VERIFY_TO_DISABLE -> R.string.pin_verify_title
        firstEntry.isEmpty() -> R.string.pin_setup_title
        else -> R.string.pin_confirm_title
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PinDotsRow(filledCount = entered.length, isError = errorRes != null)
                if (errorRes != null) {
                    Text(
                        text = stringResource(errorRes!!),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
                PinNumericPad(
                    hapticsEnabled = hapticsEnabled,
                    onDigit = { digit ->
                        if (entered.length < PIN_LENGTH) {
                            errorRes = null
                            val next = entered + digit
                            entered = next
                            if (next.length == PIN_LENGTH) {
                                if (mode == PinDialogMode.VERIFY_TO_DISABLE) {
                                    if (verifyPin(next)) {
                                        onVerifiedDisable()
                                    } else {
                                        errorRes = R.string.pin_error_wrong
                                        entered = ""
                                    }
                                } else {
                                    if (firstEntry.isEmpty()) {
                                        firstEntry = next
                                        entered = ""
                                    } else if (firstEntry == next) {
                                        onPinCreated(next)
                                    } else {
                                        errorRes = R.string.pin_error_mismatch
                                        firstEntry = ""
                                        entered = ""
                                    }
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (entered.isNotEmpty()) {
                            errorRes = null
                            entered = entered.dropLast(1)
                        }
                    }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Composable
private fun PinDotsRow(
    filledCount: Int,
    isError: Boolean
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(PIN_LENGTH) { idx ->
            val filled = idx < filledCount
            val dotColor = when {
                isError -> MaterialTheme.colorScheme.error
                filled -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (filled || isError) dotColor else dotColor.copy(alpha = 0.25f))
            )
        }
    }
}

@Composable
private fun PinNumericPad(
    hapticsEnabled: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "DEL")
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { key ->
                    when (key) {
                        "" -> Spacer(modifier = Modifier.size(64.dp))
                        "DEL" -> Surface(
                            onClick = {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onBackspace()
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .size(64.dp)
                                .testTag("pin_key_backspace")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = stringResource(R.string.pin_backspace_desc),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        else -> Surface(
                            onClick = {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDigit(key)
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .size(64.dp)
                                .testTag("pin_key_$key")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
