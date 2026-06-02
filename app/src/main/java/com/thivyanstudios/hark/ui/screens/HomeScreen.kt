package com.thivyanstudios.hark.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thivyanstudios.hark.R
import com.thivyanstudios.hark.audio.model.LatencyClass
import com.thivyanstudios.hark.audio.model.OutputRoute
import com.thivyanstudios.hark.ui.theme.HarkText
import com.thivyanstudios.hark.ui.theme.SquishyBox
import com.thivyanstudios.hark.util.Constants
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    isStreaming: Boolean,
    onStreamButtonClick: () -> Unit,
    hapticFeedbackEnabled: Boolean,
    isModelAvailable: Boolean,
    currentOutput: OutputRoute = OutputRoute.NONE,
    boostGainDb: Float = 0f,
    earBalance: Float = 0f,
    noiseSuppressionLevel: Float = 0f,
    dynamicsLevel: Float = 0f,
    extraLoudness: Float = 0f,
    onBoostChange: (Float) -> Unit = {},
    onEarBalanceChange: (Float) -> Unit = {},
    onNoiseSuppressionChange: (Float) -> Unit = {},
    onDynamicsChange: (Float) -> Unit = {},
    onExtraLoudnessChange: (Float) -> Unit = {}
) {
    var isButtonEnabled by remember { mutableStateOf(true) }
    
    val infiniteTransition = rememberInfiniteTransition(label = "PulseTransition")
    
    // Base pulse animation
    val basePulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ), label = "BasePulseScale"
    )
    
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ), label = "PulseAlpha"
    )

    val buttonColor by animateColorAsState(
        targetValue = if (isStreaming) Color(0xFF4CAF50) else Color(0xFFF44336),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "ButtonColor"
    )

    LaunchedEffect(isStreaming) {
        isButtonEnabled = true
    }

    LaunchedEffect(isButtonEnabled) {
        if (!isButtonEnabled) {
            delay(5000L)
            isButtonEnabled = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Status Text at the Top
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HarkText(
                text = if (isStreaming) "STREAMING" else "READY",
                style = MaterialTheme.typography.labelLarge.copy(
                    letterSpacing = 4.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isStreaming) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            HarkText(
                text = if (isStreaming) "Tap to stop" else "Tap the mic to start",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            )

            // Output route + honest latency indicator (live / marginal / laggy)
            if (currentOutput.isConnected) {
                Spacer(modifier = Modifier.height(16.dp))
                OutputRouteBadge(route = currentOutput)
            }
        }

        // Center Mic Button Area + Boost / Ear controls below it
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Box(
            contentAlignment = Alignment.Center
        ) {
            // Pulsing Rings (Only visible when streaming)
            if (isStreaming) {
                repeat(3) { index ->
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .graphicsLayer {
                                // Steady pulse without jittery audio reaction
                                val finalScale = basePulseScale + (index * 0.15f)
                                scaleX = finalScale
                                scaleY = finalScale
                                alpha = pulseAlpha / (index + 1)
                            }
                            .background(buttonColor.copy(alpha = 0.4f), CircleShape)
                            .border(1.dp, buttonColor, CircleShape)
                    )
                }
            }

            // The Main Button
            SquishyBox(
                onClick = {
                    if (isButtonEnabled) {
                        isButtonEnabled = false
                        onStreamButtonClick()
                    }
                },
                modifier = Modifier.size(140.dp),
                backgroundColor = buttonColor,
                enabled = isButtonEnabled,
                hapticFeedbackEnabled = hapticFeedbackEnabled
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = if (isStreaming) {
                            painterResource(id = R.drawable.ic_mic_on)
                        } else {
                            painterResource(id = R.drawable.ic_mic_off)
                        },
                        contentDescription = stringResource(R.string.cd_stream_button),
                        modifier = Modifier.size(72.dp)
                    )
                }
            }
        }

            Spacer(modifier = Modifier.height(36.dp))
            BoostControls(
                boostGainDb = boostGainDb,
                earBalance = earBalance,
                noiseSuppressionLevel = noiseSuppressionLevel,
                dynamicsLevel = dynamicsLevel,
                extraLoudness = extraLoudness,
                onBoostChange = onBoostChange,
                onEarBalanceChange = onEarBalanceChange,
                onNoiseSuppressionChange = onNoiseSuppressionChange,
                onDynamicsChange = onDynamicsChange,
                onExtraLoudnessChange = onExtraLoudnessChange
            )
        }
        
        // Activity Chip at the bottom - Simplified to be less "flickery"
        val navigationBarsPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        
        if (isStreaming && isModelAvailable) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 120.dp + navigationBarsPadding)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(
                            Color(0xFF4CAF50),
                            CircleShape
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Whisper is running",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}

/**
 * Shows the active output device, its approximate round-trip latency, and a colour-coded
 * dot indicating how "live" the path is. Classic Bluetooth (A2DP) is flagged as laggy,
 * since 150–300 ms makes real-time monitoring unusable (see docs/research/05).
 */
@Composable
private fun OutputRouteBadge(route: OutputRoute) {
    val dotColor = when (route.latencyClass) {
        LatencyClass.LIVE -> Color(0xFF4CAF50)      // green
        LatencyClass.MARGINAL -> Color(0xFFFFB300)  // amber
        LatencyClass.LAGGY -> Color(0xFFF44336)     // red
        LatencyClass.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusWord = when (route.latencyClass) {
        LatencyClass.LIVE -> "Live"
        LatencyClass.MARGINAL -> "Slight lag"
        LatencyClass.LAGGY -> "Laggy"
        LatencyClass.NONE -> ""
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier
                .background(
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    RoundedCornerShape(20.dp)
                )
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(dotColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${route.label}  •  ${route.approxLatencyMs}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
            )
        }
        if (route.latencyClass == LatencyClass.LAGGY) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Bluetooth (A2DP) adds noticeable delay — use wired/USB for true live audio.",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFF44336).copy(alpha = 0.9f),
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        } else if (statusWord.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = statusWord,
                style = MaterialTheme.typography.labelSmall,
                color = dotColor.copy(alpha = 0.9f)
            )
        }
    }
}

/**
 * Live audio controls under the mic: a "Boost" (max-volume) slider and a Left–Right
 * ear-balance slider. Both update immediately via DataStore -> service -> native engine.
 */
@Composable
private fun BoostControls(
    boostGainDb: Float,
    earBalance: Float,
    noiseSuppressionLevel: Float,
    dynamicsLevel: Float,
    extraLoudness: Float,
    onBoostChange: (Float) -> Unit,
    onEarBalanceChange: (Float) -> Unit,
    onNoiseSuppressionChange: (Float) -> Unit,
    onDynamicsChange: (Float) -> Unit,
    onExtraLoudnessChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HarkText(
                text = "🔊 Boost",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            HarkText(
                text = if (boostGainDb >= Constants.Preferences.MAX_BOOST_GAIN) "MAX"
                       else "+${boostGainDb.roundToInt()} dB",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            )
        }
        Slider(
            value = boostGainDb.coerceIn(
                Constants.Preferences.MIN_BOOST_GAIN,
                Constants.Preferences.MAX_BOOST_GAIN
            ),
            onValueChange = onBoostChange,
            valueRange = Constants.Preferences.MIN_BOOST_GAIN..Constants.Preferences.MAX_BOOST_GAIN
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "◀ Left",
                style = MaterialTheme.typography.labelMedium,
                color = if (earBalance < -0.02f) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Ear balance",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Right ▶",
                style = MaterialTheme.typography.labelMedium,
                color = if (earBalance > 0.02f) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = earBalance.coerceIn(-1f, 1f),
            onValueChange = onEarBalanceChange,
            valueRange = -1f..1f
        )

        Spacer(modifier = Modifier.height(8.dp))
        LabeledPercentSlider(
            label = "🛡 Noise suppression",
            value = noiseSuppressionLevel,
            onValueChange = onNoiseSuppressionChange
        )

        Spacer(modifier = Modifier.height(8.dp))
        LabeledPercentSlider(
            label = "📈 Dynamic compression",
            value = dynamicsLevel,
            onValueChange = onDynamicsChange
        )

        Spacer(modifier = Modifier.height(8.dp))
        LabeledPercentSlider(
            label = "🔥 Extra loudness",
            value = extraLoudness,
            onValueChange = onExtraLoudnessChange
        )
    }
}

@Composable
private fun LabeledPercentSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        HarkText(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        )
        HarkText(
            text = "${(value.coerceIn(0f, 1f) * 100f).roundToInt()}%",
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        )
    }
    Slider(
        value = value.coerceIn(0f, 1f),
        onValueChange = onValueChange,
        valueRange = 0f..1f
    )
}
