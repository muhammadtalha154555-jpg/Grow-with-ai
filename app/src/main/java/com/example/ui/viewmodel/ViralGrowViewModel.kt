package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.ViralGrowAiService
import com.example.data.firebase.ViralGrowRepository
import com.example.data.model.AiGenState
import com.example.data.model.AiOutputRecord
import com.example.data.model.AiToolType
import com.example.data.model.ContentItem
import com.example.data.model.ContentLanguage
import com.example.data.model.ContentStatus
import com.example.data.model.DemoSampleData
import com.example.data.model.GrowthNotification
import com.example.data.model.HashtagIdea
import com.example.data.model.TikTokAccount
import com.example.data.model.UiStreamState
import com.example.data.model.ViralUserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ViralGrowViewModel"

class ViralGrowViewModel(
    private val repository: ViralGrowRepository,
    private val aiService: ViralGrowAiService = ViralGrowAiService()
) : ViewModel() {

    val profileState: StateFlow<UiStreamState<ViralUserProfile?>> = repository.observeProfile()
        .map<ViralUserProfile?, UiStreamState<ViralUserProfile?>> { UiStreamState.Success(it) }
        .catch { error -> emitStreamError(error, "Unable to load profile.") { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiStreamState.Loading)

    val savedAccountsState: StateFlow<UiStreamState<List<TikTokAccount>>> = repository.observeTikTokAccounts()
        .map<List<TikTokAccount>, UiStreamState<List<TikTokAccount>>> { UiStreamState.Success(it) }
        .catch { error -> emitStreamError(error, "Unable to load accounts.") { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiStreamState.Loading)

    val savedContentState: StateFlow<UiStreamState<List<ContentItem>>> = repository.observeContentItems()
        .map<List<ContentItem>, UiStreamState<List<ContentItem>>> { UiStreamState.Success(it) }
        .catch { error -> emitStreamError(error, "Unable to load content calendar.") { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiStreamState.Loading)

    val aiHistoryState: StateFlow<UiStreamState<List<AiOutputRecord>>> = repository.observeAiOutputs()
        .map<List<AiOutputRecord>, UiStreamState<List<AiOutputRecord>>> { UiStreamState.Success(it) }
        .catch { error -> emitStreamError(error, "Unable to load saved AI outputs.") { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiStreamState.Loading)

    val notificationsState: StateFlow<UiStreamState<List<GrowthNotification>>> = repository.observeNotifications()
        .map<List<GrowthNotification>, UiStreamState<List<GrowthNotification>>> { UiStreamState.Success(it) }
        .catch { error -> emitStreamError(error, "Unable to load notifications.") { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiStreamState.Loading)

    private val _selectedAccountId = MutableStateFlow<String?>(null)
    val selectedAccountId: StateFlow<String?> = _selectedAccountId.asStateFlow()

    private val _aiState = MutableStateFlow<AiGenState>(AiGenState.Idle)
    val aiState: StateFlow<AiGenState> = _aiState.asStateFlow()

    private val _hashtagsState = MutableStateFlow<UiStreamState<List<HashtagIdea>>>(
        UiStreamState.Success(DemoSampleData.sampleHashtags)
    )
    val hashtagsState: StateFlow<UiStreamState<List<HashtagIdea>>> = _hashtagsState.asStateFlow()

    private val _hashtagsFromAi = MutableStateFlow(false)
    val hashtagsFromAi: StateFlow<Boolean> = _hashtagsFromAi.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile().onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Profile initialization failed."
            }
        }
    }

    private suspend fun emitStreamError(
        error: Throwable,
        fallback: String,
        emitter: suspend (UiStreamState.Error) -> Unit
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        emitter(UiStreamState.Error(root.localizedMessage ?: fallback))
    }

    fun selectAccount(accountId: String) {
        _selectedAccountId.value = accountId
        if (!accountId.startsWith("demo_")) {
            viewModelScope.launch {
                repository.updatePreferences(activeAccountId = accountId)
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun resetAiState() {
        _aiState.value = AiGenState.Idle
    }

    fun toggleDemoMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences(demoModeEnabled = enabled)
                .onSuccess {
                    _statusMessage.value = if (enabled) {
                        "Demo Mode enabled (clearly labeled sample data)."
                    } else {
                        "Demo Mode disabled. Showing only your saved accounts."
                    }
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Could not update Demo Mode." }
        }
    }

    fun updateLanguage(language: ContentLanguage) {
        viewModelScope.launch {
            repository.updatePreferences(preferredLanguage = language)
                .onSuccess { _statusMessage.value = "Language set to ${language.label}." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Could not save language." }
        }
    }

    fun updateNotificationPrefs(reminders: Boolean? = null, weeklyReport: Boolean? = null) {
        viewModelScope.launch {
            repository.updatePreferences(
                remindersEnabled = reminders,
                weeklyReportEnabled = weeklyReport
            ).onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update preferences." }
        }
    }

    fun addTikTokAccount(
        username: String,
        displayName: String,
        niche: String,
        bio: String,
        markPendingOAuth: Boolean,
        onComplete: () -> Unit = {}
    ) {
        val cleaned = username.trim()
        if (cleaned.length < 2) {
            _statusMessage.value = "Enter a valid TikTok username (at least 2 characters)."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.addTikTokAccount(
                rawUsername = cleaned,
                displayName = displayName,
                niche = niche,
                bio = bio,
                markPendingOAuth = markPendingOAuth
            ).onSuccess { newId ->
                _selectedAccountId.value = newId
                _statusMessage.value = "Added TikTok profile (Unverified until OAuth completes)."
                onComplete()
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Failed to add account."
            }
            _isBusy.value = false
        }
    }

    fun requestOAuthForAccount(account: TikTokAccount) {
        if (account.id.startsWith("demo_")) {
            _statusMessage.value = "Demo accounts cannot start OAuth. Add your real TikTok username first."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.requestOAuthHandshake(account.id, account.username)
                .onSuccess {
                    _statusMessage.value = "Marked Pending OAuth. Real TikTok connection requires approved Developer OAuth redirect."
                }
                .onFailure { e ->
                    _statusMessage.value = e.localizedMessage ?: "Could not update OAuth status."
                }
            _isBusy.value = false
        }
    }

    fun removeTikTokAccount(account: TikTokAccount) {
        if (account.id.startsWith("demo_")) {
            _statusMessage.value = "Switch off Demo Mode in Settings to hide sample demo profiles."
            return
        }
        viewModelScope.launch {
            repository.removeTikTokAccount(account.id)
                .onSuccess {
                    if (_selectedAccountId.value == account.id) _selectedAccountId.value = null
                    _statusMessage.value = "Removed ${account.username}."
                }
                .onFailure { e ->
                    _statusMessage.value = e.localizedMessage ?: "Failed to remove account."
                }
        }
    }

    fun runAiTool(
        toolType: AiToolType,
        language: ContentLanguage,
        topicOrNotes: String,
        account: TikTokAccount?,
        isDemoMode: Boolean,
        autoSave: Boolean = true
    ) {
        viewModelScope.launch {
            _aiState.value = AiGenState.Loading
            try {
                val result = aiService.streamGrowthContent(
                    toolType = toolType,
                    language = language,
                    topicOrNotes = topicOrNotes,
                    account = account,
                    isDemoMode = isDemoMode,
                    onChunk = { partial ->
                        _aiState.value = AiGenState.Streaming(partial, toolType)
                    }
                )
                _aiState.value = AiGenState.Success(result.text, toolType, result.modelUsed)
                if (autoSave) {
                    repository.saveAiOutput(
                        accountId = account?.id,
                        accountUsername = account?.username,
                        toolType = toolType,
                        language = language,
                        promptSummary = topicOrNotes.ifBlank { "${toolType.shortLabel} for ${account?.niche ?: "General"}" },
                        resultText = result.text,
                        modelName = result.modelUsed
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                _aiState.value = AiGenState.Error("Gemini generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _aiState.value = AiGenState.Error(e.localizedMessage ?: "AI generation failed. Check connection or Firebase AI setup.")
            }
        }
    }

    fun exploreHashtags(keyword: String, language: ContentLanguage) {
        val query = keyword.trim().ifBlank { "TikTok organic growth" }
        viewModelScope.launch {
            _hashtagsState.value = UiStreamState.Loading
            try {
                val (tags, _) = aiService.exploreHashtagsStructured(query, language)
                _hashtagsFromAi.value = true
                _hashtagsState.value = UiStreamState.Success(tags)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Hashtag explorer timed out", e)
                _hashtagsState.value = UiStreamState.Error("Hashtag generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Hashtag explorer failed", e)
                _hashtagsState.value = UiStreamState.Error(e.localizedMessage ?: "Failed to generate hashtags.")
            }
        }
    }

    fun saveDraftOrCalendarItem(
        account: TikTokAccount?,
        title: String,
        hook: String,
        caption: String,
        description: String,
        hashtagsRaw: String,
        language: ContentLanguage,
        status: ContentStatus,
        scheduledDateIso: String,
        scheduledTimeLabel: String,
        reminderEnabled: Boolean,
        onComplete: () -> Unit = {}
    ) {
        if (title.trim().isEmpty()) {
            _statusMessage.value = "Please enter a video title."
            return
        }
        val tags = hashtagsRaw
            .split(",", " ", "\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { if (it.startsWith("#")) it else "#$it" }
            .distinct()
            .take(25)

        viewModelScope.launch {
            _isBusy.value = true
            repository.saveContentItem(
                accountId = account?.id ?: "general",
                accountUsername = account?.username ?: "@creator",
                title = title,
                hook = hook,
                caption = caption,
                description = description,
                hashtags = tags,
                language = language,
                status = status,
                scheduledDateIso = scheduledDateIso,
                scheduledTimeLabel = scheduledTimeLabel,
                reminderEnabled = reminderEnabled,
                niche = account?.niche
            ).onSuccess {
                _statusMessage.value = "Saved \"${title.trim()}\" to Content Calendar."
                onComplete()
            }.onFailure { e ->
                _statusMessage.value = e.localizedMessage ?: "Failed to save content item."
            }
            _isBusy.value = false
        }
    }

    fun updateContentStatus(item: ContentItem, newStatus: ContentStatus, reminderEnabled: Boolean? = null) {
        if (item.id.startsWith("demo_")) {
            _statusMessage.value = "Demo calendar entry is read-only. Create your own draft to edit."
            return
        }
        viewModelScope.launch {
            repository.updateContentItemStatus(item.id, newStatus, reminderEnabled)
                .onSuccess { _statusMessage.value = "Marked as ${newStatus.label}." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update status." }
        }
    }

    fun deleteContentItem(item: ContentItem) {
        if (item.id.startsWith("demo_")) return
        viewModelScope.launch {
            repository.deleteContentItem(item.id)
                .onSuccess { _statusMessage.value = "Removed draft." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to delete draft." }
        }
    }

    fun deleteAiOutput(outputId: String) {
        viewModelScope.launch {
            repository.deleteAiOutput(outputId)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to delete saved output." }
        }
    }

    fun markNotificationRead(notification: GrowthNotification) {
        if (notification.id.startsWith("demo_")) return
        viewModelScope.launch {
            repository.markNotificationRead(notification.id)
        }
    }

    fun deleteNotification(notification: GrowthNotification) {
        if (notification.id.startsWith("demo_")) return
        viewModelScope.launch {
            repository.deleteNotification(notification.id)
        }
    }

    class Factory(private val repository: ViralGrowRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ViralGrowViewModel::class.java)) {
                return ViralGrowViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
