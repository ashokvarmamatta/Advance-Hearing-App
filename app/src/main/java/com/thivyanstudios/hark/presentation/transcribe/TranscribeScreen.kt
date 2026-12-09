package com.thivyanstudios.hark.presentation.transcribe

import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.thivyanstudios.hark.domain.model.CaptionStatus
import androidx.compose.material.icons.filled.Save
import com.thivyanstudios.hark.presentation.theme.HarkTextButton
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thivyanstudios.hark.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thivyanstudios.hark.presentation.common.shareText
import com.thivyanstudios.hark.domain.model.SoundEvent
import com.thivyanstudios.hark.presentation.theme.HarkFloatingActionButton
import com.thivyanstudios.hark.presentation.theme.HarkText

@Composable
fun TranscribeScreen(
    isStreaming: Boolean,
    transcription: String,
    activeSoundEvents: List<SoundEvent>,
    onSaveTranscription: () -> Unit,
    onDiscardTranscription: () -> Unit,
    onShareTranscription: (String) -> Unit,
    fontSize: Float = 22f,
    captionStatus: CaptionStatus = CaptionStatus.Off,
) {
    var confirmDiscard by remember { mutableStateOf(false) }
    if (confirmDiscard) {
        com.thivyanstudios.hark.presentation.theme.HarkDialog(
            title = stringResource(R.string.transcribe_discard_title),
            body = stringResource(R.string.transcribe_discard_body),
            confirmText = stringResource(R.string.transcribe_discard_confirm),
            dismissText = stringResource(R.string.cancel),
            onConfirm = { confirmDiscard = false; onDiscardTranscription() },
            onDismiss = { confirmDiscard = false },
            destructive = true,
        )
    }
    val scrollState = rememberScrollState()
    val clipboardManager = LocalClipboardManager.current
    var showCopyFeedback by remember { mutableStateOf(false) }

    // Automatically scroll to the bottom when new text arrives
    LaunchedEffect(transcription) {
        if (transcription.isNotEmpty()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Scaffold(
        topBar = {
            if (isStreaming) {
                TranscriptionHeader()
            }
        },
        floatingActionButton = {
            if (transcription.isNotEmpty()) {
                val navigationBarsPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                Column(
                    modifier = Modifier.padding(bottom = 16.dp), // the bar is edge-attached now
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnimatedVisibility(
                        visible = showCopyFeedback,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp),
                            tonalElevation = 4.dp
                        ) {
                            Text(
                                "Copied!",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    
                    // Two separate actions: Discard asks first; Save keeps the text in History.
                    // (One button used to do "save and clear" behind a delete icon.)
                    HarkFloatingActionButton(
                        onClick = { confirmDiscard = true },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.cd_discard_transcription))
                    }

                    HarkFloatingActionButton(
                        onClick = onSaveTranscription,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Icon(Icons.Default.Save, contentDescription = stringResource(R.string.cd_save_transcription))
                    }

                    HarkFloatingActionButton(
                        onClick = { onShareTranscription(transcription) },
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ) {
                        Icon(Icons.Default.Share, contentDescription = stringResource(R.string.cd_share_transcription))
                    }

                    HarkFloatingActionButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(transcription))
                            showCopyFeedback = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.cd_copy_text))
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (transcription.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val icon = Icons.Rounded.RecordVoiceOver
                    val title = when {
                        !isStreaming -> stringResource(R.string.transcribe_mic_off)
                        captionStatus == CaptionStatus.Missing -> stringResource(R.string.caption_status_missing)
                        captionStatus == CaptionStatus.Loading -> stringResource(R.string.caption_status_loading)
                        captionStatus == CaptionStatus.Failed -> stringResource(R.string.caption_status_failed)
                        else -> stringResource(R.string.transcribe_empty_text)
                    }
                    val subtitle = if (isStreaming) "Speak clearly to begin real-time transcription" else "Tap the mic on Stream to start"

                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    HarkText(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant, // full strength: faded text failed 4.5:1 contrast
                            textAlign = TextAlign.Center
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    HarkText(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant, // full strength: faded text failed 4.5:1 contrast
                            textAlign = TextAlign.Center
                        )
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                        .verticalScroll(scrollState)
                ) {
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    SelectionContainer {
                        Column {
                            Text(
                                text = transcription,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = fontSize.sp,
                                    lineHeight = (fontSize * 1.5).sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(180.dp)) // Leave room for navbar and FAB
                }
            }

            // Sound Event Applets at the bottom
            val navigationBarsPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(bottom = 16.dp, start = 16.dp, end = 80.dp)
            ) {
                AnimatedVisibility(
                    visible = activeSoundEvents.isNotEmpty(),
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        items(activeSoundEvents) { event ->
                            SoundEventChip(event)
                        }
                    }
                }
            }
            
            // Subtle gradient at the top to indicate more content/scroll
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(MaterialTheme.colorScheme.background, Color.Transparent)
                        )
                    )
            )
        }
    }

    if (showCopyFeedback) {
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(2000)
            showCopyFeedback = false
        }
    }
}

@Composable
fun TranscriptionHeader() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Static, calm indicator instead of a jumping bar
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), CircleShape)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Text(
                text = stringResource(R.string.transcribe_live_header),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun SoundEventChip(event: SoundEvent) {
    val (color, icon) = when (event.label) {
        "Music" -> Color(0xFFE91E63) to Icons.Default.MusicNote
        "Laughter" -> Color(0xFFFF9800) to Icons.Default.SentimentSatisfiedAlt
        "Applause" -> Color(0xFF4CAF50) to Icons.Default.ThumbUp
        "Doorbell" -> Color(0xFF2196F3) to Icons.Default.NotificationsActive
        "Dog Bark" -> Color(0xFF795548) to Icons.Default.Pets
        "Siren" -> Color(0xFFF44336) to Icons.Default.Warning
        else -> MaterialTheme.colorScheme.secondary to Icons.Default.SettingsVoice
    }

    Surface(
        color = Color.Transparent,
        shape = CircleShape,
        modifier = Modifier.border(1.dp, color.copy(alpha = 0.5f), CircleShape)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = event.label,
                color = color,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
            )
        }
    }
}

/** Transcribe destination: wires [TranscribeViewModel] to the stateless [TranscribeScreen]. */
@Composable
fun TranscribeRoute(viewModel: TranscribeViewModel = org.koin.compose.viewmodel.koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    when (val s = state) {
        TranscribeUiState.Loading -> androidx.compose.foundation.layout.Box(Modifier.fillMaxSize())
        is TranscribeUiState.Ready -> TranscribeScreen(
            isStreaming = s.isStreaming,
            transcription = s.transcription,
            activeSoundEvents = s.activeSoundEvents,
            onSaveTranscription = viewModel::save,
            onDiscardTranscription = viewModel::discard,
            onShareTranscription = { context.shareText(it) },
            fontSize = s.fontSize,
            captionStatus = s.captionStatus,
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
private fun TranscribeScreenPreview() {
    com.thivyanstudios.hark.presentation.theme.HarkTheme(dynamicColor = false) {
        TranscribeScreen(
            isStreaming = true,
            transcription = "Could you pass me the menu? I think we should order the soup first.",
            activeSoundEvents = listOf(SoundEvent("Music", 0L)),
            onSaveTranscription = {},
            onDiscardTranscription = {},
            onShareTranscription = {},
        )
    }
}
