package com.writingprompts.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.writingprompts.data.*
import com.writingprompts.db.Prompts
import com.writingprompts.db.WritingPromptsDb
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

enum class BrowseMode { ACTIVE, COMPLETED }

data class AppUiState(
    val currentPrompt: Prompts? = null,
    val storyTextFieldValue: TextFieldValue = TextFieldValue(""),
    val promptIndex: Int = 0,
    val promptCount: Int = 0,
    val browseMode: BrowseMode = BrowseMode.ACTIVE,
    val showHelp: Boolean = false
)

class AppViewModel(
    private val db: WritingPromptsDb,
    private val scope: CoroutineScope
) {
    private val promptRepo = PromptRepo(db)
    private val storyRepo = StoryRepo(db)
    private val redditClient = RedditClient()
    private val syncManager = SyncManager(db, redditClient, promptRepo)
    private val queries = db.writingPromptsQueries

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private var activePrompts = listOf<Prompts>()
    private var completedPrompts = listOf<Prompts>()
    private var autoSaveJob: Job? = null
    private var restoredLastPrompt = false

    fun init() {
        promptRepo.getActivePrompts().onEach { prompts ->
            activePrompts = prompts
            if (!restoredLastPrompt && prompts.isNotEmpty()) {
                restoreLastPrompt(prompts)
            }
            if (_state.value.browseMode == BrowseMode.ACTIVE) {
                updateCurrentPrompt()
            }
        }.launchIn(scope)

        promptRepo.getCompletedPrompts().onEach { prompts ->
            completedPrompts = prompts
            if (_state.value.browseMode == BrowseMode.COMPLETED) {
                updateCurrentPrompt()
            }
        }.launchIn(scope)

        syncManager.startPeriodicSync(scope)
        scope.launch { syncManager.syncNow() }
    }

    private fun restoreLastPrompt(prompts: List<Prompts>) {
        restoredLastPrompt = true
        val appState = queries.getAppState().executeAsOneOrNull()
        if (appState?.last_prompt_id != null) {
            val idx = prompts.indexOfFirst { it.id == appState.last_prompt_id }
            if (idx >= 0) {
                _state.update { it.copy(promptIndex = idx) }
            }
        }
    }

    private fun currentList(): List<Prompts> =
        if (_state.value.browseMode == BrowseMode.ACTIVE) activePrompts else completedPrompts

    private fun updateCurrentPrompt() {
        val list = currentList()
        val idx = _state.value.promptIndex.coerceIn(0, (list.size - 1).coerceAtLeast(0))
        val prompt = list.getOrNull(idx)
        _state.update { it.copy(currentPrompt = prompt, promptIndex = idx, promptCount = list.size) }

        if (prompt != null) {
            queries.updateLastPrompt(prompt.id)
            scope.launch {
                storyRepo.getStoryForPrompt(prompt.id).first().let { story ->
                    val text = story?.content ?: ""
                    _state.update { it.copy(storyTextFieldValue = TextFieldValue(text, TextRange(text.length))) }
                }
            }
        }
    }

    fun navigateLeft() {
        val list = currentList()
        if (list.isEmpty()) return
        val newIdx = (_state.value.promptIndex - 1).coerceAtLeast(0)
        _state.update { it.copy(promptIndex = newIdx) }
        updateCurrentPrompt()
    }

    fun navigateRight() {
        val list = currentList()
        if (list.isEmpty()) return
        val newIdx = (_state.value.promptIndex + 1).coerceAtMost(list.size - 1)
        _state.update { it.copy(promptIndex = newIdx) }
        updateCurrentPrompt()
    }

    fun onTextChanged(value: TextFieldValue) {
        _state.update { it.copy(storyTextFieldValue = value) }
        val prompt = _state.value.currentPrompt ?: return
        autoSaveJob?.cancel()
        autoSaveJob = scope.launch {
            delay(500)
            storyRepo.saveStory(prompt.id, value.text)
        }
    }

    fun toggleBrowseMode() {
        val newMode = if (_state.value.browseMode == BrowseMode.ACTIVE) BrowseMode.COMPLETED else BrowseMode.ACTIVE
        _state.update { it.copy(browseMode = newMode, promptIndex = 0) }
        updateCurrentPrompt()
    }

    fun markCurrentCompleted() {
        val prompt = _state.value.currentPrompt ?: return
        promptRepo.markCompleted(prompt.id)
    }

    fun toggleHelp() {
        _state.update { it.copy(showHelp = !it.showHelp) }
    }

    fun cleanup() {
        syncManager.stop()
    }
}
