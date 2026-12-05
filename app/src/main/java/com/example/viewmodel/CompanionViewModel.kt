package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiCompanionService
import com.example.ai.StreamEvent
import com.example.data.TohidRepository
import com.example.model.BazarCategory
import com.example.model.BazarItem
import com.example.model.CharacterPersona
import com.example.model.ChatMessage
import com.example.model.GeminiModelOption
import com.example.model.LoanDirection
import com.example.model.LoanEntry
import com.example.model.ReminderItem
import com.example.model.ReminderPriority
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "CompanionVM"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

enum class CompanionStageMode {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    SLEEPING
}

enum class WorkspaceRoute(val label: String) {
    STAGE("AI Stage"),
    PROFILE("Profile"),
    CAMERA_VISION("Camera Vision"),
    CHAT("Chat"),
    VOICE_ENGINE("Voice Engine"),
    AI_MODEL("AI Model"),
    CONVERSATION("Conversation"),
    REMINDERS("Reminders"),
    MESS_BAZAR("Mess Bazar"),
    LOAN_TRACKER("Loan Tracker"),
    PREFERENCES("Preferences"),
    ABOUT("About")
}

class CompanionViewModel(
    private val repository: TohidRepository,
    private val aiService: GeminiCompanionService,
    private val currentUserId: String,
    initialDisplayName: String
) : ViewModel() {

    private val _currentRoute = MutableStateFlow(WorkspaceRoute.STAGE)
    val currentRoute: StateFlow<WorkspaceRoute> = _currentRoute.asStateFlow()

    private val _stageMode = MutableStateFlow(CompanionStageMode.IDLE)
    val stageMode: StateFlow<CompanionStageMode> = _stageMode.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _liveTranscript = MutableStateFlow("")
    val liveTranscript: StateFlow<String> = _liveTranscript.asStateFlow()

    private val _voiceLevel = MutableStateFlow(0.15f)
    val voiceLevel: StateFlow<Float> = _voiceLevel.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pendingVisionBitmap = MutableStateFlow<Bitmap?>(null)
    val pendingVisionBitmap: StateFlow<Bitmap?> = _pendingVisionBitmap.asStateFlow()

    private val _showCharacterSheet = MutableStateFlow(false)
    val showCharacterSheet: StateFlow<Boolean> = _showCharacterSheet.asStateFlow()

    private var activeGenerationJob: Job? = null

    val profileState: StateFlow<DataUiState<UserProfile>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, DataUiState<UserProfile>> { profile ->
            DataUiState.Success(
                profile ?: UserProfile(
                    id = currentUserId,
                    userId = currentUserId,
                    displayName = initialDisplayName.ifBlank { "Explorer" }
                )
            )
        }
        .catch { error ->
            emit(unwrapStreamError("profile", error))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DataUiState.Loading
        )

    val messagesState: StateFlow<DataUiState<List<ChatMessage>>> = repository.observeMessages(currentUserId)
        .map<List<ChatMessage>, DataUiState<List<ChatMessage>>> { DataUiState.Success(it) }
        .catch { error ->
            emit(unwrapStreamError("messages", error))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DataUiState.Loading
        )

    val remindersState: StateFlow<DataUiState<List<ReminderItem>>> = repository.observeReminders(currentUserId)
        .map<List<ReminderItem>, DataUiState<List<ReminderItem>>> { DataUiState.Success(it) }
        .catch { error ->
            emit(unwrapStreamError("reminders", error))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DataUiState.Loading
        )

    val bazarState: StateFlow<DataUiState<List<BazarItem>>> = repository.observeBazarItems(currentUserId)
        .map<List<BazarItem>, DataUiState<List<BazarItem>>> { DataUiState.Success(it) }
        .catch { error ->
            emit(unwrapStreamError("bazar", error))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DataUiState.Loading
        )

    val loansState: StateFlow<DataUiState<List<LoanEntry>>> = repository.observeLoans(currentUserId)
        .map<List<LoanEntry>, DataUiState<List<LoanEntry>>> { DataUiState.Success(it) }
        .catch { error ->
            emit(unwrapStreamError("loans", error))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DataUiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(currentUserId, initialDisplayName)
                .onFailure { e ->
                    _statusBanner.value = e.localizedMessage ?: "Failed to sync profile"
                }
        }
    }

    private fun <T> unwrapStreamError(label: String, error: Throwable): DataUiState<T> {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) {
            throw error
        }
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing $label", root)
        return DataUiState.Error(root.localizedMessage ?: "Failed to load $label")
    }

    fun currentProfile(): UserProfile =
        (profileState.value as? DataUiState.Success)?.data ?: UserProfile(userId = currentUserId)

    fun navigateTo(route: WorkspaceRoute) {
        _currentRoute.value = route
    }

    fun navigateBackToStage() {
        _currentRoute.value = WorkspaceRoute.STAGE
    }

    fun setCharacterSheetVisible(visible: Boolean) {
        _showCharacterSheet.value = visible
    }

    fun setPendingVisionBitmap(bitmap: Bitmap?) {
        _pendingVisionBitmap.value = bitmap
    }

    fun clearAiError() {
        _aiError.value = null
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun onListeningChanged(listening: Boolean) {
        if (listening) {
            _stageMode.value = CompanionStageMode.LISTENING
            _aiError.value = null
        } else if (_stageMode.value == CompanionStageMode.LISTENING) {
            _stageMode.value = CompanionStageMode.IDLE
            _voiceLevel.value = 0.15f
        }
    }

    fun onRmsChanged(rmsDb: Float) {
        val normalized = ((rmsDb + 2f) / 12f).coerceIn(0.12f, 1.0f)
        _voiceLevel.value = normalized
    }

    fun onPartialTranscript(text: String) {
        _liveTranscript.value = text
    }

    fun onSpeechError(message: String) {
        _stageMode.value = CompanionStageMode.IDLE
        _voiceLevel.value = 0.15f
        _statusBanner.value = message
    }

    fun onSpeakingChanged(speaking: Boolean) {
        if (speaking) {
            _stageMode.value = CompanionStageMode.SPEAKING
        } else if (_stageMode.value == CompanionStageMode.SPEAKING) {
            _stageMode.value = CompanionStageMode.IDLE
        }
    }

    fun toggleMute(onMuteActivated: () -> Unit) {
        val next = !_isMuted.value
        _isMuted.value = next
        if (next) {
            onMuteActivated()
            if (_stageMode.value == CompanionStageMode.SPEAKING) {
                _stageMode.value = CompanionStageMode.IDLE
            }
        }
    }

    fun toggleSleep(onStopActiveVoice: () -> Unit) {
        if (_stageMode.value == CompanionStageMode.SLEEPING) {
            _stageMode.value = CompanionStageMode.IDLE
        } else {
            activeGenerationJob?.cancel()
            _streamingReply.value = null
            onStopActiveVoice()
            _stageMode.value = CompanionStageMode.SLEEPING
        }
    }

    fun stopAll(onStopActiveVoice: () -> Unit) {
        activeGenerationJob?.cancel()
        _streamingReply.value = null
        _liveTranscript.value = ""
        onStopActiveVoice()
        _stageMode.value = CompanionStageMode.IDLE
    }

    fun sendPrompt(
        promptText: String,
        attachedBitmap: Bitmap? = _pendingVisionBitmap.value,
        onSpeakReply: (String, Float, Float) -> Unit
    ) {
        val cleanPrompt = promptText.trim()
        if (cleanPrompt.isEmpty() && attachedBitmap == null) return
        val effectivePrompt = cleanPrompt.ifEmpty {
            "Describe what you see in this image and tell me anything helpful about it."
        }

        val profile = currentProfile()
        val character = CharacterPersona.fromId(profile.selectedCharacterId)
        val modelOption = GeminiModelOption.fromId(profile.preferredModel)
        val history = (messagesState.value as? DataUiState.Success)?.data.orEmpty()

        _pendingVisionBitmap.value = null
        _liveTranscript.value = effectivePrompt
        _aiError.value = null
        _stageMode.value = CompanionStageMode.THINKING
        _streamingReply.value = ""

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            repository.addMessage(
                role = "user",
                text = effectivePrompt,
                characterId = character.id,
                hasImage = attachedBitmap != null,
                modelUsed = "user-input"
            ).onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to save message"
            }

            try {
                var finalReply = ""
                var usedModelId = modelOption.modelId
                aiService.streamReply(
                    history = history,
                    userPrompt = effectivePrompt,
                    imageBitmap = attachedBitmap,
                    character = character,
                    preferredModel = modelOption
                ).collect { event ->
                    when (event) {
                        is StreamEvent.Delta -> {
                            _streamingReply.value = event.accumulatedText
                            usedModelId = event.modelId
                        }
                        is StreamEvent.Completed -> {
                            finalReply = event.fullText
                            usedModelId = event.modelId
                            _streamingReply.value = finalReply
                        }
                    }
                }

                if (finalReply.isNotBlank()) {
                    repository.addMessage(
                        role = "model",
                        text = finalReply,
                        characterId = character.id,
                        hasImage = false,
                        modelUsed = usedModelId
                    )
                    if (!_isMuted.value && profile.voiceEnabled) {
                        onSpeakReply(
                            finalReply,
                            profile.voicePitch.toFloat(),
                            profile.voiceSpeed.toFloat()
                        )
                    } else {
                        _stageMode.value = CompanionStageMode.IDLE
                    }
                } else {
                    _stageMode.value = CompanionStageMode.IDLE
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI response timed out", e)
                _streamingReply.value = null
                _stageMode.value = CompanionStageMode.IDLE
                _aiError.value = "Response timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI inference failed", e)
                _streamingReply.value = null
                _stageMode.value = CompanionStageMode.IDLE
                _aiError.value = e.localizedMessage ?: "Unable to reach Gemini AI."
            }
        }
    }

    fun selectCharacter(
        character: CharacterPersona,
        onGreetWithVoice: (String, Float, Float) -> Unit
    ) {
        _showCharacterSheet.value = false
        if (_stageMode.value == CompanionStageMode.SLEEPING) {
            _stageMode.value = CompanionStageMode.IDLE
        }
        viewModelScope.launch {
            val result = repository.updateProfileFields(
                mapOf(
                    "selectedCharacterId" to character.id,
                    "voicePitch" to character.defaultPitch.toDouble(),
                    "voiceSpeed" to character.defaultSpeed.toDouble()
                )
            )
            result.onSuccess {
                _streamingReply.value = character.greeting
                if (!_isMuted.value && currentProfile().voiceEnabled) {
                    onGreetWithVoice(
                        character.greeting,
                        character.defaultPitch,
                        character.defaultSpeed
                    )
                }
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to switch character"
            }
        }
    }

    fun selectModel(option: GeminiModelOption) {
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("preferredModel" to option.modelId))
                .onSuccess { _statusBanner.value = "Switched model to ${option.label}" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun updateProfileDetails(displayName: String, companionName: String) {
        val cleanUser = displayName.trim().take(60)
        val cleanComp = companionName.trim().take(40)
        if (cleanUser.isEmpty() || cleanComp.isEmpty()) {
            _statusBanner.value = "Names cannot be empty"
            return
        }
        viewModelScope.launch {
            repository.updateProfileFields(
                mapOf(
                    "displayName" to cleanUser,
                    "companionName" to cleanComp
                )
            ).onSuccess {
                _statusBanner.value = "Profile saved"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not save profile"
            }
        }
    }

    fun updateVoiceSettings(pitch: Float, speed: Float, voiceEnabled: Boolean) {
        viewModelScope.launch {
            repository.updateProfileFields(
                mapOf(
                    "voicePitch" to pitch.toDouble().coerceIn(0.5, 2.0),
                    "voiceSpeed" to speed.toDouble().coerceIn(0.5, 2.0),
                    "voiceEnabled" to voiceEnabled
                )
            ).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not save voice settings"
            }
        }
    }

    fun updateVisualPreferences(edgeGlowEnabled: Boolean, cameraPillEnabled: Boolean) {
        viewModelScope.launch {
            repository.updateProfileFields(
                mapOf(
                    "edgeGlowEnabled" to edgeGlowEnabled,
                    "cameraPillEnabled" to cameraPillEnabled
                )
            ).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not update preferences"
            }
        }
    }

    fun clearConversation() {
        viewModelScope.launch {
            repository.clearAllMessages()
                .onSuccess {
                    _streamingReply.value = null
                    _liveTranscript.value = ""
                    _statusBanner.value = "Conversation cleared"
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Failed to clear conversation"
                }
        }
    }

    fun addReminder(title: String, notes: String, dueLabel: String, priority: ReminderPriority) {
        viewModelScope.launch {
            repository.addReminder(title, notes, dueLabel, priority)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to add reminder" }
        }
    }

    fun toggleReminder(reminder: ReminderItem) {
        viewModelScope.launch {
            repository.toggleReminder(reminder.id, !reminder.completed)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update reminder" }
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            repository.deleteReminder(reminderId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete reminder" }
        }
    }

    fun addBazarItem(
        itemName: String,
        quantityLabel: String,
        cost: Double,
        buyerName: String,
        category: BazarCategory
    ) {
        viewModelScope.launch {
            repository.addBazarItem(itemName, quantityLabel, cost, buyerName, category)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to add bazar item" }
        }
    }

    fun deleteBazarItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteBazarItem(itemId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete item" }
        }
    }

    fun addLoan(personName: String, amount: Double, direction: LoanDirection, note: String) {
        viewModelScope.launch {
            repository.addLoan(personName, amount, direction, note)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to add loan" }
        }
    }

    fun toggleLoanSettled(loan: LoanEntry) {
        viewModelScope.launch {
            repository.toggleLoanSettled(loan.id, !loan.settled)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update loan" }
        }
    }

    fun deleteLoan(loanId: String) {
        viewModelScope.launch {
            repository.deleteLoan(loanId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete loan" }
        }
    }
}
