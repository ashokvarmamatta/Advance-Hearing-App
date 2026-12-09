package com.thivyanstudios.hark.presentation.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thivyanstudios.hark.R

/**
 * Edge-attached bottom bar: Listen, Captions, History (when a speech model is installed) and
 * Settings. The selected tab gets an accent pill behind its icon, not just a colour change.
 */
@Composable
fun BottomNavBar(
    currentRoute: HarkRoute,
    onNavigate: (HarkRoute) -> Unit,
    hapticFeedbackEnabled: Boolean,
    isModelAvailable: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().height(72.dp).selectableGroup(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Tab(R.drawable.ic_hk_ear, R.string.nav_stream, currentRoute == HarkRoute.Home, hapticFeedbackEnabled) { onNavigate(HarkRoute.Home) }
            if (isModelAvailable) {
                Tab(R.drawable.ic_hk_captions, R.string.nav_transcribe, currentRoute == HarkRoute.Transcribe, hapticFeedbackEnabled) { onNavigate(HarkRoute.Transcribe) }
                Tab(R.drawable.ic_hk_history, R.string.nav_history, currentRoute == HarkRoute.History, hapticFeedbackEnabled) { onNavigate(HarkRoute.History) }
            }
            Tab(R.drawable.ic_hk_settings, R.string.nav_settings, currentRoute == HarkRoute.Settings, hapticFeedbackEnabled) { onNavigate(HarkRoute.Settings) }
        }
    }
}

@Composable
private fun RowScope.Tab(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    selected: Boolean,
    haptics: Boolean,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val tint by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, label = "tint",
    )
    val text by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, label = "text",
    )
    val pill by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.7f), label = "pill")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            // A tab: TalkBack says "Settings, tab, 2 of 4, selected".
            .selectable(selected = selected, role = Role.Tab) {
                if (haptics && !selected) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .width(56.dp)
                    .height(30.dp)
                    .graphicsLayer { scaleX = 0.6f + 0.4f * pill; alpha = pill }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
            Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(label),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = text,
        )
    }
}
