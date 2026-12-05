package com.example.ui.workspaces

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.CharacterPersona
import com.example.model.ChatMessage
import com.example.model.GeminiModelOption
import com.example.model.UserProfile
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyberNavy
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeonViolet
import com.example.viewmodel.DataUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    userEmail: String?,
    onBack: () -> Unit,
    onSaveProfile: (String, String) -> Unit,
    onOpenCharacterPicker: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler { onBack() }
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var companionName by remember(profile.companionName) { mutableStateOf(profile.companionName) }
    val character = CharacterPersona.fromId(profile.selectedCharacterId)

    SettingsShell(title = "Profile", onBack = onBack) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CyberSurfaceElevated,
            border = BorderStroke(1.dp, character.accentColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenCharacterPicker() }
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = character.portraitRes),
                    contentDescription = character.displayName,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Active Character: ${character.displayName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = character.roleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = character.accentColor
                    )
                    Text(
                        text = "Tap to change persona",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!userEmail.isNullOrBlank()) {
            Text(
                text = "Signed in as $userEmail",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Your Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = companionName,
            onValueChange = { companionName = it },
            label = { Text("Companion Display Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { onSaveProfile(displayName, companionName) },
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = DeepMidnight
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("save_profile_button")
        ) {
            Text("Save Profile", fontWeight = FontWeight.Bold)
        }

        OutlinedButton(
            onClick = onSignOut,
            border = BorderStroke(1.dp, CoralAlert),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Sign Out", color = CoralAlert)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceEngineScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onSaveVoice: (Float, Float, Boolean) -> Unit,
    onTestVoice: (String, Float, Float) -> Unit
) {
    BackHandler { onBack() }
    val character = CharacterPersona.fromId(profile.selectedCharacterId)
    var pitch by remember(profile.voicePitch) { mutableFloatStateOf(profile.voicePitch.toFloat()) }
    var speed by remember(profile.voiceSpeed) { mutableFloatStateOf(profile.voiceSpeed.toFloat()) }
    var voiceEnabled by remember(profile.voiceEnabled) { mutableStateOf(profile.voiceEnabled) }

    SettingsShell(title = "Voice Engine", onBack = onBack) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CyberSurface,
            border = BorderStroke(1.dp, CyberOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Spoken AI Replies", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Speak Gemini responses aloud with Text-to-Speech",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = voiceEnabled,
                    onCheckedChange = {
                        voiceEnabled = it
                        onSaveVoice(pitch, speed, it)
                    }
                )
            }
        }

        Column {
            Text(
                text = "Voice Pitch: ${String.format("%.2fx", pitch)}",
                style = MaterialTheme.typography.titleMedium
            )
            Slider(
                value = pitch,
                onValueChange = { pitch = it },
                onValueChangeFinished = { onSaveVoice(pitch, speed, voiceEnabled) },
                valueRange = 0.6f..1.6f,
                colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
            )
        }

        Column {
            Text(
                text = "Speech Speed: ${String.format("%.2fx", speed)}",
                style = MaterialTheme.typography.titleMedium
            )
            Slider(
                value = speed,
                onValueChange = { speed = it },
                onValueChangeFinished = { onSaveVoice(pitch, speed, voiceEnabled) },
                valueRange = 0.6f..1.6f,
                colors = SliderDefaults.colors(thumbColor = NeonViolet, activeTrackColor = NeonViolet)
            )
        }

        Button(
            onClick = { onTestVoice(character.greeting, pitch, speed) },
            colors = ButtonDefaults.buttonColors(
                containerColor = character.accentColor,
                contentColor = DeepMidnight
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Test ${character.displayName}'s Voice", fontWeight = FontWeight.Bold)
        }

        OutlinedButton(
            onClick = {
                pitch = character.defaultPitch
                speed = character.defaultSpeed
                onSaveVoice(pitch, speed, voiceEnabled)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Reset to ${character.displayName} Defaults")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiModelScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onSelectModel: (GeminiModelOption) -> Unit
) {
    BackHandler { onBack() }
    SettingsShell(title = "AI Model", onBack = onBack) {
        Text(
            text = "All models run securely through Firebase AI Logic with App Check and automatic failover to Gemini 3.5 Flash-Lite.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        GeminiModelOption.entries.forEach { option ->
            val selected = option.modelId == profile.preferredModel
            Surface(
                onClick = { onSelectModel(option) },
                shape = RoundedCornerShape(18.dp),
                color = if (selected) CyberSurfaceElevated else CyberSurface,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) ElectricCyan else CyberOutline
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = option.modelId,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = option.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Selected model",
                            tint = ElectricCyan
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationHistoryScreen(
    messagesState: DataUiState<List<ChatMessage>>,
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
    onClearConversation: () -> Unit
) {
    BackHandler { onBack() }
    val messages = (messagesState as? DataUiState.Success)?.data.orEmpty()

    SettingsShell(title = "Conversation", onBack = onBack) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CyberSurface,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Synced Cloud History", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${messages.size} messages saved across voice, vision, and text chat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Button(
            onClick = onOpenChat,
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = DeepMidnight
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Open Live Chat", fontWeight = FontWeight.Bold)
        }

        OutlinedButton(
            onClick = onClearConversation,
            enabled = messages.isNotEmpty(),
            border = BorderStroke(1.dp, CoralAlert),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(Icons.Default.DeleteForever, contentDescription = null, tint = CoralAlert)
            Spacer(Modifier.width(8.dp))
            Text("Clear Conversation History", color = CoralAlert)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferencesScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onUpdateVisuals: (Boolean, Boolean) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val hasMic = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED
    val hasCam = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    SettingsShell(title = "Preferences", onBack = onBack) {
        ToggleRowCard(
            title = "Edge Glow",
            subtitle = "Animated reactive neon aura around the AI stage",
            checked = profile.edgeGlowEnabled,
            onCheckedChange = { onUpdateVisuals(it, profile.cameraPillEnabled) }
        )
        ToggleRowCard(
            title = "Companion Status Pill",
            subtitle = "Top live waveform pill showing persona status",
            checked = profile.cameraPillEnabled,
            onCheckedChange = { onUpdateVisuals(profile.edgeGlowEnabled, it) }
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CyberSurface,
            border = BorderStroke(1.dp, CyberOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Device Permissions", style = MaterialTheme.typography.titleMedium)
                PermissionStatusLine("Microphone (Voice Input)", hasMic)
                PermissionStatusLine("Camera (Vision Snap)", hasCam)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    profile: UserProfile,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    SettingsShell(title = "About", onBack = onBack) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_app_icon_fg),
                contentDescription = "Tohid AI emblem",
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(profile.companionName, style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Version 1.0 • Voice, Vision & Daily Companion",
                style = MaterialTheme.typography.bodySmall,
                color = ElectricCyan
            )
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CyberSurface,
            border = BorderStroke(1.dp, CyberOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Highlights", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "• Real-time voice recognition & persona-tuned speech\n" +
                        "• Multimodal camera & photo vision via Gemini\n" +
                        "• Switchable anime companions (Tohid, Arpita, Violet)\n" +
                        "• Cloud-synced chat history, Reminders, Mess Bazar & Loan Tracker",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ToggleRowCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CyberSurface,
        border = BorderStroke(1.dp, CyberOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun PermissionStatusLine(label: String, granted: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = if (granted) "Granted" else "Ask on use",
            style = MaterialTheme.typography.labelMedium,
            color = if (granted) EmeraldPulse else ElectricCyan
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsShell(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    Scaffold(
        containerColor = DeepMidnight,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberNavy),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text(title, style = MaterialTheme.typography.titleLarge) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            content()
        }
    }
}
