package com.thivyanstudios.hark.presentation.settings

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import android.annotation.SuppressLint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thivyanstudios.hark.R
import com.thivyanstudios.hark.presentation.theme.HarkText
import com.thivyanstudios.hark.presentation.theme.SquishyBox
import com.thivyanstudios.hark.presentation.settings.SettingsViewModel
import com.thivyanstudios.hark.core.Constants

import java.util.Locale

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState.Ready,
    actions: SettingsActions,
) {
    val haptic = LocalHapticFeedback.current
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var modelToDelete by remember { mutableStateOf<com.thivyanstudios.hark.data.whisper.WhisperModel?>(null) }

    if (showDeleteDialog && modelToDelete != null) {
        com.thivyanstudios.hark.presentation.theme.HarkDialog(
            title = stringResource(R.string.model_delete_title),
            body = stringResource(R.string.model_delete_message, modelToDelete!!.name),
            confirmText = stringResource(R.string.delete),
            dismissText = stringResource(R.string.cancel),
            onConfirm = {
                actions.deleteModel(modelToDelete!!.id)
                showDeleteDialog = false
            },
            onDismiss = { showDeleteDialog = false },
            destructive = true,
        )
    }

    if (showPrivacyDialog) {
        com.thivyanstudios.hark.presentation.theme.HarkDialog(
            title = stringResource(R.string.privacy_policy_title),
            body = stringResource(R.string.privacy_policy_content),
            confirmText = stringResource(R.string.accept),
            dismissText = stringResource(R.string.cancel),
            onConfirm = {
                actions.generateAndShareLog()
                showPrivacyDialog = false
            },
            onDismiss = { showPrivacyDialog = false },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        HarkText(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 20.dp, bottom = 20.dp, start = 4.dp),
        )

        val auto = stringResource(R.string.settings_automatic)
        fun labelOf(options: List<com.thivyanstudios.hark.audio.AudioDeviceOption>, id: Int) =
            options.firstOrNull { it.id == id }?.label ?: auto

        // Devices: one row each, opening the list in place.
        SettingsGroup(title = stringResource(R.string.settings_group_audio_devices)) {
            ExpandRow(
                icon = R.drawable.ic_hk_mic,
                title = stringResource(R.string.settings_microphone_picker),
                value = labelOf(uiState.inputDeviceOptions, uiState.selectedInputDeviceId),
            ) {
                DevicePicker(uiState.inputDeviceOptions, uiState.selectedInputDeviceId, uiState.hapticFeedbackEnabled, actions::setInputDeviceId)
            }
            RowDivider()
            ExpandRow(
                icon = R.drawable.ic_hk_headphones,
                title = stringResource(R.string.settings_output_picker),
                value = labelOf(uiState.outputDeviceOptions, uiState.selectedOutputDeviceId),
            ) {
                DevicePicker(uiState.outputDeviceOptions, uiState.selectedOutputDeviceId, uiState.hapticFeedbackEnabled, actions::setOutputDeviceId)
                HarkText(
                    text = stringResource(R.string.settings_automatic_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            HarkText(
                text = stringResource(R.string.settings_audio_devices_tip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        }

        // Captions
        SettingsGroup(title = stringResource(R.string.settings_group_whisper)) {
            SettingsSwitchRow(
                text = stringResource(R.string.settings_show_transcription),
                checked = uiState.showTranscription,
                onCheckedChange = actions::setShowTranscription,
                hapticFeedbackEnabled = uiState.hapticFeedbackEnabled,
            )
            RowDivider()
            ExpandRow(
                icon = R.drawable.ic_hk_captions,
                title = stringResource(R.string.settings_transcription_models),
                value = uiState.availableModels.firstOrNull { it.id == uiState.selectedModelId && it.id in uiState.downloadedModelIds }?.name
                    ?: stringResource(R.string.settings_model_none),
                startExpanded = uiState.downloadedModelIds.isEmpty(),
            ) {
                uiState.availableModels.forEach { model ->
                    WhisperModelItem(
                        model = model,
                        isSelected = uiState.selectedModelId == model.id,
                        isDownloaded = uiState.downloadedModelIds.contains(model.id),
                        downloadProgress = uiState.downloadProgress[model.id],
                        onSelect = { actions.setSelectedModel(model.id) },
                        onDownload = { actions.downloadModel(model.id) },
                        onDelete = {
                            modelToDelete = model
                            showDeleteDialog = true
                        },
                        hapticFeedbackEnabled = uiState.hapticFeedbackEnabled
                    )
                }
            }
            if (uiState.downloadedModelIds.isNotEmpty()) {
                RowDivider()
                ExpandRow(
                    icon = R.drawable.ic_hk_tune,
                    title = stringResource(R.string.settings_caption_options),
                    value = null,
                ) {
                    CaptionOptions(uiState, actions)
                }
            }
        }

        // App
        SettingsGroup(title = stringResource(R.string.settings_group_experience)) {
            SettingsSwitchRow(
                text = stringResource(R.string.settings_haptic_feedback),
                checked = uiState.hapticFeedbackEnabled,
                onCheckedChange = actions::setHapticFeedbackEnabled,
                hapticFeedbackEnabled = uiState.hapticFeedbackEnabled
            )
            RowDivider()
            SettingsSwitchRow(
                text = stringResource(R.string.settings_keep_screen_on),
                checked = uiState.keepScreenOn,
                onCheckedChange = actions::setKeepScreenOn,
                hapticFeedbackEnabled = uiState.hapticFeedbackEnabled
            )
            RowDivider()
            SettingsSwitchRow(
                text = stringResource(R.string.settings_allow_background),
                checked = uiState.allowBackground,
                onCheckedChange = actions::setAllowBackground,
                hapticFeedbackEnabled = uiState.hapticFeedbackEnabled
            )
        }

        // Advanced
        SettingsGroup(title = stringResource(R.string.settings_group_connectivity)) {
            ExpandRow(
                icon = R.drawable.ic_hk_bluetooth,
                title = stringResource(R.string.settings_group_connectivity),
                value = stringResource(R.string.settings_advanced_summary),
            ) {
                SettingsSwitchRow(
                    text = stringResource(R.string.settings_disable_hearing_aid_priority),
                    checked = uiState.disableHearingAidPriority,
                    onCheckedChange = actions::setDisableHearingAidPriority,
                    hapticFeedbackEnabled = uiState.hapticFeedbackEnabled
                )
                SettingsSwitchRow(
                    text = stringResource(R.string.settings_bypass_bluetooth_checks),
                    checked = uiState.bypassBluetoothChecks,
                    onCheckedChange = actions::setBypassBluetoothChecks,
                    hapticFeedbackEnabled = uiState.hapticFeedbackEnabled,
                    enabled = uiState.isDeveloperOptionsEnabled
                )
            }
        }

        Surface(
            onClick = {
                if (uiState.hapticFeedbackEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showPrivacyDialog = true
            },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                Icon(painterResource(R.drawable.ic_hk_export), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                HarkText(
                    text = stringResource(R.string.settings_generate_log),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        HarkText(
            text = uiState.versionName,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 28.dp),
        )
    }
}

/** A row that names a setting and its current value, and opens its choices in place. */
@Composable
private fun ExpandRow(
    @androidx.annotation.DrawableRes icon: Int,
    title: String,
    value: String?,
    startExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(startExpanded) }
    val turn by androidx.compose.animation.core.animateFloatAsState(if (open) 90f else 0f, label = "chevron")
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(onClickLabel = title) { open = !open }
                .padding(vertical = 10.dp),
        ) {
            Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                HarkText(text = title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                if (value != null) {
                    HarkText(text = value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            Icon(
                painterResource(R.drawable.ic_hk_chevron), null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = turn },
            )
        }
        androidx.compose.animation.AnimatedVisibility(visible = open) {
            Column(Modifier.padding(bottom = 8.dp)) { content() }
        }
    }
}

@Composable
private fun RowDivider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

/** Caption tuning, shown once a speech model is installed. */
@Composable
private fun CaptionOptions(uiState: SettingsUiState.Ready, actions: SettingsActions) {
    val haptic = LocalHapticFeedback.current
    SettingsSwitchRow(
        text = stringResource(R.string.settings_transcript_mode),
        checked = uiState.transcriptModeEnabled,
        onCheckedChange = actions::setTranscriptModeEnabled,
        hapticFeedbackEnabled = uiState.hapticFeedbackEnabled
    )
    var fontSize by remember(uiState.transcriptionFontSize) { mutableFloatStateOf(uiState.transcriptionFontSize) }
    OptionSlider(
        title = stringResource(R.string.settings_font_size),
        value = stringResource(R.string.settings_font_size_value, fontSize.toInt()),
        v = fontSize, range = 14f..48f, steps = 17,
        onChange = { fontSize = it },
        onDone = {
            actions.setTranscriptionFontSize(fontSize)
            if (uiState.hapticFeedbackEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        },
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HarkText(text = stringResource(R.string.settings_model_language), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        var expanded by remember { mutableStateOf(false) }
        val languages = listOf("en" to "English", "auto" to "Auto-Detect")
        Box {
            com.thivyanstudios.hark.presentation.theme.HarkTextButton(onClick = { expanded = true }) {
                HarkText(
                    text = languages.find { it.first == uiState.whisperLanguage }?.second ?: "English",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                languages.forEach { (code, name) ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        onClick = {
                            actions.setWhisperLanguage(code)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
    SettingsSwitchRow(
        text = stringResource(R.string.settings_translate_to_english),
        checked = uiState.whisperTranslate,
        onCheckedChange = actions::setWhisperTranslate,
        hapticFeedbackEnabled = uiState.hapticFeedbackEnabled,
        enabled = uiState.whisperLanguage != "en"
    )
    var silence by remember(uiState.silenceThreshold) { mutableFloatStateOf(uiState.silenceThreshold) }
    OptionSlider(
        title = stringResource(R.string.settings_silence_threshold),
        value = stringResource(R.string.sensitivity_format, (silence * 1000).toInt()),
        v = silence, range = 0.0001f..0.02f, steps = 0,
        onChange = { silence = it }, // haptic:ok haptic is in onDone (once per release), not per frame
        onDone = {
            actions.setSilenceThreshold(silence)
            if (uiState.hapticFeedbackEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        },
    )
    OptionSlider(
        title = stringResource(R.string.settings_cpu_threads),
        value = "${uiState.whisperThreads}",
        v = uiState.whisperThreads.toFloat(), range = 1f..8f, steps = 6,
        onChange = { actions.setWhisperThreads(it.toInt()) },
        onDone = { if (uiState.hapticFeedbackEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
    )
}

@Composable
private fun OptionSlider(
    title: String,
    value: String,
    v: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        HarkText(text = title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        HarkText(text = value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
    Slider(
        value = v.coerceIn(range), onValueChange = onChange, valueRange = range, steps = steps, onValueChangeFinished = onDone,
        colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.outline,
        ),
    )
}

@Composable
fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.padding(bottom = 22.dp)) {
        HarkText(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                content()
            }
        }
    }
}

private fun formatOneDecimal(value: Float): String {
    return String.format(Locale.US, "%.1f", value)
}

/**
 * A radio-style list to pick an audio device. Always shows "Automatic" (id = AUTO) first,
 * then each connected device. The currently-selected id is highlighted.
 */
@Composable
private fun DevicePicker(
    options: List<com.thivyanstudios.hark.audio.AudioDeviceOption>,
    selectedId: Int,
    haptic: Boolean,
    onSelect: (Int) -> Unit
) {
    val hf = LocalHapticFeedback.current
    val auto = com.thivyanstudios.hark.audio.AudioDeviceOption(
        com.thivyanstudios.hark.audio.AudioDeviceOption.AUTO, stringResource(R.string.settings_automatic)
    )
    val rows = listOf(auto) + options
    // A radio group: TalkBack reads each row as "<device>, radio button, 2 of 4, selected".
    Column(modifier = Modifier.fillMaxWidth().selectableGroup()) {
        rows.forEach { opt ->
            val selected = opt.id == selectedId || (opt.id == com.thivyanstudios.hark.audio.AudioDeviceOption.AUTO && selectedId <= 0)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(selected = selected, role = Role.RadioButton) {
                        if (haptic) hf.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSelect(opt.id)
                    }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selected, onClick = null, // the row is the control
                    colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary),
                )
                Spacer(modifier = Modifier.width(4.dp))
                HarkText(
                    text = opt.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Settings destination: wires [SettingsViewModel] to the stateless [SettingsScreen]. */
@Composable
fun SettingsRoute(viewModel: SettingsViewModel = org.koin.compose.viewmodel.koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when (val s = state) {
        SettingsUiState.Loading -> androidx.compose.foundation.layout.Box(Modifier.fillMaxSize())
        is SettingsUiState.Ready -> SettingsScreen(uiState = s, actions = viewModel)
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, heightDp = 1800)
@Composable
private fun SettingsScreenPreview() {
    com.thivyanstudios.hark.presentation.theme.HarkTheme(darkTheme = true) {
        SettingsScreen(
            uiState = SettingsUiState.Ready(
                versionName = "Version 1.4.0 (Preview)",
                availableModels = listOf(
                    com.thivyanstudios.hark.data.whisper.WhisperModel("ggml-base-q8_0", "Base (Standard)", R.string.model_desc_base, "", 77_000_000L),
                    com.thivyanstudios.hark.data.whisper.WhisperModel("ggml-tiny.en-q8_0", "Tiny (Fastest)", R.string.model_desc_tiny_en, "", 31_000_000L),
                ),
                downloadedModelIds = setOf("ggml-base-q8_0"),
                downloadProgress = mapOf("ggml-tiny.en-q8_0" to 0.4f),
            ),
            actions = SettingsActions.None,
        )
    }
}
