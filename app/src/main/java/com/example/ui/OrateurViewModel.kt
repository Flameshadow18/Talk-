package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DemoTalkProvider
import com.example.data.ImageStorageHelper
import com.example.data.SpeechDatabase
import com.example.data.SpeechRepository
import com.example.model.SpeechBranch
import com.example.model.SpeechTalk
import com.example.model.SubNode
import com.example.model.SubNodeType
import com.example.model.rescaleBranchesToTarget
import com.example.parser.OutlineParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppTab {
    LIBRARY,
    MINDMAP,
    PUPITRE
}

data class PupitreTimerState(
    val isRunning: Boolean = false,
    val isCountdown: Boolean = true,
    val globalElapsedSeconds: Long = 0L,
    val activeBranchId: String? = null,
    val branchElapsedSeconds: Map<String, Long> = emptyMap(),
    val textScale: Float = 1.0f
)

class OrateurViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SpeechRepository by lazy {
        val db = SpeechDatabase.getInstance(application)
        SpeechRepository(db.speechDao())
    }

    private val prefs by lazy {
        application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean(KEY_DARK_MODE, false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _currentTab = MutableStateFlow(AppTab.LIBRARY)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeTalkId = MutableStateFlow<String?>(null)

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _timerState = MutableStateFlow(PupitreTimerState())
    val timerState: StateFlow<PupitreTimerState> = _timerState.asStateFlow()

    private var timerJob: Job? = null

    val allTalks: StateFlow<List<SpeechTalk>> = repository.talks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val filteredTalks: StateFlow<List<SpeechTalk>> = combine(allTalks, _searchQuery) { talks, query ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            talks
        } else {
            talks.filter { talk ->
                talk.title.lowercase().contains(q) ||
                    talk.talkNumber.lowercase().contains(q) ||
                    talk.objective.lowercase().contains(q)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val activeTalk: StateFlow<SpeechTalk?> = combine(allTalks, _activeTalkId) { talks, activeId ->
        talks.find { it.id == activeId } ?: talks.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    init {
        viewModelScope.launch {
            if (!prefs.getBoolean(KEY_DEMO_PURGED, false)) {
                repository.deleteTalk(DemoTalkProvider.DEMO_TALK_ID)
                prefs.edit().putBoolean(KEY_DEMO_PURGED, true).apply()
            }
        }
    }

    fun toggleDarkMode() {
        val next = !_isDarkMode.value
        _isDarkMode.value = next
        prefs.edit().putBoolean(KEY_DARK_MODE, next).apply()
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun openTalkInMindMap(talk: SpeechTalk) {
        _activeTalkId.value = talk.id
        _currentTab.value = AppTab.MINDMAP
    }

    fun openTalkInPupitre(talk: SpeechTalk) {
        if (_activeTalkId.value != talk.id) {
            resetTimer()
        }
        _activeTalkId.value = talk.id
        if (_timerState.value.activeBranchId == null) {
            _timerState.value = _timerState.value.copy(
                activeBranchId = talk.branches.firstOrNull()?.id
            )
        }
        _currentTab.value = AppTab.PUPITRE
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun createTalk(
        talkNumber: String = "",
        title: String = "Nouveau discours",
        objective: String = "",
        durationMinutes: Int = 30,
        initialBranches: List<SpeechBranch>? = null
    ) {
        val target = durationMinutes.coerceIn(1, 240)
        val baseBranches = initialBranches ?: when {
            target <= 1 -> listOf(
                SpeechBranch(
                    id = UUID.randomUUID().toString(),
                    title = "Point principal",
                    durationMinutes = 1,
                    colorIndex = 0,
                    subNodes = listOf(
                        SubNode(
                            id = UUID.randomUUID().toString(),
                            type = SubNodeType.IDEA,
                            text = "Idée principale du sujet"
                        )
                    )
                )
            )
            target == 2 -> listOf(
                SpeechBranch(
                    id = UUID.randomUUID().toString(),
                    title = "Introduction",
                    durationMinutes = 1,
                    colorIndex = 0
                ),
                SpeechBranch(
                    id = UUID.randomUUID().toString(),
                    title = "Développement et conclusion",
                    durationMinutes = 1,
                    colorIndex = 1
                )
            )
            else -> rescaleBranchesToTarget(
                listOf(
                    SpeechBranch(
                        id = UUID.randomUUID().toString(),
                        title = "Introduction",
                        durationMinutes = 4,
                        colorIndex = 0,
                        subNodes = listOf(
                            SubNode(
                                id = UUID.randomUUID().toString(),
                                type = SubNodeType.IDEA,
                                text = "Idée d'accroche pour capter l'attention"
                            )
                        )
                    ),
                    SpeechBranch(
                        id = UUID.randomUUID().toString(),
                        title = "Développement principal",
                        durationMinutes = 20,
                        colorIndex = 1,
                        subNodes = emptyList()
                    ),
                    SpeechBranch(
                        id = UUID.randomUUID().toString(),
                        title = "Conclusion",
                        durationMinutes = 6,
                        colorIndex = 2,
                        subNodes = emptyList()
                    )
                ),
                target
            )
        }

        viewModelScope.launch {
            val finalTarget = if (initialBranches != null && initialBranches.isNotEmpty()) {
                initialBranches.sumOf { it.durationMinutes }
            } else {
                target
            }
            val newTalk = SpeechTalk(
                id = UUID.randomUUID().toString(),
                talkNumber = talkNumber.trim(),
                title = title.trim().ifBlank { "Nouveau discours" },
                objective = objective.trim(),
                targetDurationMinutes = finalTarget,
                branches = baseBranches
            )
            repository.saveTalk(newTalk)
            _activeTalkId.value = newTalk.id
            _currentTab.value = AppTab.MINDMAP
        }
    }

    fun importOutline(rawText: String) {
        viewModelScope.launch {
            val parsed = OutlineParser.parse(rawText)
            repository.saveTalk(parsed)
            _activeTalkId.value = parsed.id
            _currentTab.value = AppTab.MINDMAP
            _snackbarMessage.value = "Plan importé : ${parsed.branches.size} parties détectées"
        }
    }

    fun duplicateTalk(talk: SpeechTalk) {
        viewModelScope.launch {
            val copy = repository.duplicateTalk(talk)
            _activeTalkId.value = copy.id
            _snackbarMessage.value = "Discours dupliqué"
        }
    }

    fun deleteTalk(talk: SpeechTalk) {
        viewModelScope.launch {
            repository.deleteTalk(talk.id)
            if (_activeTalkId.value == talk.id) {
                _activeTalkId.value = null
                resetTimer()
            }
            _snackbarMessage.value = "Discours supprimé"
        }
    }

    fun exportLibraryJson(): String {
        return repository.exportLibraryJson(allTalks.value)
    }

    fun importLibraryJson(rawJson: String) {
        viewModelScope.launch {
            try {
                val parsed = repository.parseLibraryJson(rawJson)
                val count = repository.importTalks(parsed)
                _snackbarMessage.value = if (count > 0) {
                    "$count discours importé(s) avec succès"
                } else {
                    "Aucun discours valide trouvé dans le fichier"
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "Erreur de lecture du fichier JSON"
            }
        }
    }

    // --- Mind Map Editing Operations ---

    private fun updateActiveTalk(transform: (SpeechTalk) -> SpeechTalk) {
        val current = activeTalk.value ?: return
        val updated = transform(current)
        viewModelScope.launch {
            repository.saveTalk(updated)
        }
    }

    fun updateTalkMeta(
        talkId: String? = null,
        talkNumber: String,
        title: String,
        objective: String,
        targetDurationMinutes: Int,
        rescaleBranches: Boolean
    ) {
        val targetTalk = if (talkId != null) {
            allTalks.value.find { it.id == talkId }
        } else {
            activeTalk.value
        } ?: return

        val normalizedDuration = targetDurationMinutes.coerceIn(1, 240)
        val updatedBranches = if (rescaleBranches && targetTalk.branches.isNotEmpty()) {
            rescaleBranchesToTarget(targetTalk.branches, normalizedDuration)
        } else {
            targetTalk.branches
        }

        val updated = targetTalk.copy(
            talkNumber = talkNumber.trim(),
            title = title.trim().ifEmpty { targetTalk.title },
            objective = objective.trim(),
            targetDurationMinutes = normalizedDuration,
            branches = updatedBranches
        )
        viewModelScope.launch {
            repository.saveTalk(updated)
        }
    }

    fun addBranch(title: String, durationMinutes: Int, colorIndex: Int) {
        updateActiveTalk { talk ->
            val newBranch = SpeechBranch(
                id = UUID.randomUUID().toString(),
                title = title.trim().ifEmpty { "Nouvelle partie" },
                durationMinutes = durationMinutes.coerceIn(1, 180),
                colorIndex = colorIndex,
                isCollapsed = false,
                subNodes = emptyList()
            )
            val nextBranches = talk.branches + newBranch
            talk.copy(
                branches = nextBranches,
                targetDurationMinutes = if (talk.targetDurationMinutes == 0) 0 else nextBranches.sumOf { it.durationMinutes }
            )
        }
    }

    fun updateBranch(branchId: String, title: String, durationMinutes: Int, colorIndex: Int) {
        updateActiveTalk { talk ->
            val nextBranches = talk.branches.map { branch ->
                if (branch.id == branchId) {
                    branch.copy(
                        title = title.trim().ifEmpty { branch.title },
                        durationMinutes = durationMinutes.coerceIn(1, 180),
                        colorIndex = colorIndex
                    )
                } else {
                    branch
                }
            }
            talk.copy(branches = nextBranches)
        }
    }

    fun adjustBranchDuration(branchId: String, deltaMinutes: Int) {
        updateActiveTalk { talk ->
            val nextBranches = talk.branches.map { branch ->
                if (branch.id == branchId) {
                    branch.copy(durationMinutes = (branch.durationMinutes + deltaMinutes).coerceIn(1, 180))
                } else {
                    branch
                }
            }
            talk.copy(branches = nextBranches)
        }
    }

    fun toggleBranchCollapsed(branchId: String) {
        updateActiveTalk { talk ->
            talk.copy(
                branches = talk.branches.map { branch ->
                    if (branch.id == branchId) {
                        branch.copy(isCollapsed = !branch.isCollapsed)
                    } else {
                        branch
                    }
                }
            )
        }
    }

    fun moveBranch(branchId: String, delta: Int) {
        updateActiveTalk { talk ->
            val list = talk.branches.toMutableList()
            val index = list.indexOfFirst { it.id == branchId }
            val targetIndex = index + delta
            if (index >= 0 && targetIndex in list.indices) {
                val item = list.removeAt(index)
                list.add(targetIndex, item)
            }
            talk.copy(branches = list)
        }
    }

    fun deleteBranch(branchId: String) {
        updateActiveTalk { talk ->
            talk.copy(branches = talk.branches.filterNot { it.id == branchId })
        }
    }

    fun addSubNode(
        branchId: String,
        type: SubNodeType,
        text: String,
        reference: String,
        verseFullText: String,
        imagePath: String = ""
    ) {
        updateActiveTalk { talk ->
            val newNode = SubNode(
                id = UUID.randomUUID().toString(),
                type = type,
                text = text.trim(),
                reference = reference.trim(),
                verseFullText = verseFullText.trim(),
                imagePath = imagePath
            )
            talk.copy(
                branches = talk.branches.map { branch ->
                    if (branch.id == branchId) {
                        branch.copy(isCollapsed = false, subNodes = branch.subNodes + newNode)
                    } else {
                        branch
                    }
                }
            )
        }
    }

    fun updateSubNode(
        branchId: String,
        nodeId: String,
        type: SubNodeType,
        text: String,
        reference: String,
        verseFullText: String,
        imagePath: String = ""
    ) {
        val previousNode = activeTalk.value?.branches
            ?.find { it.id == branchId }
            ?.subNodes
            ?.find { it.id == nodeId }
        if (previousNode != null && previousNode.imagePath.isNotBlank() && previousNode.imagePath != imagePath) {
            ImageStorageHelper.deleteIllustrationIfOwned(getApplication(), previousNode.imagePath)
        }
        updateActiveTalk { talk ->
            talk.copy(
                branches = talk.branches.map { branch ->
                    if (branch.id == branchId) {
                        branch.copy(
                            subNodes = branch.subNodes.map { node ->
                                if (node.id == nodeId) {
                                    node.copy(
                                        type = type,
                                        text = text.trim(),
                                        reference = reference.trim(),
                                        verseFullText = verseFullText.trim(),
                                        imagePath = imagePath
                                    )
                                } else {
                                    node
                                }
                            }
                        )
                    } else {
                        branch
                    }
                }
            )
        }
    }

    fun moveSubNode(branchId: String, nodeId: String, delta: Int) {
        updateActiveTalk { talk ->
            talk.copy(
                branches = talk.branches.map { branch ->
                    if (branch.id == branchId) {
                        val list = branch.subNodes.toMutableList()
                        val index = list.indexOfFirst { it.id == nodeId }
                        val target = index + delta
                        if (index >= 0 && target in list.indices) {
                            val item = list.removeAt(index)
                            list.add(target, item)
                        }
                        branch.copy(subNodes = list)
                    } else {
                        branch
                    }
                }
            )
        }
    }

    fun deleteSubNode(branchId: String, nodeId: String) {
        val targetNode = activeTalk.value?.branches
            ?.find { it.id == branchId }
            ?.subNodes
            ?.find { it.id == nodeId }
        if (targetNode != null && targetNode.imagePath.isNotBlank()) {
            ImageStorageHelper.deleteIllustrationIfOwned(getApplication(), targetNode.imagePath)
        }
        updateActiveTalk { talk ->
            talk.copy(
                branches = talk.branches.map { branch ->
                    if (branch.id == branchId) {
                        branch.copy(subNodes = branch.subNodes.filterNot { it.id == nodeId })
                    } else {
                        branch
                    }
                }
            )
        }
    }

    // --- Pupitre Timer & Presentation Controls ---

    fun toggleTimerRunning() {
        val currentlyRunning = _timerState.value.isRunning
        if (currentlyRunning) {
            timerJob?.cancel()
            timerJob = null
            _timerState.value = _timerState.value.copy(isRunning = false)
        } else {
            val currentTalk = activeTalk.value
            val currentActiveBranch = _timerState.value.activeBranchId
                ?: currentTalk?.branches?.firstOrNull()?.id
            _timerState.value = _timerState.value.copy(
                isRunning = true,
                activeBranchId = currentActiveBranch
            )
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (true) {
                    delay(1000L)
                    val state = _timerState.value
                    if (!state.isRunning) break
                    val branchId = state.activeBranchId
                    val updatedBranchMap = if (branchId != null) {
                        val prev = state.branchElapsedSeconds[branchId] ?: 0L
                        state.branchElapsedSeconds + (branchId to (prev + 1L))
                    } else {
                        state.branchElapsedSeconds
                    }
                    _timerState.value = state.copy(
                        globalElapsedSeconds = state.globalElapsedSeconds + 1L,
                        branchElapsedSeconds = updatedBranchMap
                    )
                }
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        timerJob = null
        _timerState.value = _timerState.value.copy(
            isRunning = false,
            globalElapsedSeconds = 0L,
            branchElapsedSeconds = emptyMap()
        )
    }

    fun toggleCountdownMode() {
        _timerState.value = _timerState.value.copy(
            isCountdown = !_timerState.value.isCountdown
        )
    }

    fun focusBranchInPupitre(branchId: String) {
        _timerState.value = _timerState.value.copy(activeBranchId = branchId)
    }

    fun adjustPupitreTextScale(delta: Float) {
        val next = (_timerState.value.textScale + delta).coerceIn(0.8f, 1.6f)
        _timerState.value = _timerState.value.copy(textScale = next)
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    companion object {
        const val PREFS_NAME = "fil_dorateur_prefs"
        const val KEY_DARK_MODE = "dark_mode"
        const val KEY_DEMO_PURGED = "demo_talk_purged_v1"
    }
}
