package com.thivyanstudios.hark.presentation.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/**
 * The app's one dialog: brand surface, large title, plain body, and two full-width-weight
 * buttons (the main action filled, or filled red when [destructive]).
 */
@Composable
fun HarkDialog(
    title: String,
    body: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    val haptics = LocalHapticsEnabled.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
            Column(Modifier.padding(24.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(12.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DialogButton(dismissText, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f)) {
                        if (haptics) haptic.performHapticFeedback(HapticFeedbackType.Reject)
                        onDismiss()
                    }
                    val fill = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    val on = if (destructive) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
                    DialogButton(confirmText, fill, on, Modifier.weight(1f)) {
                        if (haptics) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onConfirm()
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogButton(text: String, fill: Color, on: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = fill, modifier = modifier.heightIn(min = 52.dp)) {
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.padding(vertical = 15.dp)) {
            Spacer(Modifier.width(4.dp))
            Text(text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = on)
            Spacer(Modifier.width(4.dp))
        }
    }
}
