package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.GeminiCompanionService
import com.example.data.TohidRepository
import com.example.firebase.configureAppCheck
import com.example.model.UserProfile
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.chat.CameraVisionScreen
import com.example.ui.chat.ChatScreen
import com.example.ui.drawer.DrawerMenuContent
import com.example.ui.stage.ChooseCharacterSheet
import com.example.ui.stage.CompanionStageScreen
import com.example.ui.theme.TohidAiTheme
import com.example.ui.workspaces.AboutScreen
import com.example.ui.workspaces.AiModelScreen
import com.example.ui.workspaces.ConversationHistoryScreen
import com.example.ui.workspaces.LoanTrackerScreen
import com.example.ui.workspaces.MessBazarScreen
import com.example.ui.workspaces.PreferencesScreen
import com.example.ui.workspaces.ProfileScreen
import com.example.ui.workspaces.RemindersScreen
import com.example.ui.workspaces.VoiceEngineScreen
import com.example.viewmodel.CompanionStageMode
import com.example.viewmodel.CompanionViewModel
import com.example.viewmodel.DataUiState
import com.example.viewmodel.WorkspaceRoute
import com.example.voice.VoiceAssistantController
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)

        setContent {
            TohidAiTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedWorkspace(
                currentUserId = uid,
                userEmail = user.email,
                initialDisplayName = user.displayName ?: "Explorer"
            )
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    currentUserId: String,
    userEmail: String?,
    initialDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CompanionViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CompanionViewModel(
                    repository = TohidRepository(db),
                    aiService = GeminiCompanionService(),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    )

    val currentRoute by viewModel.currentRoute.collectAsStateWithLifecycle()
    val stageMode by viewModel.stageMode.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val voiceLevel by viewModel.voiceLevel.collectAsStateWithLifecycle()
    val liveTranscript by viewModel.liveTranscript.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val pendingVisionBitmap by viewModel.pendingVisionBitmap.collectAsStateWithLifecycle()
    val showCharacterSheet by viewModel.showCharacterSheet.collectAsStateWithLifecycle()

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val bazarState by viewModel.bazarState.collectAsStateWithLifecycle()
    val loansState by viewModel.loansState.collectAsStateWithLifecycle()

    val profile = (profileState as? DataUiState.Success)?.data
        ?: UserProfile(id = currentUserId, userId = currentUserId, displayName = initialDisplayName)

    lateinit var voiceController: VoiceAssistantController
    voiceController = remember(currentUserId) {
        VoiceAssistantController(
            context = context,
            onListeningStateChanged = { listening -> viewModel.onListeningChanged(listening) },
            onRmsChangedDb = { rms -> viewModel.onRmsChanged(rms) },
            onPartialTranscript = { partial -> viewModel.onPartialTranscript(partial) },
            onFinalTranscript = { finalText ->
                viewModel.sendPrompt(finalText) { reply, pitch, speed ->
                    voiceController.speak(reply, pitch, speed)
                }
            },
            onSpeechError = { err -> viewModel.onSpeechError(err) },
            onSpeakingStateChanged = { speaking -> viewModel.onSpeakingChanged(speaking) }
        )
    }

    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    // Audio Permission Launcher
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceController.startListening()
        } else {
            viewModel.onSpeechError("Microphone permission denied. You can still type in Chat.")
        }
    }

    val triggerVoiceInput = {
        when (stageMode) {
            CompanionStageMode.LISTENING -> voiceController.stopListening()
            CompanionStageMode.SPEAKING -> {
                voiceController.stopSpeaking()
                viewModel.stopAll { voiceController.stopSpeaking() }
            }
            else -> {
                if (ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    voiceController.startListening()
                } else {
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    // Camera Capture & Photo Picker
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCaptureUri
        if (success && uri != null) {
            val bmp = decodeBitmapFromUri(context, uri)
            if (bmp != null) {
                viewModel.setPendingVisionBitmap(bmp)
                if (currentRoute != WorkspaceRoute.CAMERA_VISION && currentRoute != WorkspaceRoute.CHAT) {
                    viewModel.navigateTo(WorkspaceRoute.CAMERA_VISION)
                }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createTempCaptureUri(context)
            pendingCaptureUri = uri
            takePictureLauncher.launch(uri)
        } else {
            viewModel.onSpeechError("Camera permission denied. Use Gallery to pick a photo.")
        }
    }

    val launchCamera = {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            val uri = createTempCaptureUri(context)
            pendingCaptureUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = decodeBitmapFromUri(context, uri)
            if (bmp != null) {
                viewModel.setPendingVisionBitmap(bmp)
                if (currentRoute != WorkspaceRoute.CAMERA_VISION && currentRoute != WorkspaceRoute.CHAT) {
                    viewModel.navigateTo(WorkspaceRoute.CAMERA_VISION)
                }
            }
        }
    }

    val launchPhotoPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val handleSignOut = {
        voiceController.stopSpeaking()
        voiceController.stopListening()
        signOutUser(credentialManager, scope)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentRoute == WorkspaceRoute.STAGE,
        drawerContent = {
            DrawerMenuContent(
                profile = profile,
                userEmail = userEmail,
                activeRoute = currentRoute,
                onSelectRoute = { route ->
                    scope.launch { drawerState.close() }
                    viewModel.navigateTo(route)
                },
                onSignOut = {
                    scope.launch { drawerState.close() }
                    handleSignOut()
                }
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (currentRoute) {
                WorkspaceRoute.STAGE -> {
                    CompanionStageScreen(
                        profile = profile,
                        stageMode = stageMode,
                        isMuted = isMuted,
                        voiceLevel = voiceLevel,
                        liveTranscript = liveTranscript,
                        streamingReply = streamingReply,
                        aiError = aiError,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onOpenProfile = { viewModel.navigateTo(WorkspaceRoute.PROFILE) },
                        onOpenCharacterPicker = { viewModel.setCharacterSheetVisible(true) },
                        onOpenVision = { viewModel.navigateTo(WorkspaceRoute.CAMERA_VISION) },
                        onMicClick = triggerVoiceInput,
                        onOpenChat = { viewModel.navigateTo(WorkspaceRoute.CHAT) },
                        onToggleMute = { viewModel.toggleMute { voiceController.stopSpeaking() } },
                        onToggleSleep = {
                            viewModel.toggleSleep {
                                voiceController.stopListening()
                                voiceController.stopSpeaking()
                            }
                        },
                        onStopAll = {
                            viewModel.stopAll {
                                voiceController.stopListening()
                                voiceController.stopSpeaking()
                            }
                        },
                        onDismissError = { viewModel.clearAiError() },
                        onDismissCaption = { viewModel.stopAll { } }
                    )
                }

                WorkspaceRoute.CAMERA_VISION -> {
                    CameraVisionScreen(
                        profile = profile,
                        pendingBitmap = pendingVisionBitmap,
                        onBack = { viewModel.navigateBackToStage() },
                        onTakePhotoClick = launchCamera,
                        onPickPhotoClick = launchPhotoPicker,
                        onAnalyzeAndOpenChat = { prompt, bmp ->
                            viewModel.navigateTo(WorkspaceRoute.CHAT)
                            viewModel.sendPrompt(prompt, bmp) { reply, pitch, speed ->
                                voiceController.speak(reply, pitch, speed)
                            }
                        }
                    )
                }

                WorkspaceRoute.CHAT -> {
                    ChatScreen(
                        profile = profile,
                        messagesState = messagesState,
                        stageMode = stageMode,
                        streamingReply = streamingReply,
                        aiError = aiError,
                        pendingVisionBitmap = pendingVisionBitmap,
                        onBack = { viewModel.navigateBackToStage() },
                        onSendPrompt = { prompt, bmp ->
                            viewModel.sendPrompt(prompt, bmp) { reply, pitch, speed ->
                                voiceController.speak(reply, pitch, speed)
                            }
                        },
                        onTakePhotoClick = launchCamera,
                        onPickPhotoClick = launchPhotoPicker,
                        onClearPendingBitmap = { viewModel.setPendingVisionBitmap(null) },
                        onMicClick = triggerVoiceInput,
                        onClearConversation = { viewModel.clearConversation() },
                        onDismissError = { viewModel.clearAiError() }
                    )
                }

                WorkspaceRoute.PROFILE -> {
                    ProfileScreen(
                        profile = profile,
                        userEmail = userEmail,
                        onBack = { viewModel.navigateBackToStage() },
                        onSaveProfile = { displayName, companionName ->
                            viewModel.updateProfileDetails(displayName, companionName)
                        },
                        onOpenCharacterPicker = { viewModel.setCharacterSheetVisible(true) },
                        onSignOut = handleSignOut
                    )
                }

                WorkspaceRoute.VOICE_ENGINE -> {
                    VoiceEngineScreen(
                        profile = profile,
                        onBack = { viewModel.navigateBackToStage() },
                        onSaveVoice = { pitch, speed, enabled ->
                            viewModel.updateVoiceSettings(pitch, speed, enabled)
                        },
                        onTestVoice = { text, pitch, speed ->
                            voiceController.speak(text, pitch, speed)
                        }
                    )
                }

                WorkspaceRoute.AI_MODEL -> {
                    AiModelScreen(
                        profile = profile,
                        onBack = { viewModel.navigateBackToStage() },
                        onSelectModel = { viewModel.selectModel(it) }
                    )
                }

                WorkspaceRoute.CONVERSATION -> {
                    ConversationHistoryScreen(
                        messagesState = messagesState,
                        onBack = { viewModel.navigateBackToStage() },
                        onOpenChat = { viewModel.navigateTo(WorkspaceRoute.CHAT) },
                        onClearConversation = { viewModel.clearConversation() }
                    )
                }

                WorkspaceRoute.PREFERENCES -> {
                    PreferencesScreen(
                        profile = profile,
                        onBack = { viewModel.navigateBackToStage() },
                        onUpdateVisuals = { glow, pill ->
                            viewModel.updateVisualPreferences(glow, pill)
                        }
                    )
                }

                WorkspaceRoute.REMINDERS -> {
                    RemindersScreen(
                        remindersState = remindersState,
                        onBack = { viewModel.navigateBackToStage() },
                        onAddReminder = { title, notes, due, priority ->
                            viewModel.addReminder(title, notes, due, priority)
                        },
                        onToggleReminder = { viewModel.toggleReminder(it) },
                        onDeleteReminder = { viewModel.deleteReminder(it) }
                    )
                }

                WorkspaceRoute.MESS_BAZAR -> {
                    MessBazarScreen(
                        bazarState = bazarState,
                        defaultBuyerName = profile.displayName,
                        onBack = { viewModel.navigateBackToStage() },
                        onAddItem = { name, qty, cost, buyer, cat ->
                            viewModel.addBazarItem(name, qty, cost, buyer, cat)
                        },
                        onDeleteItem = { viewModel.deleteBazarItem(it) },
                        onAskAiSummary = { summaryPrompt ->
                            viewModel.navigateTo(WorkspaceRoute.CHAT)
                            viewModel.sendPrompt(summaryPrompt, null) { reply, pitch, speed ->
                                voiceController.speak(reply, pitch, speed)
                            }
                        }
                    )
                }

                WorkspaceRoute.LOAN_TRACKER -> {
                    LoanTrackerScreen(
                        loansState = loansState,
                        onBack = { viewModel.navigateBackToStage() },
                        onAddLoan = { person, amount, dir, note ->
                            viewModel.addLoan(person, amount, dir, note)
                        },
                        onToggleSettled = { viewModel.toggleLoanSettled(it) },
                        onDeleteLoan = { viewModel.deleteLoan(it) }
                    )
                }

                WorkspaceRoute.ABOUT -> {
                    AboutScreen(
                        profile = profile,
                        onBack = { viewModel.navigateBackToStage() }
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
            )
        }
    }

    if (showCharacterSheet) {
        ChooseCharacterSheet(
            selectedCharacterId = profile.selectedCharacterId,
            onSelectCharacter = { persona ->
                viewModel.selectCharacter(persona) { greeting, pitch, speed ->
                    voiceController.speak(greeting, pitch, speed)
                }
            },
            onDismiss = { viewModel.setCharacterSheetVisible(false) }
        )
    }
}

private fun createTempCaptureUri(context: Context): Uri {
    val dir = File(context.cacheDir, "captures").apply { mkdirs() }
    val file = File(dir, "vision_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@Suppress("DEPRECATION")
private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (_: Exception) {
        null
    }
}
