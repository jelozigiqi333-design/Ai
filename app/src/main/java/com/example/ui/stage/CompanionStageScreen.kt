package com.example.ui.stage

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CharacterPersona
import com.example.model.UserProfile
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeonViolet
import com.example.viewmodel.CompanionStageMode
import kotlin.math.sin

@Composable
fun CompanionStageScreen(
    profile: UserProfile,
    stageMode: CompanionStageMode,
    isMuted: Boolean,
    voiceLevel: Float,
    liveTranscript: String,
    streamingReply: String?,
    aiError: String?,
    onOpenDrawer: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCharacterPicker: () -> Unit,
    onOpenVision: () -> Unit,
    onMicClick: () -> Unit,
    onOpenChat: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSleep: () -> Unit,
    onStopAll: () -> Unit,
    onDismissError: () -> Unit,
    onDismissCaption: () -> Unit
) {
    val character = CharacterPersona.fromId(profile.selectedCharacterId)
    val accent = character.accentColor

    val infiniteTransition = rememberInfiniteTransition(label = "stage_anim")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar_float"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_pulse"
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val avatarAlpha by animateFloatAsState(
        targetValue = if (stageMode == CompanionStageMode.SLEEPING) 0.52f else 1f,
        label = "sleep_alpha"
    )

    val activeGlowColor = when (stageMode) {
        CompanionStageMode.LISTENING -> ElectricCyan
        CompanionStageMode.THINKING -> NeonViolet
        CompanionStageMode.SPEAKING -> EmeraldPulse
        CompanionStageMode.SLEEPING -> Color.White.copy(alpha = 0.18f)
        CompanionStageMode.IDLE -> accent
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Cyber studio backdrop
        Image(
            painter = painterResource(id = R.drawable.img_cyber_studio_bg),
            contentDescription = stringResource(id = R.string.cd_studio_backdrop),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Subtle atmospheric vignette for legible HUD controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DeepMidnight.copy(alpha = 0.65f),
                            Color.Transparent,
                            Color.Transparent,
                            DeepMidnight.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        // Optional Edge Glow aura
        if (profile.edgeGlowEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = if (stageMode == CompanionStageMode.IDLE) 4.dp.toPx() else 7.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            activeGlowColor.copy(alpha = 0.55f),
                            NeonViolet.copy(alpha = 0.35f),
                            activeGlowColor.copy(alpha = 0.6f)
                        )
                    ),
                    topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                    size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    style = Stroke(width = strokeWidth)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top HUD Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassCircleButton(
                    icon = Icons.Default.Menu,
                    contentDescription = stringResource(id = R.string.cd_open_drawer),
                    borderColor = accent.copy(alpha = 0.5f),
                    testTag = "drawer_menu_button",
                    onClick = onOpenDrawer
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (profile.cameraPillEnabled) {
                        Surface(
                            shape = CircleShape,
                            color = DeepMidnight.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, activeGlowColor.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(activeGlowColor)
                                )
                                Text(
                                    text = character.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeGlowColor
                                )
                                WaveformBars(
                                    isActive = stageMode == CompanionStageMode.LISTENING ||
                                        stageMode == CompanionStageMode.SPEAKING ||
                                        stageMode == CompanionStageMode.THINKING,
                                    level = voiceLevel,
                                    phase = wavePhase,
                                    color = activeGlowColor
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    Text(
                        text = profile.companionName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(id = R.string.companion_tagline),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.copy(alpha = 0.9f),
                        maxLines = 1
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassCircleButton(
                        icon = Icons.Outlined.Person,
                        contentDescription = stringResource(id = R.string.cd_open_profile),
                        borderColor = accent.copy(alpha = 0.5f),
                        testTag = "top_profile_button",
                        onClick = onOpenProfile
                    )
                    GlassCircleButton(
                        icon = Icons.Outlined.Groups,
                        contentDescription = stringResource(id = R.string.cd_choose_character),
                        borderColor = NeonViolet.copy(alpha = 0.65f),
                        testTag = "choose_character_button",
                        onClick = onOpenCharacterPicker
                    )
                }
            }

            // Center Stage: Avatar + Floating Speech / Error Caption
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                val avatarHeight = (maxHeight * 0.84f).coerceIn(240.dp, 490.dp)

                // Soft aura glow behind character
                Box(
                    modifier = Modifier
                        .size(avatarHeight * 0.55f)
                        .align(Alignment.Center)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    activeGlowColor.copy(alpha = if (stageMode == CompanionStageMode.IDLE) 0.16f else 0.34f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )

                Image(
                    painter = painterResource(id = character.portraitRes),
                    contentDescription = stringResource(id = R.string.cd_companion_avatar),
                    modifier = Modifier
                        .height(avatarHeight)
                        .offset(y = if (stageMode == CompanionStageMode.SLEEPING) 4.dp else floatOffset.dp)
                        .alpha(avatarAlpha)
                        .clickable { onOpenCharacterPicker() },
                    contentScale = ContentScale.Fit
                )

                // Error banner (real Firebase AI error propagation)
                androidx.compose.animation.AnimatedVisibility(
                    visible = !aiError.isNullOrBlank(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CoralAlert.copy(alpha = 0.92f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = aiError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onDismissError,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss error",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Live caption / AI reply bubble
                val captionText = when {
                    !streamingReply.isNullOrBlank() -> streamingReply
                    stageMode == CompanionStageMode.LISTENING && liveTranscript.isNotBlank() ->
                        "“$liveTranscript”"
                    stageMode == CompanionStageMode.THINKING -> "${character.displayName} is thinking..."
                    else -> null
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = !captionText.isNullOrBlank(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DeepMidnight.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, activeGlowColor.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = captionText.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                maxLines = 5,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (stageMode != CompanionStageMode.THINKING && stageMode != CompanionStageMode.LISTENING) {
                                IconButton(
                                    onClick = onDismissCaption,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Hide caption",
                                        tint = Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Mode Pills: MUTE, SLEEP, STOP
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModePillButton(
                    label = if (isMuted) "MUTED" else "MUTE",
                    isActive = isMuted,
                    activeColor = AmberGlow,
                    testTag = "mute_pill_button",
                    onClick = onToggleMute
                )
                ModePillButton(
                    label = if (stageMode == CompanionStageMode.SLEEPING) "WAKE" else "SLEEP",
                    isActive = stageMode == CompanionStageMode.SLEEPING,
                    activeColor = NeonViolet,
                    testTag = "sleep_pill_button",
                    onClick = onToggleSleep
                )
                ModePillButton(
                    label = "STOP",
                    isActive = stageMode == CompanionStageMode.LISTENING ||
                        stageMode == CompanionStageMode.THINKING ||
                        stageMode == CompanionStageMode.SPEAKING,
                    activeColor = CoralAlert,
                    testTag = "stop_pill_button",
                    onClick = onStopAll
                )
            }

            // Primary Bottom Action Dock: Camera Vision | Glowing Mic | Chat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(
                    icon = Icons.Default.CameraAlt,
                    contentDescription = stringResource(id = R.string.cd_camera_vision),
                    borderColor = ElectricCyan.copy(alpha = 0.65f),
                    sizeDp = 56,
                    testTag = "camera_vision_button",
                    onClick = onOpenVision
                )

                // Large Glowing Mic Button
                val micScale = if (stageMode == CompanionStageMode.LISTENING) pulseScale else 1f
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(84.dp)
                        .scale(micScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    activeGlowColor.copy(alpha = 0.35f),
                                    CyberSurface.copy(alpha = 0.92f)
                                )
                            )
                        )
                        .border(
                            width = 2.5.dp,
                            brush = Brush.linearGradient(
                                listOf(activeGlowColor, NeonViolet)
                            ),
                            shape = CircleShape
                        )
                        .clickable { onMicClick() }
                        .minimumInteractiveComponentSize()
                        .testTag("mic_action_button")
                ) {
                    Icon(
                        imageVector = when (stageMode) {
                            CompanionStageMode.LISTENING -> Icons.Default.GraphicEq
                            CompanionStageMode.SPEAKING -> Icons.Default.Stop
                            CompanionStageMode.SLEEPING -> Icons.Default.Bedtime
                            else -> Icons.Default.Mic
                        },
                        contentDescription = stringResource(id = R.string.cd_voice_mic),
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }

                GlassCircleButton(
                    icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.Chat,
                    contentDescription = stringResource(id = R.string.cd_open_chat),
                    borderColor = ElectricCyan.copy(alpha = 0.65f),
                    sizeDp = 56,
                    testTag = "open_chat_button",
                    onClick = onOpenChat
                )
            }

            val statusLabel = when (stageMode) {
                CompanionStageMode.LISTENING -> "Listening"
                CompanionStageMode.THINKING -> "Thinking"
                CompanionStageMode.SPEAKING -> "Speaking"
                CompanionStageMode.SLEEPING -> "Sleeping • Tap mic to wake"
                CompanionStageMode.IDLE -> "Tap mic to speak"
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 14.dp)
            )
        }
    }
}

@Composable
private fun GlassCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    borderColor: Color,
    sizeDp: Int = 48,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = DeepMidnight.copy(alpha = 0.68f),
        border = BorderStroke(1.2.dp, borderColor),
        modifier = Modifier
            .size(sizeDp.dp)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size((sizeDp * 0.46f).dp)
            )
        }
    }
}

@Composable
private fun ModePillButton(
    label: String,
    isActive: Boolean,
    activeColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isActive) activeColor.copy(alpha = 0.24f) else DeepMidnight.copy(alpha = 0.68f),
        border = BorderStroke(
            1.dp,
            if (isActive) activeColor else Color.White.copy(alpha = 0.28f)
        ),
        modifier = Modifier
            .height(48.dp)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isActive) activeColor else Color.White.copy(alpha = 0.88f)
            )
        }
    }
}

@Composable
private fun WaveformBars(
    isActive: Boolean,
    level: Float,
    phase: Float,
    color: Color
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(14.dp)
    ) {
        for (i in 0 until 5) {
            val factor = if (isActive) {
                (0.35f + 0.65f * kotlin.math.abs(sin(phase + i * 0.9f)) * level).coerceIn(0.25f, 1f)
            } else {
                0.28f
            }
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((14f * factor).dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
