package com.hadash.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.hadash.data.model.LockMode

/**
 * A user action together with the gesture(s) that are allowed to start it.
 *
 * [onLongPress] is non-null only for [LockMode.LONG_PRESS]; a plain tap then
 * just explains what to do instead of firing the action.
 */
data class GuardedAction(
    val onTap: () -> Unit,
    val onLongPress: (() -> Unit)?,
    val requiresLongPress: Boolean,
)

/**
 * Wraps [onRun] in the protection the card asked for and renders whatever
 * dialog that needs. Also fires the haptic tick so every confirmed action
 * feels the same across the app.
 */
@Composable
fun rememberGuardedAction(
    lock: LockMode,
    pin: String,
    actionLabel: String,
    hapticsEnabled: Boolean,
    onHint: (String) -> Unit,
    onRun: () -> Unit,
): GuardedAction {
    val haptics = LocalHapticFeedback.current
    var showConfirm by remember { mutableStateOf(false) }
    var showPin by remember { mutableStateOf(false) }

    // A PIN lock without a configured PIN would lock the user out; ask instead.
    val effectiveLock = if (lock == LockMode.PIN && pin.isBlank()) LockMode.CONFIRM else lock

    val run: () -> Unit = {
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onRun()
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Potvrdit") },
            text = { Text("Opravdu provést „$actionLabel“?") },
            confirmButton = {
                TextButton(onClick = {
                    showConfirm = false
                    run()
                }) { Text("Provést") }
            },
            dismissButton = { TextButton(onClick = { showConfirm = false }) { Text("Zrušit") } },
        )
    }

    if (showPin) {
        PinDialog(
            expectedPin = pin,
            title = actionLabel,
            onDismiss = { showPin = false },
            onUnlocked = {
                showPin = false
                run()
            },
        )
    }

    return GuardedAction(
        onTap = {
            when (effectiveLock) {
                LockMode.NONE -> run()
                LockMode.CONFIRM -> showConfirm = true
                LockMode.PIN -> showPin = true
                LockMode.LONG_PRESS -> onHint("Podrž prst pro „$actionLabel“")
            }
        },
        onLongPress = if (effectiveLock == LockMode.LONG_PRESS) run else null,
        requiresLongPress = effectiveLock == LockMode.LONG_PRESS,
    )
}

/** Numeric PIN prompt used by locked cards and by the protected edit mode. */
@Composable
fun PinDialog(
    expectedPin: String,
    title: String,
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit,
) {
    var entered by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    fun submit() {
        if (entered == expectedPin) {
            onUnlocked()
        } else {
            wrong = true
            entered = ""
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("PIN") },
        text = {
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = entered,
                    onValueChange = {
                        entered = it.filter(Char::isDigit).take(12)
                        wrong = false
                    },
                    label = { Text("Zadej PIN") },
                    singleLine = true,
                    isError = wrong,
                    supportingText = if (wrong) {
                        { Text("Nesprávný PIN", color = MaterialTheme.colorScheme.error) }
                    } else {
                        null
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { submit() }, enabled = entered.isNotEmpty()) { Text("Odemknout") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Zrušit") } },
    )
}
