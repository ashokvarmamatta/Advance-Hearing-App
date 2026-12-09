package com.thivyanstudios.hark.presentation.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thivyanstudios.hark.R
import com.thivyanstudios.hark.audio.AudioDeviceOption
import com.thivyanstudios.hark.audio.model.LatencyClass
import com.thivyanstudios.hark.audio.model.OutputRoute
import com.thivyanstudios.hark.core.Constants
import com.thivyanstudios.hark.domain.model.AudioMeter
import com.thivyanstudios.hark.presentation.theme.Coral
import com.thivyanstudios.hark.presentation.theme.HarkTheme
import com.thivyanstudios.hark.presentation.theme.LiveGreen
import com.thivyanstudios.hark.presentation.theme.SlightLagAmber
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Everything Home can ask for. The ViewModel implements it; previews pass [HomeActions.None]. */
interface HomeActions {
    fun onToggleListening() {}
    fun onLoudnessChange(db: Float) {}
    fun onScene(scene: SoundScene) {}
    fun onSelectInput(id: Int) {}
    fun onSelectOutput(id: Int) {}
    fun onMicGainChange(db: Float) {}
    fun onEarBalanceChange(v: Float) {}
    fun onNoiseChange(v: Float) {}
    fun onDynamicsChange(v: Float) {}
    fun onOwnVoiceChange(v: Float) {}
    fun onExtraLoudnessChange(v: Float) {}
    fun onFocusChange(v: Float) {}
    fun onDeviceVolumeChange(v: Float) {}
    fun onReset() {}
    fun onToggleRecording() {}
    fun onExport() {}

    object None : HomeActions
}

private const val DIAL_START = 135f   // degrees, 0 = 3 o'clock, clockwise
private const val DIAL_SWEEP = 270f   // the open quarter sits at the bottom, holding the value

/**
 * Home, "the Dial": one round control leads. The centre starts and stops listening; the ring is
 * loudness. Everything else is one tap away: devices (the route row), scenes, and the full
 * Fine-tune sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState.Ready,
    meter: () -> AudioMeter,
    actions: HomeActions,
) {
    var showDevices by remember { mutableStateOf(false) }
    var showFineTune by remember { mutableStateOf(false) }
    val scene = SoundScene.of(state.noiseSuppressionLevel, state.dynamicsLevel, state.ownVoiceLevel, state.proximityFocus)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopRow(isStreaming = state.isStreaming, route = state.currentOutput)

        Spacer(Modifier.height(20.dp))
        LoudnessDial(
            loudnessDb = state.boostGainDb,
            isStreaming = state.isStreaming,
            meter = meter,
            haptics = state.hapticFeedbackEnabled,
            onLoudnessChange = actions::onLoudnessChange,
            onToggle = actions::onToggleListening,
            modifier = Modifier.widthIn(max = 330.dp).fillMaxWidth(0.86f),
        )
        Text(
            text = stringResource(R.string.home_dial_hint),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.isStreaming && state.isWhisperActive) {
            Spacer(Modifier.height(10.dp))
            SignalPill(text = stringResource(R.string.home_whisper_running), dot = LiveGreen)
        }

        Spacer(Modifier.height(22.dp))
        RouteRow(state = state, onClick = { showDevices = true })
        if (state.isStreaming && state.currentOutput.latencyClass == LatencyClass.LAGGY) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.home_bluetooth_lag_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(22.dp))
        SceneRow(selected = scene, haptics = state.hapticFeedbackEnabled, onScene = actions::onScene)

        Spacer(Modifier.height(18.dp))
        ActionRow(
            isStreaming = state.isStreaming,
            isRecording = state.isRecording,
            haptics = state.hapticFeedbackEnabled,
            onRecord = actions::onToggleRecording,
            onExport = actions::onExport,
            onFineTune = { showFineTune = true },
        )
        Spacer(Modifier.height(28.dp))
    }

    if (showDevices) {
        ModalBottomSheet(
            onDismissRequest = { showDevices = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) { DevicesSheet(state = state, actions = actions) }
    }
    if (showFineTune) {
        ModalBottomSheet(
            onDismissRequest = { showFineTune = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) { FineTuneSheet(state = state, meter = meter, actions = actions) }
    }
}

// ─── top ────────────────────────────────────────────────────────────────────────────────────

@Composable
private fun TopRow(isStreaming: Boolean, route: OutputRoute) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.3.sp),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        val (label, dot) = when {
            !isStreaming -> stringResource(R.string.home_status_idle) to MaterialTheme.colorScheme.outline
            route.latencyClass == LatencyClass.LAGGY -> stringResource(R.string.home_status_live_laggy) to Coral
            route.latencyClass == LatencyClass.MARGINAL -> stringResource(R.string.home_status_live_lag) to SlightLagAmber
            else -> stringResource(R.string.home_status_live) to LiveGreen
        }
        SignalPill(
            text = if (isStreaming && route.isConnected) "$label · ${route.approxLatencyMs}" else label,
            dot = dot,
        )
    }
}

@Composable
private fun SignalPill(text: String, dot: Color) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).background(dot, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ─── the dial ───────────────────────────────────────────────────────────────────────────────

/**
 * Concentric by construction: the ring and the centre button share one Box and one centre.
 * The ring is a 270-degree gauge open at the bottom; the value sits in that opening.
 * Dragging anywhere on the ring sets loudness; a tick of haptics every 3 dB.
 * While listening, a soft halo behind the arc swells with the live sound level.
 */
@Composable
private fun LoudnessDial(
    loudnessDb: Float,
    isStreaming: Boolean,
    meter: () -> AudioMeter,
    haptics: Boolean,
    onLoudnessChange: (Float) -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val min = Constants.Preferences.MIN_BOOST_GAIN
    val max = Constants.Preferences.MAX_BOOST_GAIN
    var dragDb by remember { mutableStateOf<Float?>(null) }
    val shownDb = (dragDb ?: loudnessDb).coerceIn(min, max)
    val fraction by animateFloatAsState(
        targetValue = (shownDb - min) / (max - min),
        animationSpec = if (dragDb != null) tween(0) else spring(stiffness = 300f),
        label = "dial",
    )
    val haptic = LocalHapticFeedback.current
    val latestChange by rememberUpdatedState(onLoudnessChange)
    val density = LocalDensity.current
    val track = MaterialTheme.colorScheme.outline
    val accent = MaterialTheme.colorScheme.primary
    val knob = MaterialTheme.colorScheme.onBackground
    val loudnessLabel = stringResource(R.string.cd_loudness_dial)
    val valueText = stringResource(R.string.home_dial_value, shownDb.roundToInt())

    BoxWithConstraints(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        val sizePx = with(density) { maxWidth.toPx() }
        val stroke = with(density) { 16.dp.toPx() }
        val knobR = with(density) { 13.dp.toPx() }
        val radius = sizePx / 2f - knobR - with(density) { 4.dp.toPx() }

        // Ring: drawn and dragged. The centre button sits on top and takes its own taps.
        Box(
            Modifier
                .fillMaxSize()
                .semantics {
                    contentDescription = loudnessLabel
                    stateDescription = valueText
                    progressBarRangeInfo = ProgressBarRangeInfo(shownDb, min..max, steps = (max - min).toInt() - 1)
                    setProgress { v -> latestChange(v.coerceIn(min, max)); true }
                }
                .pointerInput(radius) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    fun dbAt(p: Offset): Float {
                        val deg = (atan2(p.y - c.y, p.x - c.x) * 180f / PI.toFloat() + 360f) % 360f
                        var rel = (deg - DIAL_START + 360f) % 360f
                        if (rel > DIAL_SWEEP) rel = if (rel < DIAL_SWEEP + 45f) DIAL_SWEEP else 0f
                        return (min + (rel / DIAL_SWEEP) * (max - min)).roundToInt().toFloat()
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        val d = hypot(down.position.x - c.x, down.position.y - c.y)
                        if (d < radius - 44.dp.toPx() || d > radius + 36.dp.toPx()) return@awaitEachGesture
                        var last = dragDb ?: loudnessDb
                        fun update(p: Offset) {
                            var v = dbAt(p)
                            // No jumping across the opening: from near one end you cannot leap to the other.
                            if (kotlin.math.abs(v - last) > (max - min) * 0.5f) v = last
                            if (v != last) {
                                if (haptics && (v.toInt() / 3 != last.toInt() / 3)) {
                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                }
                                last = v
                                dragDb = v
                                latestChange(v)
                            }
                        }
                        down.consume()
                        update(down.position)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) break
                            update(change.position)
                            change.consume()
                        }
                        dragDb = null
                    }
                },
        ) {
            if (isStreaming) LevelHalo(meter = meter, fraction = fraction, radius = radius, stroke = stroke, color = accent)
            Canvas(Modifier.fillMaxSize()) {
                val tl = Offset(center.x - radius, center.y - radius)
                val sz = Size(radius * 2, radius * 2)
                drawArc(track, DIAL_START, DIAL_SWEEP, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
                if (fraction > 0.001f) {
                    drawArc(accent, DIAL_START, DIAL_SWEEP * fraction, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                val a = (DIAL_START + DIAL_SWEEP * fraction) * (PI.toFloat() / 180f)
                val k = Offset(center.x + radius * cos(a), center.y + radius * sin(a))
                drawCircle(knob, knobR, k)
                drawCircle(accent, knobR * 0.38f, k)
            }
        }

        // Centre button: same centre as the ring, 60 % of its diameter.
        CentreButton(
            isStreaming = isStreaming,
            haptics = haptics,
            onToggle = onToggle,
            modifier = Modifier.size(with(density) { (radius * 2f * 0.6f).toDp() }),
        )

        // Value in the opening at the bottom of the ring.
        Text(
            text = valueText,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.offset(y = with(density) { (radius * 0.86f).toDp() }),
        )
    }
}

/** Reads the meter here only, so the 20-per-second level updates redraw this layer alone. */
@Composable
private fun LevelHalo(meter: () -> AudioMeter, fraction: Float, radius: Float, stroke: Float, color: Color) {
    val level by animateFloatAsState(sqrt((meter().level * 6f).coerceIn(0f, 1f)), tween(90), label = "halo")
    Canvas(Modifier.fillMaxSize()) {
        val w = stroke + stroke * 1.6f * level
        val tl = Offset(center.x - radius, center.y - radius)
        drawArc(
            color.copy(alpha = 0.10f + 0.22f * level), DIAL_START, DIAL_SWEEP * fraction.coerceAtLeast(0.02f),
            false, tl, Size(radius * 2, radius * 2), style = Stroke(w, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun CentreButton(isStreaming: Boolean, haptics: Boolean, onToggle: () -> Unit, modifier: Modifier) {
    // Guard against double taps while the audio streams open or close (they take up to a few
    // hundred ms; a second tap used to queue a stop right behind the start).
    var enabled by remember { mutableStateOf(true) }
    LaunchedEffect(isStreaming) { enabled = true }
    LaunchedEffect(enabled) { if (!enabled) { delay(5000L); enabled = true } }

    val haptic = LocalHapticFeedback.current
    val container by animateColorAsState(
        if (isStreaming) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary, label = "c",
    )
    val content by animateColorAsState(
        if (isStreaming) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary, label = "t",
    )
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = 0.5f), label = "s")
    val label = stringResource(if (isStreaming) R.string.cd_stop_listening else R.string.cd_start_listening)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .clip(CircleShape)
            .background(container)
            .then(if (isStreaming) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
            .semantics(mergeDescendants = true) { contentDescription = label; role = Role.Button }
            .pointerInput(enabled) {
                awaitEachGesture {
                    awaitFirstDown()
                    pressed = true
                    val up = waitForUpOrCancellation()
                    pressed = false
                    if (up != null && enabled) {
                        up.consume()
                        if (haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        enabled = false
                        onToggle()
                    }
                }
            },
    ) {
        AnimatedContent(
            targetState = isStreaming,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            label = "centre",
        ) { live ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(if (live) R.drawable.ic_hk_ear else R.drawable.ic_hk_mic),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(40.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(if (live) R.string.home_dial_listening else R.string.home_dial_tap_to_listen),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = content,
                )
                if (live) {
                    Text(
                        text = stringResource(R.string.home_dial_tap_to_stop),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

// ─── route, scenes, actions ─────────────────────────────────────────────────────────────────

@DrawableRes
private fun outputIcon(label: String): Int = when {
    label.contains("speaker", ignoreCase = true) || label.contains("earpiece", ignoreCase = true) -> R.drawable.ic_hk_speaker
    label.contains("bluetooth", ignoreCase = true) -> R.drawable.ic_hk_bluetooth
    else -> R.drawable.ic_hk_headphones
}

@Composable
private fun RouteRow(state: HomeUiState.Ready, onClick: () -> Unit) {
    val auto = stringResource(R.string.home_automatic)
    val input = state.inputDeviceOptions.firstOrNull { it.id == state.selectedInputDeviceId }?.label ?: auto
    val output = when {
        state.isStreaming && state.currentOutput.isConnected -> state.currentOutput.label
        else -> state.outputDeviceOptions.firstOrNull { it.id == state.selectedOutputDeviceId }?.label ?: auto
    }
    val description = stringResource(R.string.cd_sound_devices, input, output)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RouteEnd(R.drawable.ic_hk_mic, input, Modifier.weight(1f))
            Icon(
                painterResource(R.drawable.ic_hk_chevron), null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp).size(16.dp),
            )
            RouteEnd(outputIcon(output), output, Modifier.weight(1f))
        }
    }
}

@Composable
private fun RouteEnd(@DrawableRes icon: Int, text: String, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SceneRow(selected: SoundScene?, haptics: Boolean, onScene: (SoundScene) -> Unit) {
    val haptic = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.home_scenes),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SoundScene.entries.forEach { s ->
                val on = s == selected
                val bg by animateColorAsState(
                    if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, label = "scene",
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .selectable(selected = on, role = Role.RadioButton) {
                            if (haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onScene(s)
                        },
                ) {
                    Text(
                        stringResource(s.label),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium),
                        color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
        if (selected == null) {
            Text(
                stringResource(R.string.home_scene_custom),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp),
            )
        }
    }
}

@Composable
private fun ActionRow(
    isStreaming: Boolean,
    isRecording: Boolean,
    haptics: Boolean,
    onRecord: () -> Unit,
    onExport: () -> Unit,
    onFineTune: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ActionPill(
            icon = if (isRecording) R.drawable.ic_hk_stop else R.drawable.ic_hk_record,
            text = stringResource(if (isRecording) R.string.home_stop_recording else R.string.home_record),
            tint = Coral,
            enabled = isStreaming || isRecording,
            haptics = haptics,
            onClick = onRecord,
            modifier = Modifier.weight(1f),
        )
        ActionPill(R.drawable.ic_hk_export, stringResource(R.string.home_export), MaterialTheme.colorScheme.primary, true, haptics, onExport, Modifier.weight(1f))
        ActionPill(R.drawable.ic_hk_tune, stringResource(R.string.home_audio_controls), MaterialTheme.colorScheme.primary, true, haptics, onFineTune, Modifier.weight(1f))
    }
}

@Composable
private fun ActionPill(
    @DrawableRes icon: Int,
    text: String,
    tint: Color,
    enabled: Boolean,
    haptics: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            if (haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.heightIn(min = 64.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 10.dp).alpha(if (enabled) 1f else 0.45f),
        ) {
            Icon(painterResource(icon), null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

// ─── sheets ─────────────────────────────────────────────────────────────────────────────────

@Composable
private fun SheetTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 12.dp),
    )
}

@Composable
private fun DevicesSheet(state: HomeUiState.Ready, actions: HomeActions) {
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
    ) {
        SheetTitle(stringResource(R.string.home_sound_routing))
        DeviceGroup(R.drawable.ic_hk_mic, stringResource(R.string.home_routing_microphone), state.inputDeviceOptions, state.selectedInputDeviceId, state.hapticFeedbackEnabled, actions::onSelectInput)
        Spacer(Modifier.height(16.dp))
        DeviceGroup(R.drawable.ic_hk_headphones, stringResource(R.string.home_routing_output), state.outputDeviceOptions, state.selectedOutputDeviceId, state.hapticFeedbackEnabled, actions::onSelectOutput)
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.home_routing_tip),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DeviceGroup(
    @DrawableRes icon: Int,
    title: String,
    options: List<AudioDeviceOption>,
    selectedId: Int,
    haptics: Boolean,
    onSelect: (Int) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
        Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
    val rows = listOf(AudioDeviceOption(AudioDeviceOption.AUTO, stringResource(R.string.home_automatic))) + options
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .selectableGroup(),
    ) {
        rows.forEach { opt ->
            val selected = opt.id == selectedId || (opt.id == AudioDeviceOption.AUTO && selectedId <= 0)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .selectable(selected = selected, role = Role.RadioButton) {
                        if (haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSelect(opt.id)
                    }
                    .padding(horizontal = 12.dp),
            ) {
                RadioButton(
                    selected = selected, onClick = null,
                    colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary),
                )
                Spacer(Modifier.width(12.dp))
                Text(opt.label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
    if (options.isEmpty()) {
        Text(
            stringResource(R.string.home_no_extra_devices),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun FineTuneSheet(state: HomeUiState.Ready, meter: () -> AudioMeter, actions: HomeActions) {
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
    ) {
        SheetTitle(stringResource(R.string.home_audio_controls))
        if (state.isStreaming) {
            LiveMeters(meter = meter, boostGainDb = state.boostGainDb, extraLoudness = state.extraLoudness)
            Spacer(Modifier.height(16.dp))
        }
        // Local copy keeps the drag smooth; re-seeds when the hardware buttons change it.
        var deviceVol by remember(state.deviceVolume) { mutableFloatStateOf(state.deviceVolume) }
        TuneSlider(stringResource(R.string.home_device_volume), pct(deviceVol), deviceVol, 0f..1f) {
            deviceVol = it; actions.onDeviceVolumeChange(it)
        }
        TuneSlider(
            stringResource(R.string.home_boost), stringResource(R.string.home_dial_value, state.boostGainDb.roundToInt()),
            state.boostGainDb, Constants.Preferences.MIN_BOOST_GAIN..Constants.Preferences.MAX_BOOST_GAIN, actions::onLoudnessChange,
        )
        TuneSlider(
            stringResource(R.string.home_microphone),
            stringResource(R.string.home_mic_gain_value, if (state.micInputGain >= 0f) "+" else "", state.micInputGain.roundToInt()),
            state.micInputGain, -20f..50f, actions::onMicGainChange,
        )
        TuneSlider(stringResource(R.string.home_noise), pct(state.noiseSuppressionLevel), state.noiseSuppressionLevel, 0f..1f, actions::onNoiseChange)
        TuneSlider(stringResource(R.string.home_dynamics), pct(state.dynamicsLevel), state.dynamicsLevel, 0f..1f, actions::onDynamicsChange)
        TuneSlider(stringResource(R.string.home_own_voice), pct(state.ownVoiceLevel), state.ownVoiceLevel, 0f..1f, actions::onOwnVoiceChange)
        TuneSlider(stringResource(R.string.home_extra_loudness), pct(state.extraLoudness), state.extraLoudness, 0f..1f, actions::onExtraLoudnessChange)
        EndsSlider(
            stringResource(R.string.home_ear_balance), stringResource(R.string.home_balance_left), stringResource(R.string.home_balance_right),
            state.earBalance, -1f..1f, actions::onEarBalanceChange,
        )
        EndsSlider(
            stringResource(R.string.home_mic_focus), stringResource(R.string.home_focus_near), stringResource(R.string.home_focus_far),
            state.proximityFocus, 0f..1f, actions::onFocusChange,
        )
        Spacer(Modifier.height(12.dp))
        Surface(
            onClick = actions::onReset,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                Icon(painterResource(R.drawable.ic_hk_reset), null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.home_reset_controls), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun pct(v: Float) = stringResource(R.string.home_percent, (v.coerceIn(0f, 1f) * 100f).roundToInt())

@Composable
private fun sliderColors() = SliderDefaults.colors(
    thumbColor = MaterialTheme.colorScheme.primary,
    activeTrackColor = MaterialTheme.colorScheme.primary,
    inactiveTrackColor = MaterialTheme.colorScheme.outline,
)

@Composable
private fun TuneSlider(label: String, value: String, v: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.primary)
    }
    Slider(value = v.coerceIn(range), onValueChange = onChange, valueRange = range, colors = sliderColors())
}

@Composable
private fun EndsSlider(label: String, start: String, end: String, v: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 10.dp))
    Slider(value = v.coerceIn(range), onValueChange = onChange, valueRange = range, colors = sliderColors())
    Row(Modifier.fillMaxWidth()) {
        Text(start, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(end, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * The two live waveforms (mic in, sound out). The meter is read inside this composable, so its
 * 20 updates a second redraw only this part.
 */
@Composable
private fun LiveMeters(meter: () -> AudioMeter, boostGainDb: Float, extraLoudness: Float) {
    val m = meter()
    var colorBySound by remember { mutableStateOf(false) }
    // hue: tonal (music/voice, low ZCR) -> green/cyan; broadband noise -> red.
    val soundColor = Color.hsv(((1f - m.hue.coerceIn(0f, 1f)) * 150f), 0.7f, 0.95f)
    val inColor = if (colorBySound) soundColor else MaterialTheme.colorScheme.primary
    val outColor = if (colorBySound) soundColor else MaterialTheme.colorScheme.onSurfaceVariant
    Text(stringResource(R.string.home_meter_mic_input), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    WaveMeter(level = m.level, modifier = Modifier.fillMaxWidth().height(40.dp), barColor = inColor)
    Spacer(Modifier.height(8.dp))
    // Output = mic level (already includes mic gain) x Loudness + Extra loudness.
    val gain = Math.pow(10.0, ((boostGainDb + extraLoudness * 6f) / 20.0)).toFloat()
    Text(stringResource(R.string.home_meter_to_speaker), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    WaveMeter(level = (m.level * gain).coerceIn(0f, 1f), modifier = Modifier.fillMaxWidth().height(40.dp), barColor = outColor)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clickable(role = Role.Switch) { colorBySound = !colorBySound },
    ) {
        Text(stringResource(R.string.home_colour_by_sound), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Switch(
            checked = colorBySound, onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary, checkedThumbColor = MaterialTheme.colorScheme.onPrimary),
        )
    }
}

/** Scrolling bar meter of the level. Frame-paced, so it never recomposes the screen. */
@Composable
private fun WaveMeter(level: Float, modifier: Modifier = Modifier, barColor: Color) {
    val barCount = 64
    val history = remember { FloatArray(barCount) }
    val head = remember { intArrayOf(0) }
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { tick = it } }
    val latest by rememberUpdatedState(level)
    Canvas(modifier) {
        tick // read so the draw re-runs each frame
        history[head[0]] = latest.coerceIn(0f, 1f)
        head[0] = (head[0] + 1) % barCount
        val bw = size.width / barCount
        val mid = size.height / 2f
        for (i in 0 until barCount) {
            val v = sqrt((history[(head[0] + i) % barCount] * 6f).coerceIn(0f, 1f))
            val h = (v * size.height).coerceAtLeast(2f)
            drawRoundRect(
                color = barColor.copy(alpha = 0.35f + 0.65f * v),
                topLeft = Offset(i * bw + bw * 0.2f, mid - h / 2f),
                size = Size(bw * 0.6f, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(bw * 0.3f),
            )
        }
    }
}

// ─── route + previews ───────────────────────────────────────────────────────────────────────

/** Home destination: wires [HomeViewModel] to the stateless [HomeScreen]. */
@Composable
fun HomeRoute(viewModel: HomeViewModel = org.koin.compose.viewmodel.koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val meter by viewModel.meter.collectAsStateWithLifecycle()
    val noOutput = stringResource(R.string.connect_hearing_system_first)
    val needsMic = stringResource(R.string.permissions_required)
    val toggle = com.thivyanstudios.hark.presentation.common.rememberMicPermissionGate(
        onGranted = { viewModel.toggleStreaming(noOutput) },
        onDenied = { viewModel.showMessage(needsMic) },
    )
    val actions = remember(viewModel, toggle) { viewModel.actions(toggle) }
    when (val s = state) {
        HomeUiState.Loading -> Box(Modifier.fillMaxSize())
        is HomeUiState.Ready -> HomeScreen(state = s, meter = { meter }, actions = actions)
    }
}

private val previewDevices = listOf(AudioDeviceOption(11, "Phone mic (bottom)"), AudioDeviceOption(12, "Phone mic (back)"))

@Preview(name = "Home, dark", showBackground = true, backgroundColor = 0xFF0B1016, widthDp = 360, heightDp = 800)
@Composable
private fun HomeIdleDarkPreview() {
    HarkTheme(darkTheme = true) {
        HomeScreen(HomeUiState.Ready(boostGainDb = 12f, noiseSuppressionLevel = 0.75f, dynamicsLevel = 0.6f, ownVoiceLevel = 0.5f, inputDeviceOptions = previewDevices), { AudioMeter() }, HomeActions.None)
    }
}

@Preview(name = "Home, listening, light", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun HomeListeningLightPreview() {
    HarkTheme(darkTheme = false) {
        HomeScreen(
            HomeUiState.Ready(isStreaming = true, isWhisperActive = true, boostGainDb = 16f, noiseSuppressionLevel = 0.5f, dynamicsLevel = 0.7f, ownVoiceLevel = 0.8f, proximityFocus = 0.85f),
            { AudioMeter(level = 0.12f, hue = 0.3f) },
            HomeActions.None,
        )
    }
}
