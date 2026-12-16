package com.dayspace.app.presentation

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dayspace.app.data.audio.FlowSoundMode
import com.dayspace.app.data.audio.FlowSoundscapeEngine
import com.dayspace.app.data.database.AppSettingsEntity
import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.CollectionEntity
import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.data.notification.DailyNotificationManager
import com.dayspace.app.data.repository.DaySpaceRepository
import com.dayspace.app.data.storage.ApexBehavioralStorage
import com.dayspace.app.data.storage.ApexUserState
import com.dayspace.app.data.storage.GoProfileStorage
import com.dayspace.app.data.storage.ImageCropSpec
import com.dayspace.app.data.storage.NotebookBookData
import com.dayspace.app.data.storage.NotebookStorage
import com.dayspace.app.data.storage.PinSecurityHelper
import com.dayspace.app.data.storage.WidgetSnapshotData
import com.dayspace.app.data.update.AppUpdateInfo
import com.dayspace.app.data.update.AppUpdateManager
import com.dayspace.app.data.update.UpdateCheckResult
import com.dayspace.app.data.update.UpdateDownloadState
import com.dayspace.app.domain.model.ApexBehavioralEngine
import com.dayspace.app.domain.model.AppLanguage
import com.dayspace.app.domain.model.AppThemeMode
import com.dayspace.app.domain.model.CustomGestureLetter
import com.dayspace.app.domain.model.CustomHomeSpace
import com.dayspace.app.domain.model.CustomHomeSpaceCodec
import com.dayspace.app.domain.model.CustomSpacePurpose
import com.dayspace.app.domain.model.EmotionWord
import com.dayspace.app.domain.model.GoActionProposal
import com.dayspace.app.domain.model.GoAiEngine
import com.dayspace.app.domain.model.GoChatMessage
import com.dayspace.app.domain.model.GoContextSnapshot
import com.dayspace.app.domain.model.GoUserProfile
import com.dayspace.app.domain.model.GoalStepItem
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.domain.model.MoodCheckInEntry
import com.dayspace.app.domain.model.MysteryChestReward
import com.dayspace.app.domain.model.MysteryRewardType
import com.dayspace.app.domain.model.SanctuaryBloom
import com.dayspace.app.domain.model.SanctuarySpecies
import com.dayspace.app.domain.model.TimeCapsuleEntry
import com.dayspace.app.domain.model.UlyssesPact
import com.dayspace.app.domain.model.UlyssesPactStatus
import com.dayspace.app.domain.model.UlyssesPactType
import com.dayspace.app.domain.model.toStepsJson
import com.dayspace.app.domain.model.NotebookEntry
import com.dayspace.app.domain.model.NotebookImageAttachment
import com.dayspace.app.domain.model.NotebookKind
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.UtilityFolderType
import com.dayspace.app.widget.refreshAllContinentalWidgets
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

internal fun normalizePinInput(raw: String): String = raw.filter { it.isDigit() }.take(6)

internal fun isValidSavedPin(pin: String): Boolean = PinSecurityHelper.isConfiguredPin(pin, 6)

sealed interface JournalEditorTarget {
    val dateKey: String
    data class NewForDate(override val dateKey: String) : JournalEditorTarget
    data class Existing(val journalId: Long, override val dateKey: String) : JournalEditorTarget
}

@Immutable
data class IncomingSharePayload(
    val text: String = "",
    val imageUri: Uri? = null
)

@Immutable
data class FocusSessionState(
    val taskId: Long? = null,
    val taskTitle: String = "",
    val targetSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val isRunning: Boolean = false,
    val isStopwatch: Boolean = false
) {
    val remainingSeconds: Int
        get() = (targetSeconds - elapsedSeconds).coerceAtLeast(0)
}

@Immutable
data class DaySpaceUiState(
    val selectedTab: MainTab = MainTab.HOME,
    val openFolder: UtilityFolderType? = null,
    val activeJournalTarget: JournalEditorTarget? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val isCreateSheetOpen: Boolean = false,
    val isAccountSheetOpen: Boolean = false,
    val isPinLocked: Boolean = false,
    val isSettingsLoaded: Boolean = false,
    val hasPinLockHint: Boolean = false,
    val tasks: List<TaskEntity> = emptyList(),
    val journals: List<DailyJournalEntity> = emptyList(),
    val feedPosts: List<FeedPostEntity> = emptyList(),
    val totalFeedPostsCount: Int = 0,
    val goals: List<GoalEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitRecords: List<HabitRecordEntity> = emptyList(),
    val calendarEvents: List<CalendarEventEntity> = emptyList(),
    val collections: List<CollectionEntity> = emptyList(),
    val collectionImages: List<CollectionImageEntity> = emptyList(),
    val totalCollectionImagesCount: Int = 0,
    val notes: List<NoteEntity> = emptyList(),
    val totalNotesCount: Int = 0,
    val trashedNotes: List<NoteEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val settings: AppSettingsEntity = AppSettingsEntity(),
    val storageBytes: Long = 0L,
    val feedbackMessage: String? = null,
    val availableUpdate: AppUpdateInfo? = null,
    val updateDownloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    val photoGridColumns: Int = 2,
    val plansCalendarMonthView: Boolean = false,
    val pendingFolderInspection: DaySpaceRepository.FolderInspectionResult? = null,
    val hiddenHomeFeedKeys: Set<String> = emptySet(),
    val pendingSharePayload: IncomingSharePayload? = null,
    val focusSession: FocusSessionState? = null,
    val reduceMotion: Boolean = false,
    val celebrationCounter: Int = 0,
    val activeHomePage: Int = 1,
    val customSpaces: List<CustomHomeSpace> = emptyList()
) {
    val isEnglish: Boolean get() = settings.language == AppLanguage.EN.code
    val effectiveFeedPostsCount: Int get() = maxOf(totalFeedPostsCount, feedPosts.size)
    val effectivePhotosCount: Int get() = maxOf(totalCollectionImagesCount, collectionImages.size)
    val effectiveNotesCount: Int get() = maxOf(totalNotesCount, notes.size)
    val hasMoreFeedPosts: Boolean get() = totalFeedPostsCount > feedPosts.size
    val hasMorePhotos: Boolean get() = totalCollectionImagesCount > collectionImages.size
    val hasMoreNotes: Boolean get() = totalNotesCount > notes.size
}

class DaySpaceViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = DaySpaceRepository(application)
    private val uiPrefs = application.getSharedPreferences("dayspace_ui_prefs", Context.MODE_PRIVATE)
    private val initialHasPinLockHint = uiPrefs.getBoolean("has_pin_lock", false)

    private val _selectedTab = MutableStateFlow(MainTab.HOME)
    private val _openFolder = MutableStateFlow<UtilityFolderType?>(null)
    private val _activeJournalTarget = MutableStateFlow<JournalEditorTarget?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _goChatMessages = MutableStateFlow<List<GoChatMessage>>(emptyList())
    val goChatMessages: StateFlow<List<GoChatMessage>> = _goChatMessages.asStateFlow()
    private val _goProfile = MutableStateFlow(GoUserProfile())
    val goProfile: StateFlow<GoUserProfile> = _goProfile.asStateFlow()
    private val _isSearchActive = MutableStateFlow(false)
    private val _isCreateSheetOpen = MutableStateFlow(false)
    private val _isAccountSheetOpen = MutableStateFlow(false)
    private val _isPinUnlocked = MutableStateFlow(false)
    private val _isSettingsLoaded = MutableStateFlow(false)
    private val _feedbackMessage = MutableStateFlow<String?>(null)
    private val _storageBytes = MutableStateFlow(0L)
    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    private val _updateDownloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    private val _isUpdateDialogOpen = MutableStateFlow(false)
    val isUpdateDialogOpen: kotlinx.coroutines.flow.StateFlow<Boolean> = _isUpdateDialogOpen
    private val _notebookData = MutableStateFlow(NotebookBookData())
    val notebookData: StateFlow<NotebookBookData> = _notebookData
    private val _activeNotebook = MutableStateFlow<NotebookKind?>(null)
    val activeNotebook: StateFlow<NotebookKind?> = _activeNotebook
    private val _photoGridColumns = MutableStateFlow(uiPrefs.getInt("photo_grid_columns", 2).coerceIn(2, 4))
    private val _plansCalendarMonthView = MutableStateFlow(uiPrefs.getBoolean("plans_calendar_month_view", false))
    private val _pendingFolderInspection = MutableStateFlow<DaySpaceRepository.FolderInspectionResult?>(null)
    private val _hiddenHomeFeedKeys = MutableStateFlow(
        uiPrefs.getStringSet("hidden_home_feed_keys", emptySet())?.toSet() ?: emptySet()
    )
    private val _pendingSharePayload = MutableStateFlow<IncomingSharePayload?>(null)
    private val _focusSession = MutableStateFlow<FocusSessionState?>(null)
    val focusSession: StateFlow<FocusSessionState?> = _focusSession.asStateFlow()
    private val _reduceMotion = MutableStateFlow(uiPrefs.getBoolean("reduce_motion", false))
    private val _celebrationCounter = MutableStateFlow(0)
    private val _activeHomePage = MutableStateFlow(1)
    private val _customSpaces = MutableStateFlow(
        CustomHomeSpaceCodec.decode(uiPrefs.getString("custom_home_spaces_json", null))
    )
    private val _apexState = MutableStateFlow(ApexUserState())
    val apexState: StateFlow<ApexUserState> = _apexState.asStateFlow()
    private val _flowSoundMode = MutableStateFlow(FlowSoundMode.OFF)
    val flowSoundMode: StateFlow<FlowSoundMode> = _flowSoundMode.asStateFlow()
    private val _flowSoundVolume = MutableStateFlow(0.7f)
    val flowSoundVolume: StateFlow<Float> = _flowSoundVolume.asStateFlow()
    private val _pendingWidgetAction = MutableStateFlow<String?>(null)
    val pendingWidgetAction: StateFlow<String?> = _pendingWidgetAction.asStateFlow()
    private val soundscapeEngine = FlowSoundscapeEngine()
    private var focusTickerJob: Job? = null
    private var focusSegmentStartElapsedMs: Long = 0L
    private var focusAccumulatedBeforeSegmentSec: Int = 0
    private var lastUpdateCheckMillis = 0L
    @Volatile private var lastSyncedWidgetSnapshot: WidgetSnapshotData? = null
    private val _feedPostsLimit = MutableStateFlow(80)
    private val _photosLimit = MutableStateFlow(120)
    private val _notesLimit = MutableStateFlow(120)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val pagedFeedPosts = _feedPostsLimit.flatMapLatest { repo.observeFeedPosts(it) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val pagedPhotos = _photosLimit.flatMapLatest { repo.observeCollectionImages(it) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val pagedNotes = _notesLimit.flatMapLatest { repo.observeActiveNotes(it) }

    init {
        viewModelScope.launch {
            runCatching {
                val currentSettings = withContext(Dispatchers.IO) { repo.getSettingsOnce() }
                val hasPin = isValidSavedPin(currentSettings.pinCode)
                uiPrefs.edit().putBoolean("has_pin_lock", hasPin).apply()
                if (!hasPin) {
                    _isPinUnlocked.value = true
                }
                _isSettingsLoaded.value = true

                val profileDeferred = async(Dispatchers.IO) { GoProfileStorage.load(getApplication()) }
                val notebookDeferred = async(Dispatchers.IO) { NotebookStorage.load(getApplication()) }
                val apexDeferred = async(Dispatchers.IO) { ApexBehavioralStorage.load(getApplication()) }

                _goProfile.value = profileDeferred.await()
                _notebookData.value = notebookDeferred.await()
                _apexState.value = apexDeferred.await()

                withContext(Dispatchers.IO) {
                    DailyNotificationManager.scheduleAll(getApplication(), currentSettings)
                    delay(2_500L)
                    repo.completeExpiredDailyItems()
                    repo.seedHomeSpacesIfNeeded()
                    val nowMs = System.currentTimeMillis()
                    val lastCleanupMs = uiPrefs.getLong("last_orphan_cleanup_ms", 0L)
                    if (nowMs - lastCleanupMs >= 24L * 60L * 60L * 1000L) {
                        repo.cleanupOrphanedStorage()
                        uiPrefs.edit().putLong("last_orphan_cleanup_ms", nowMs).apply()
                    }
                    _storageBytes.value = repo.getImageStorageBytes()
                }
            }.onFailure {
                _isSettingsLoaded.value = true
            }
        }
        checkForAppUpdate(manual = false)
    }

    private val coreDataFlow = combine(
        combine(repo.tasks, repo.journals, pagedFeedPosts) { t, j, p -> Triple(t, j, p) },
        repo.goals,
        repo.habits,
        repo.habitRecords
    ) { (tasks, journals, feedPosts), goals, habits, records ->
        CoreData(tasks, journals, feedPosts, goals, habits, records)
    }

    private val secondaryDataFlow = combine(
        repo.calendarEvents,
        repo.collections,
        pagedPhotos,
        pagedNotes,
        repo.trashedNotes
    ) { events, collections, images, notes, trashed ->
        SecondaryData(events, collections, images, notes, trashed)
    }

    private val totalsFlow = combine(
        repo.totalFeedPostsCount,
        repo.totalCollectionImagesCount,
        repo.totalActiveNotesCount
    ) { feedCount, photosCount, notesCount ->
        Triple(feedCount, photosCount, notesCount)
    }

    private val uiFlagsFlow = combine(
        _selectedTab,
        _openFolder,
        _activeJournalTarget,
        _searchQuery,
        combine(
            _isSearchActive,
            _pendingSharePayload,
            _reduceMotion,
            combine(_celebrationCounter, _activeHomePage, _customSpaces) { c, page, spaces -> Triple(c, page, spaces) }
        ) { searchActive, sharePayload, reduceMotion, (celebrationCounter, activeHomePage, customSpaces) ->
            UiExtraFlags(searchActive, sharePayload, reduceMotion, celebrationCounter, activeHomePage, customSpaces)
        }
    ) { tab, folder, journalTarget, query, extra ->
        UiFlags(
            tab = tab,
            folder = folder,
            journalTarget = journalTarget,
            query = query,
            searchActive = extra.searchActive,
            pendingSharePayload = extra.pendingSharePayload,
            reduceMotion = extra.reduceMotion,
            celebrationCounter = extra.celebrationCounter,
            activeHomePage = extra.activeHomePage,
            customSpaces = extra.customSpaces
        )
    }

    private val modalFlagsFlow = combine(
        _isCreateSheetOpen,
        _isAccountSheetOpen,
        _isPinUnlocked,
        _isSettingsLoaded,
        combine(
            _feedbackMessage,
            _storageBytes,
            _availableUpdate,
            _updateDownloadState,
            combine(
                _photoGridColumns,
                _plansCalendarMonthView,
                _pendingFolderInspection,
                _hiddenHomeFeedKeys
            ) { cols, monthView, folder, hidden ->
                QuadFlags(cols, monthView, folder, hidden)
            }
        ) { f, s, u, d, quad ->
            ExtraFlags(f, s, u, d, quad.photoGridColumns, quad.plansCalendarMonthView, quad.pendingFolderInspection, quad.hiddenHomeFeedKeys)
        }
    ) { createOpen, accountOpen, pinUnlocked, settingsLoaded, extra ->
        ModalFlags(
            createOpen,
            accountOpen,
            pinUnlocked,
            settingsLoaded,
            extra.feedback,
            extra.storage,
            extra.update,
            extra.downloadState,
            extra.photoGridColumns,
            extra.plansCalendarMonthView,
            extra.pendingFolderInspection,
            extra.hiddenHomeFeedKeys
        )
    }

    val uiState: StateFlow<DaySpaceUiState> = combine(
        coreDataFlow,
        secondaryDataFlow,
        repo.expenses,
        combine(repo.settings, totalsFlow) { s, t -> s to t },
        combine(uiFlagsFlow, modalFlagsFlow) { u, m -> u to m }
    ) { core, sec, expenses, (settings, totals), (ui, modal) ->
        val (feedCount, photosCount, notesCount) = totals
        DaySpaceUiState(
            selectedTab = ui.tab,
            openFolder = ui.folder,
            activeJournalTarget = ui.journalTarget,
            searchQuery = ui.query,
            isSearchActive = ui.searchActive,
            isCreateSheetOpen = modal.createOpen,
            isAccountSheetOpen = modal.accountOpen,
            isPinLocked = modal.settingsLoaded && isValidSavedPin(settings.pinCode) && !modal.pinUnlocked,
            isSettingsLoaded = modal.settingsLoaded,
            hasPinLockHint = if (modal.settingsLoaded) isValidSavedPin(settings.pinCode) else initialHasPinLockHint,
            tasks = core.tasks,
            journals = core.journals,
            feedPosts = core.feedPosts,
            totalFeedPostsCount = feedCount,
            goals = core.goals,
            habits = core.habits,
            habitRecords = core.records,
            calendarEvents = sec.events,
            collections = sec.collections,
            collectionImages = sec.images,
            totalCollectionImagesCount = photosCount,
            notes = sec.notes,
            totalNotesCount = notesCount,
            trashedNotes = sec.trashed,
            expenses = expenses,
            settings = settings,
            storageBytes = modal.storage,
            feedbackMessage = modal.feedback,
            availableUpdate = modal.availableUpdate,
            updateDownloadState = modal.updateDownloadState,
            photoGridColumns = modal.photoGridColumns,
            plansCalendarMonthView = modal.plansCalendarMonthView,
            pendingFolderInspection = modal.pendingFolderInspection,
            hiddenHomeFeedKeys = modal.hiddenHomeFeedKeys,
            pendingSharePayload = ui.pendingSharePayload,
            reduceMotion = ui.reduceMotion,
            celebrationCounter = ui.celebrationCounter,
            activeHomePage = ui.activeHomePage,
            customSpaces = ui.customSpaces
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        DaySpaceUiState(hasPinLockHint = initialHasPinLockHint)
    )

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        if (tab != MainTab.FILES) _openFolder.value = null
    }

    fun openFolder(folder: UtilityFolderType?) {
        _selectedTab.value = MainTab.FILES
        _openFolder.value = folder
    }

    fun hideHomeFeedCard(key: String) {
        val updated = _hiddenHomeFeedKeys.value + key
        _hiddenHomeFeedKeys.value = updated
        // Pass a fresh copy because Android SharedPreferences mutates/caches returned StringSet instances.
        uiPrefs.edit().putStringSet("hidden_home_feed_keys", updated.toSet()).apply()
        postFeedback("Đã xóa tin khỏi Trang chủ", "Removed card from Home")
    }

    fun openJournalForDate(dateKey: String?) {
        _activeJournalTarget.value = dateKey?.let { JournalEditorTarget.NewForDate(it) }
    }

    fun openNewJournal(dateKey: String = LocalDate.now().toString()) {
        _activeJournalTarget.value = JournalEditorTarget.NewForDate(dateKey)
    }

    fun openExistingJournal(journal: DailyJournalEntity) {
        _activeJournalTarget.value = JournalEditorTarget.Existing(journal.id, journal.dateKey)
    }

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) _searchQuery.value = ""
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun loadMoreFeedPosts(step: Int = 80) {
        val current = _feedPostsLimit.value
        val total = uiState.value.totalFeedPostsCount
        if (current < total) {
            _feedPostsLimit.value = (current + step).coerceAtMost((total + step).coerceAtLeast(current + step))
        }
    }

    fun loadMorePhotos(step: Int = 120) {
        val current = _photosLimit.value
        val total = uiState.value.totalCollectionImagesCount
        if (current < total) {
            _photosLimit.value = (current + step).coerceAtMost((total + step).coerceAtLeast(current + step))
        }
    }

    fun loadMoreNotes(step: Int = 120) {
        val current = _notesLimit.value
        val total = uiState.value.totalNotesCount
        if (current < total) {
            _notesLimit.value = (current + step).coerceAtMost((total + step).coerceAtLeast(current + step))
        }
    }

    suspend fun searchGlobal(rawQuery: String): DaySpaceRepository.GlobalSearchResult =
        repo.searchAll(rawQuery)

    fun setCreateSheetOpen(open: Boolean) {
        _isCreateSheetOpen.value = open
    }

    fun setAccountSheetOpen(open: Boolean) {
        _isAccountSheetOpen.value = open
    }

    fun unlockPin() {
        _isPinUnlocked.value = true
    }

    fun lockPinIfConfigured() {
        if (isValidSavedPin(uiState.value.settings.pinCode)) {
            _isPinUnlocked.value = false
        }
    }

    fun setIncomingSharePayload(payload: IncomingSharePayload?) {
        _pendingSharePayload.value = payload
    }

    fun clearIncomingSharePayload() {
        _pendingSharePayload.value = null
    }

    fun setReduceMotion(enabled: Boolean) {
        _reduceMotion.value = enabled
        uiPrefs.edit().putBoolean("reduce_motion", enabled).apply()
    }

    fun triggerCelebration() {
        _celebrationCounter.value += 1
    }

    fun setActiveHomePage(page: Int) {
        _activeHomePage.value = page.coerceAtLeast(1)
        _selectedTab.value = MainTab.HOME
    }

    fun openNotebook(kind: NotebookKind?) {
        _activeNotebook.value = kind
    }

    fun addNotebookEntry(
        kind: NotebookKind,
        title: String,
        body: String,
        insertAfterEntryId: Long? = null
    ) {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanBody.isEmpty() && cleanTitle.isEmpty()) return
        val cur = _notebookData.value
        val now = System.currentTimeMillis()
        fun insertEntry(
            entries: List<NotebookEntry>,
            trailingBlank: Boolean
        ): Pair<List<NotebookEntry>, Boolean> {
            val nextId = maxOf(now, (entries.maxOfOrNull { it.id } ?: 0L) + 1L)
            val anchorIdx = if (insertAfterEntryId != null) {
                entries.indexOfFirst { it.id == insertAfterEntryId }
            } else -1
            if (anchorIdx >= 0) {
                val inserted = NotebookEntry(
                    id = nextId,
                    timestampMillis = now,
                    title = cleanTitle,
                    body = cleanBody,
                    startsNewPage = false
                )
                val nextList = entries.toMutableList().apply { add(anchorIdx + 1, inserted) }
                return nextList to trailingBlank
            }
            val appended = NotebookEntry(
                id = nextId,
                timestampMillis = now,
                title = cleanTitle,
                body = cleanBody,
                startsNewPage = trailingBlank
            )
            return (entries + appended) to false
        }

        val updated = when (kind) {
            NotebookKind.JOURNAL -> {
                val (nextEntries, nextBlank) = insertEntry(cur.journalEntries, cur.journalTrailingBlankPage)
                cur.copy(journalEntries = nextEntries, journalTrailingBlankPage = nextBlank)
            }
            NotebookKind.NOTE -> {
                val (nextEntries, nextBlank) = insertEntry(cur.noteEntries, cur.noteTrailingBlankPage)
                cur.copy(noteEntries = nextEntries, noteTrailingBlankPage = nextBlank)
            }
        }
        _notebookData.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            NotebookStorage.save(getApplication(), updated)
        }
    }

    fun startNewNotebookPage(kind: NotebookKind) {
        val cur = _notebookData.value
        val updated = when (kind) {
            NotebookKind.JOURNAL -> if (cur.journalEntries.isEmpty()) cur else cur.copy(journalTrailingBlankPage = true)
            NotebookKind.NOTE -> if (cur.noteEntries.isEmpty()) cur else cur.copy(noteTrailingBlankPage = true)
        }
        _notebookData.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            NotebookStorage.save(getApplication(), updated)
        }
    }

    fun deleteNotebookEntry(kind: NotebookKind, entryId: Long) {
        val cur = _notebookData.value
        val updated = when (kind) {
            NotebookKind.JOURNAL -> {
                val remaining = cur.journalEntries.filterNot { it.id == entryId }
                cur.copy(
                    journalEntries = remaining,
                    journalTrailingBlankPage = if (remaining.isEmpty()) false else cur.journalTrailingBlankPage,
                    journalImages = cur.journalImages.map { img ->
                        if (img.targetEntryId == entryId) img.copy(targetEntryId = null) else img
                    }
                )
            }
            NotebookKind.NOTE -> {
                val remaining = cur.noteEntries.filterNot { it.id == entryId }
                cur.copy(
                    noteEntries = remaining,
                    noteTrailingBlankPage = if (remaining.isEmpty()) false else cur.noteTrailingBlankPage,
                    noteImages = cur.noteImages.map { img ->
                        if (img.targetEntryId == entryId) img.copy(targetEntryId = null) else img
                    }
                )
            }
        }
        _notebookData.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            NotebookStorage.save(getApplication(), updated)
        }
    }

    fun updateNotebookEntry(kind: NotebookKind, entryId: Long, title: String, body: String) {
        val cleanBody = body.trim()
        val cleanTitle = title.trim()
        if (cleanBody.isEmpty() && cleanTitle.isEmpty()) return
        val cur = _notebookData.value
        val updated = when (kind) {
            NotebookKind.JOURNAL -> cur.copy(
                journalEntries = cur.journalEntries.map { e ->
                    if (e.id == entryId) e.copy(title = cleanTitle, body = cleanBody) else e
                }
            )
            NotebookKind.NOTE -> cur.copy(
                noteEntries = cur.noteEntries.map { e ->
                    if (e.id == entryId) e.copy(title = cleanTitle, body = cleanBody) else e
                }
            )
        }
        _notebookData.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            NotebookStorage.save(getApplication(), updated)
        }
    }

    fun saveNotebookImage(kind: NotebookKind, image: NotebookImageAttachment) {
        val cur = _notebookData.value
        val updated = when (kind) {
            NotebookKind.JOURNAL -> {
                val exists = cur.journalImages.any { it.id == image.id }
                val nextList = if (exists) {
                    cur.journalImages.map { if (it.id == image.id) image else it }
                } else {
                    cur.journalImages + image
                }
                cur.copy(journalImages = nextList)
            }
            NotebookKind.NOTE -> {
                val exists = cur.noteImages.any { it.id == image.id }
                val nextList = if (exists) {
                    cur.noteImages.map { if (it.id == image.id) image else it }
                } else {
                    cur.noteImages + image
                }
                cur.copy(noteImages = nextList)
            }
        }
        _notebookData.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            NotebookStorage.save(getApplication(), updated)
        }
    }

    fun deleteNotebookImage(kind: NotebookKind, imageId: Long) {
        val cur = _notebookData.value
        val target = when (kind) {
            NotebookKind.JOURNAL -> cur.journalImages.firstOrNull { it.id == imageId }
            NotebookKind.NOTE -> cur.noteImages.firstOrNull { it.id == imageId }
        }
        val updated = when (kind) {
            NotebookKind.JOURNAL -> cur.copy(journalImages = cur.journalImages.filterNot { it.id == imageId })
            NotebookKind.NOTE -> cur.copy(noteImages = cur.noteImages.filterNot { it.id == imageId })
        }
        _notebookData.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            NotebookStorage.save(getApplication(), updated)
            target?.imagePath?.let { path ->
                runCatching { java.io.File(path).delete() }
            }
            _storageBytes.value = repo.getImageStorageBytes()
        }
    }

    fun createCustomHomeSpace(
        name: String,
        purpose: CustomSpacePurpose,
        letter: CustomGestureLetter
    ) {
        val existing = _customSpaces.value.filterNot { it.gestureLetter == letter }
        val nextId = ((_customSpaces.value.maxOfOrNull { it.spaceId } ?: 99) + 1).coerceAtLeast(100)
        val created = CustomHomeSpace(
            spaceId = nextId,
            name = name,
            purpose = purpose,
            gestureLetter = letter
        )
        val updated = existing + created
        _customSpaces.value = updated
        uiPrefs.edit().putString("custom_home_spaces_json", CustomHomeSpaceCodec.encode(updated)).apply()
        setActiveHomePage(nextId)
        postFeedback(
            "Đã tạo trang '$name' (vẽ ${letter.letter} để mở)",
            "Created page '$name' (draw ${letter.letter} to open)"
        )
    }

    fun deleteCustomHomeSpace(spaceId: Int) {
        val updated = _customSpaces.value.filterNot { it.spaceId == spaceId }
        _customSpaces.value = updated
        uiPrefs.edit().putString("custom_home_spaces_json", CustomHomeSpaceCodec.encode(updated)).apply()
        if (_activeHomePage.value == spaceId) {
            _activeHomePage.value = 1
        }
        postFeedback("Đã xóa trang tùy chỉnh", "Deleted custom page")
    }

    fun startFocusSession(
        task: TaskEntity?,
        durationMinutes: Int = 25,
        isStopwatch: Boolean = false,
        temptationReward: String = ""
    ) {
        val safeMinutes = durationMinutes.coerceIn(1, 180)
        focusTickerJob?.cancel()
        focusAccumulatedBeforeSegmentSec = 0
        focusSegmentStartElapsedMs = SystemClock.elapsedRealtime()
        if (temptationReward.isNotBlank() || _apexState.value.activeTemptationReward.isNotBlank()) {
            val updatedApex = _apexState.value.copy(activeTemptationReward = temptationReward.trim())
            _apexState.value = updatedApex
            persistApexState(updatedApex)
        }
        val initial = FocusSessionState(
            taskId = task?.id,
            taskTitle = task?.title ?: "Deep Work",
            targetSeconds = safeMinutes * 60,
            elapsedSeconds = 0,
            isRunning = true,
            isStopwatch = isStopwatch
        )
        _focusSession.value = initial
        if (_flowSoundMode.value != FlowSoundMode.OFF) {
            soundscapeEngine.setVolume(_flowSoundVolume.value)
            soundscapeEngine.setMode(_flowSoundMode.value)
        }
        launchFocusTicker()
    }

    fun toggleFocusPause() {
        val current = _focusSession.value ?: return
        if (current.isRunning) {
            focusTickerJob?.cancel()
            soundscapeEngine.stop()
            val segSec = ((SystemClock.elapsedRealtime() - focusSegmentStartElapsedMs) / 1000L).toInt().coerceAtLeast(0)
            val totalElapsed = focusAccumulatedBeforeSegmentSec + segSec
            focusAccumulatedBeforeSegmentSec = totalElapsed
            _focusSession.value = current.copy(elapsedSeconds = totalElapsed, isRunning = false)
        } else {
            focusAccumulatedBeforeSegmentSec = current.elapsedSeconds
            focusSegmentStartElapsedMs = SystemClock.elapsedRealtime()
            _focusSession.value = current.copy(isRunning = true)
            if (_flowSoundMode.value != FlowSoundMode.OFF) {
                soundscapeEngine.setMode(_flowSoundMode.value)
            }
            launchFocusTicker()
        }
    }

    fun stopFocusSession(saveProgress: Boolean = true) {
        focusTickerJob?.cancel()
        soundscapeEngine.stop()
        _flowSoundMode.value = FlowSoundMode.OFF
        val current = _focusSession.value ?: return
        val totalElapsed = if (current.isRunning) {
            val segSec = ((SystemClock.elapsedRealtime() - focusSegmentStartElapsedMs) / 1000L).toInt().coerceAtLeast(0)
            focusAccumulatedBeforeSegmentSec + segSec
        } else {
            current.elapsedSeconds
        }
        _focusSession.value = null
        val loggedMinutes = totalElapsed / 60
        if (saveProgress && loggedMinutes > 0) {
            val isCompletedBloom = current.isStopwatch || totalElapsed >= (current.targetSeconds / 2)
            recordSanctuaryBloom(title = current.taskTitle, minutes = loggedMinutes, completed = isCompletedBloom)
        }
        if (saveProgress && loggedMinutes > 0 && current.taskId != null && current.taskId > 0L) {
            viewModelScope.launch {
                repo.addTaskFocusMinutes(current.taskId, loggedMinutes)
                postFeedback(
                    "Đã lưu ${loggedMinutes} phút Deep Work cho \"${current.taskTitle}\"",
                    "Saved $loggedMinutes min of Deep Work for \"${current.taskTitle}\""
                )
            }
        } else if (saveProgress && loggedMinutes > 0) {
            postFeedback(
                "Đã hoàn thành phiên Deep Work (${loggedMinutes} phút)",
                "Completed Deep Work session ($loggedMinutes min)"
            )
        }
    }

    private fun launchFocusTicker() {
        focusTickerJob?.cancel()
        focusTickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                val current = _focusSession.value ?: break
                if (!current.isRunning) break
                val segSec = ((SystemClock.elapsedRealtime() - focusSegmentStartElapsedMs) / 1000L).toInt().coerceAtLeast(0)
                val totalElapsed = focusAccumulatedBeforeSegmentSec + segSec
                if (!current.isStopwatch && totalElapsed >= current.targetSeconds) {
                    val completedMinutes = (current.targetSeconds / 60).coerceAtLeast(1)
                    val rewardNote = _apexState.value.activeTemptationReward
                    soundscapeEngine.stop()
                    _flowSoundMode.value = FlowSoundMode.OFF
                    _focusSession.value = null
                    if (rewardNote.isNotBlank()) {
                        val cleared = _apexState.value.copy(activeTemptationReward = "")
                        _apexState.value = cleared
                        persistApexState(cleared)
                    }
                    recordSanctuaryBloom(title = current.taskTitle, minutes = completedMinutes, completed = true)
                    if (current.taskId != null && current.taskId > 0L) {
                        repo.addTaskFocusMinutes(current.taskId, completedMinutes)
                    }
                    DailyNotificationManager.showFocusCompleteNotification(
                        context = getApplication(),
                        taskTitle = current.taskTitle,
                        minutes = completedMinutes
                    )
                    triggerCelebration()
                    if (rewardNote.isNotBlank()) {
                        postFeedback(
                            "Hoàn thành ${completedMinutes}p! Giờ hãy tận hưởng: $rewardNote",
                            "Finished ${completedMinutes}m! Enjoy your reward: $rewardNote"
                        )
                    } else {
                        postFeedback(
                            "Hoàn thành phiên Deep Work ($completedMinutes phút)!",
                            "Deep Work session completed ($completedMinutes min)!"
                        )
                    }
                    break
                } else {
                    _focusSession.value = current.copy(elapsedSeconds = totalElapsed)
                }
            }
        }
    }

    fun cycleFlowSoundMode() {
        val entries = FlowSoundMode.entries
        val next = entries[(entries.indexOf(_flowSoundMode.value) + 1) % entries.size]
        setFlowSoundMode(next)
    }

    fun setFlowSoundMode(mode: FlowSoundMode) {
        _flowSoundMode.value = mode
        if (_focusSession.value?.isRunning == true || mode == FlowSoundMode.OFF) {
            soundscapeEngine.setMode(mode)
        }
    }

    fun setFlowSoundVolume(volume: Float) {
        val clamped = volume.coerceIn(0.1f, 1.0f)
        _flowSoundVolume.value = clamped
        soundscapeEngine.setVolume(clamped)
    }

    fun setMorningEnergy(dateKey: String, level: Int) {
        val safeLevel = level.coerceIn(-1, 1)
        val current = _apexState.value
        val updated = current.copy(
            morningEnergyByDate = (current.morningEnergyByDate + (dateKey to safeLevel))
                .entries.toList().takeLast(30).associate { it.toPair() }
        )
        _apexState.value = updated
        persistApexState(updated)
    }

    fun logMoodEmotion(dateKey: String, word: EmotionWord) {
        val current = _apexState.value
        val entry = MoodCheckInEntry(
            id = UUID.randomUUID().toString(),
            dateKey = dateKey,
            emotionId = word.id,
            quadrant = word.quadrant,
            timestampMillis = System.currentTimeMillis()
        )
        val filtered = current.moodLogs.filterNot { it.dateKey == dateKey }
        val updated = current.copy(moodLogs = (filtered + entry).takeLast(120))
        _apexState.value = updated
        persistApexState(updated)
        postFeedback(
            "Đã ghi nhận tâm trạng: ${word.labelVi}",
            "Logged mood: ${word.labelEn}"
        )
    }

    fun createUlyssesPact(type: UlyssesPactType, stakeXp: Int) {
        val current = _apexState.value
        if (current.ulyssesPacts.any { it.status == UlyssesPactStatus.ACTIVE }) return
        val safeStake = stakeXp.coerceIn(25, 200)
        val start = LocalDate.now()
        val end = start.plusDays((type.durationDays - 1).toLong())
        val pact = UlyssesPact(
            id = UUID.randomUUID().toString(),
            type = type,
            stakeXp = safeStake,
            rewardXp = safeStake * 2,
            startDateKey = start.toString(),
            endDateKey = end.toString(),
            status = UlyssesPactStatus.ACTIVE
        )
        val updated = current.copy(
            bonusXp = (current.bonusXp - safeStake).coerceAtLeast(0),
            ulyssesPacts = (current.ulyssesPacts + pact).takeLast(40)
        )
        _apexState.value = updated
        persistApexState(updated)
        triggerCelebration()
        postFeedback(
            "Đã ký ${type.titleVi} (Cược $safeStake XP)",
            "Signed ${type.titleEn} (Stake $safeStake XP)"
        )
    }

    fun settleUlyssesPactsIfNeeded(
        habitRecords: List<HabitRecordEntity>,
        journals: List<DailyJournalEntity>,
        today: LocalDate = LocalDate.now()
    ) {
        val current = _apexState.value
        if (current.ulyssesPacts.none { it.status == UlyssesPactStatus.ACTIVE }) return
        var wonXp = 0
        var changed = false
        val settled = current.ulyssesPacts.map { pact ->
            if (pact.status != UlyssesPactStatus.ACTIVE) {
                pact
            } else {
                val (_, nextStatus) = ApexBehavioralEngine.evaluateUlyssesPactProgress(
                    pact = pact,
                    habitRecords = habitRecords,
                    journals = journals,
                    sanctuaryBlooms = current.sanctuaryBlooms,
                    today = today
                )
                if (nextStatus != UlyssesPactStatus.ACTIVE) {
                    changed = true
                    if (nextStatus == UlyssesPactStatus.WON) wonXp += pact.rewardXp
                    pact.copy(status = nextStatus)
                } else pact
            }
        }
        if (changed) {
            val updated = current.copy(
                bonusXp = current.bonusXp + wonXp,
                ulyssesPacts = settled
            )
            _apexState.value = updated
            persistApexState(updated)
            if (wonXp > 0) {
                triggerCelebration()
                postFeedback(
                    "Thắng Khế Ước Cam Kết! (+$wonXp XP)",
                    "Ulysses Pact Won! (+$wonXp XP)"
                )
            }
        }
    }

    fun claimPhoenixRecovery(dateKey: String, bonusXp: Int) {
        val current = _apexState.value
        if (dateKey in current.phoenixRecoveredDates) return
        val updated = current.copy(
            bonusXp = current.bonusXp + bonusXp.coerceAtLeast(0),
            phoenixRecoveredDates = current.phoenixRecoveredDates + dateKey
        )
        _apexState.value = updated
        persistApexState(updated)
        triggerCelebration()
        postFeedback(
            "Phượng Hoàng Tái Khởi thành công! (+${bonusXp} XP)",
            "Phoenix Restart claimed! (+${bonusXp} XP)"
        )
    }

    fun onWidgetActionReceived(action: String) {
        _pendingWidgetAction.value = action
    }

    fun consumeWidgetAction() {
        _pendingWidgetAction.value = null
    }

    fun claimDailyMysteryChest(dateKey: String): MysteryChestReward? {
        val current = _apexState.value
        if (dateKey in current.claimedChestDates) return current.lastChestReward
        val reward = ApexBehavioralEngine.rollMysteryChestReward(dateKey, System.currentTimeMillis())
        val extraBlooms = if (reward.type == MysteryRewardType.SANCTUARY_SEED) {
            current.sanctuaryBlooms + SanctuaryBloom(
                id = UUID.randomUUID().toString(),
                dateKey = dateKey,
                title = reward.titleVi,
                minutes = 0,
                species = SanctuarySpecies.AURORA_CRYSTAL,
                completed = true,
                createdAtMillis = System.currentTimeMillis()
            )
        } else {
            current.sanctuaryBlooms
        }
        val updated = current.copy(
            bonusXp = current.bonusXp + reward.xpBonus,
            bonusShields = current.bonusShields + if (reward.type == MysteryRewardType.BONUS_SHIELD) 1 else 0,
            claimedChestDates = current.claimedChestDates + dateKey,
            lastChestReward = reward,
            sanctuaryBlooms = extraBlooms
        )
        _apexState.value = updated
        persistApexState(updated)
        triggerCelebration()
        postFeedback(reward.titleVi, reward.titleEn)
        return reward
    }

    fun createTimeCapsule(title: String, message: String, lockDays: Int) {
        val now = System.currentTimeMillis()
        val safeDays = lockDays.coerceIn(1, 3650)
        val entry = TimeCapsuleEntry(
            id = UUID.randomUUID().toString(),
            title = title,
            message = message,
            createdAtMillis = now,
            unlockAtMillis = now + safeDays * 86_400_000L
        )
        val current = _apexState.value
        val updated = current.copy(timeCapsules = current.timeCapsules + entry)
        _apexState.value = updated
        persistApexState(updated)
        triggerCelebration()
        postFeedback(
            "Đã đóng dấu sáp niêm phong thư ($safeDays ngày)",
            "Time capsule wax-sealed for $safeDays days"
        )
    }

    fun openTimeCapsule(id: String) {
        val current = _apexState.value
        val now = System.currentTimeMillis()
        val updated = current.copy(
            timeCapsules = current.timeCapsules.map { cap ->
                if (cap.id == id && cap.openedAtMillis == null && ApexBehavioralEngine.isTimeCapsuleUnlocked(cap, now)) {
                    cap.copy(openedAtMillis = now)
                } else cap
            }
        )
        _apexState.value = updated
        persistApexState(updated)
        triggerCelebration()
    }

    fun replyTimeCapsule(id: String, reply: String) {
        val current = _apexState.value
        val updated = current.copy(
            timeCapsules = current.timeCapsules.map { cap ->
                if (cap.id == id) cap.copy(reflectionReply = reply) else cap
            }
        )
        _apexState.value = updated
        persistApexState(updated)
        postFeedback("Đã lưu hồi âm vượt thời gian", "Saved reply to past self")
    }

    private fun recordSanctuaryBloom(title: String, minutes: Int, completed: Boolean) {
        val current = _apexState.value
        val bloom = SanctuaryBloom(
            id = UUID.randomUUID().toString(),
            dateKey = LocalDate.now().toString(),
            title = title,
            minutes = minutes,
            species = ApexBehavioralEngine.pickSpeciesForDuration(minutes, current.sanctuaryBlooms.size),
            completed = completed,
            createdAtMillis = System.currentTimeMillis()
        )
        val updated = current.copy(sanctuaryBlooms = (current.sanctuaryBlooms + bloom).takeLast(180))
        _apexState.value = updated
        persistApexState(updated)
    }

    private fun persistApexState(state: ApexUserState) {
        viewModelScope.launch(Dispatchers.IO) {
            ApexBehavioralStorage.save(getApplication(), state)
        }
    }

    fun syncHomeWidgets(
        progressPercent: Int,
        topStreak: Int,
        moodLabelVi: String,
        moodLabelEn: String,
        topTasks: List<String>,
        nextCapsuleDays: Int?,
        isEnglish: Boolean
    ) {
        val snapshot = WidgetSnapshotData(
            progressPercent = progressPercent,
            topStreak = topStreak,
            moodLabelVi = moodLabelVi,
            moodLabelEn = moodLabelEn,
            topTasks = topTasks,
            nextCapsuleDays = nextCapsuleDays,
            isEnglish = isEnglish
        )
        if (lastSyncedWidgetSnapshot == snapshot) return
        lastSyncedWidgetSnapshot = snapshot
        viewModelScope.launch(Dispatchers.IO) {
            ApexBehavioralStorage.saveWidgetSnapshot(
                context = getApplication(),
                snapshot = snapshot
            )
            refreshAllContinentalWidgets(getApplication())
        }
    }

    override fun onCleared() {
        soundscapeEngine.release()
        super.onCleared()
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun checkForAppUpdate(manual: Boolean = false) {
        val now = System.currentTimeMillis()
        if (manual && _availableUpdate.value != null) {
            _isUpdateDialogOpen.value = true
            return
        }
        if (!manual && (_availableUpdate.value != null || now - lastUpdateCheckMillis < 30_000L)) {
            return
        }
        lastUpdateCheckMillis = now
        viewModelScope.launch {
            when (val result = AppUpdateManager.checkForUpdate(getApplication())) {
                is UpdateCheckResult.Available -> {
                    _availableUpdate.value = result.info
                    if (manual) {
                        _isUpdateDialogOpen.value = true
                    }
                    startSilentUpdateDownload(result.info, autoPromptInstall = false)
                }
                UpdateCheckResult.UpToDate -> {
                    if (manual) postFeedback("Bạn đang dùng phiên bản mới nhất", "You are using the latest version")
                }
                UpdateCheckResult.Failed -> {
                    if (manual) postFeedback(
                        "Không thể kiểm tra cập nhật. Hãy kiểm tra kết nối mạng.",
                        "Unable to check for updates. Please check your internet connection."
                    )
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _isUpdateDialogOpen.value = false
    }

    private fun startSilentUpdateDownload(update: AppUpdateInfo, autoPromptInstall: Boolean) {
        val current = _updateDownloadState.value
        if (current is UpdateDownloadState.Downloading || current is UpdateDownloadState.ReadyToInstall) return
        viewModelScope.launch {
            _updateDownloadState.value = UpdateDownloadState.Downloading(0)
            AppUpdateManager.downloadApk(
                context = getApplication(),
                apkUrl = update.apkUrl,
                expectedSha256 = update.sha256,
                onProgress = { pct -> _updateDownloadState.value = UpdateDownloadState.Downloading(pct) }
            ).onSuccess { apkFile ->
                _updateDownloadState.value = UpdateDownloadState.ReadyToInstall(apkFile)
                if (autoPromptInstall) {
                    val launched = AppUpdateManager.installApk(getApplication(), apkFile)
                    if (!launched) {
                        postFeedback(
                            "Vui lòng bật quyền cài đặt ứng dụng từ nguồn này rồi nhấn Cài đặt",
                            "Please allow app installation from this source and tap Install"
                        )
                    }
                } else {
                    postFeedback(
                        "Đã tải xong bản mới v${update.versionName}! Chạm chuông thông báo để cài đặt.",
                        "Downloaded v${update.versionName}! Tap the notification bell to install."
                    )
                }
            }.onFailure { err ->
                _updateDownloadState.value = UpdateDownloadState.Error(err.message ?: "Tải xuống thất bại")
            }
        }
    }

    fun startUpdateDownloadOrInstall() {
        val update = _availableUpdate.value ?: return
        val currentDownload = _updateDownloadState.value
        if (currentDownload is UpdateDownloadState.Downloading) return
        if (currentDownload is UpdateDownloadState.ReadyToInstall) {
            val launched = AppUpdateManager.installApk(getApplication(), currentDownload.apkFile)
            if (!launched) {
                postFeedback(
                    "Vui lòng bật quyền cài đặt ứng dụng từ nguồn này rồi nhấn Cài đặt lại",
                    "Please allow app installation from this source and tap Install again"
                )
            }
            return
        }
        startSilentUpdateDownload(update, autoPromptInstall = true)
    }

    private fun postFeedback(msg: String) {
        _feedbackMessage.value = msg
    }

    private fun postFeedback(vi: String, en: String) {
        _feedbackMessage.value = if (uiState.value.isEnglish) en else vi
    }

    // Tasks
    fun saveTask(task: TaskEntity) {
        viewModelScope.launch {
            repo.upsertTask(task)
            postFeedback("Đã lưu công việc", "Task saved")
        }
    }

    fun toggleTaskDone(task: TaskEntity) {
        viewModelScope.launch {
            val nextStatus = if (task.status == TaskStatus.DONE.name) TaskStatus.TODO.name else TaskStatus.DONE.name
            repo.upsertTask(task.copy(status = nextStatus))
            if (nextStatus == TaskStatus.DONE.name) {
                val allTasks = uiState.value.tasks
                val remainingOpen = allTasks.count { it.id != task.id && it.status != TaskStatus.DONE.name && it.status != TaskStatus.FAILED.name }
                if (allTasks.isNotEmpty() && remainingOpen == 0) {
                    triggerCelebration()
                }
            }
        }
    }

    fun toggleTaskImportant(task: TaskEntity) {
        viewModelScope.launch {
            repo.upsertTask(task.copy(isImportant = !task.isImportant))
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repo.deleteTask(task)
            postFeedback("Đã xóa công việc", "Task deleted")
        }
    }

    // Journals
    suspend fun saveJournalSuspending(journal: DailyJournalEntity, showToast: Boolean = false): Long {
        val savedId = repo.upsertJournal(journal)
        if (journal.id == 0L && savedId > 0L) {
            val current = _activeJournalTarget.value
            if (current is JournalEditorTarget.NewForDate && current.dateKey == journal.dateKey) {
                _activeJournalTarget.value = JournalEditorTarget.Existing(savedId, journal.dateKey)
            }
        }
        if (showToast) postFeedback("Đã lưu nhật ký ngày ${journal.dateKey}", "Saved journal for ${journal.dateKey}")
        return savedId
    }

    fun saveJournal(journal: DailyJournalEntity, showToast: Boolean = false) {
        viewModelScope.launch {
            saveJournalSuspending(journal, showToast)
        }
    }

    fun deleteJournal(journal: DailyJournalEntity) {
        viewModelScope.launch {
            repo.deleteJournal(journal)
            _storageBytes.value = repo.getImageStorageBytes()
            val current = _activeJournalTarget.value
            if (current is JournalEditorTarget.Existing && current.journalId == journal.id) {
                _activeJournalTarget.value = JournalEditorTarget.NewForDate(journal.dateKey)
            }
            postFeedback("Đã xóa nhật ký ngày ${journal.dateKey}", "Deleted journal for ${journal.dateKey}")
        }
    }

    // Feed Posts
    fun saveFeedPost(post: FeedPostEntity) {
        viewModelScope.launch {
            val isNew = post.id == 0L
            val targetPost = if (isNew && post.spaceId == 1) {
                post.copy(spaceId = _activeHomePage.value)
            } else {
                post
            }
            repo.upsertFeedPost(targetPost)
            _storageBytes.value = repo.getImageStorageBytes()
            val pageLabelVi = when (targetPost.spaceId) {
                2 -> "Trang chủ 2"
                3 -> "Trang chủ 3"
                else -> "Trang chủ"
            }
            val pageLabelEn = when (targetPost.spaceId) {
                2 -> "Home 2"
                3 -> "Home 3"
                else -> "Home"
            }
            if (isNew) {
                postFeedback("Đã đăng tin lên $pageLabelVi", "Posted to $pageLabelEn")
            } else {
                postFeedback("Đã cập nhật bài đăng", "Post updated")
            }
        }
    }

    fun deleteFeedPost(post: FeedPostEntity) {
        viewModelScope.launch {
            repo.deleteFeedPost(post)
            _storageBytes.value = repo.getImageStorageBytes()
            postFeedback("Đã xóa bài đăng", "Post deleted")
        }
    }

    // Goals
    fun saveGoal(goal: GoalEntity) {
        viewModelScope.launch {
            val previous = uiState.value.goals.find { it.id == goal.id }
            val wasDone = previous != null && (previous.status == TaskStatus.DONE.name || previous.progressPercent >= 100)
            val isNowDone = goal.status == TaskStatus.DONE.name || goal.progressPercent >= 100
            repo.upsertGoal(goal)
            if (isNowDone && !wasDone) {
                triggerCelebration()
            }
            postFeedback("Đã lưu mục tiêu", "Goal saved")
        }
    }

    fun deleteGoal(goal: GoalEntity) {
        viewModelScope.launch {
            repo.deleteGoal(goal)
            postFeedback("Đã xóa mục tiêu", "Goal deleted")
        }
    }

    // Habits
    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch {
            repo.upsertHabit(habit)
            postFeedback("Đã lưu thói quen", "Habit saved")
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch {
            repo.deleteHabit(habit)
            postFeedback("Đã xóa thói quen", "Habit deleted")
        }
    }

    fun toggleHabitToday(habitId: Long, dateKey: String = LocalDate.now().toString(), isCurrentlyDone: Boolean) {
        viewModelScope.launch {
            repo.toggleHabitRecord(habitId, dateKey, isCurrentlyDone)
            if (!isCurrentlyDone) {
                val allHabits = uiState.value.habits
                if (allHabits.isNotEmpty()) {
                    val doneHabitIds = uiState.value.habitRecords
                        .filter { it.dateKey == dateKey && it.completed }
                        .map { it.habitId }
                        .toSet() + habitId
                    if (allHabits.all { it.id in doneHabitIds }) {
                        triggerCelebration()
                    }
                }
            }
        }
    }

    // Calendar Events
    fun saveEvent(event: CalendarEventEntity) {
        viewModelScope.launch {
            repo.upsertEvent(event)
            postFeedback("Đã lưu sự kiện", "Event saved")
        }
    }

    fun deleteEvent(event: CalendarEventEntity) {
        viewModelScope.launch {
            repo.deleteEvent(event)
            postFeedback("Đã xóa sự kiện", "Event deleted")
        }
    }

    // Collections & Images
    fun saveCollection(collection: CollectionEntity) {
        viewModelScope.launch {
            repo.upsertCollection(collection)
            postFeedback("Đã lưu bộ sưu tập", "Collection saved")
        }
    }

    fun deleteCollection(collection: CollectionEntity) {
        viewModelScope.launch {
            repo.deleteCollection(collection)
            _storageBytes.value = repo.getImageStorageBytes()
            postFeedback("Đã xóa bộ sưu tập", "Collection deleted")
        }
    }

    fun importImage(
        uri: Uri,
        title: String,
        description: String,
        tags: String,
        collectionId: Long?,
        cropSpec: ImageCropSpec? = null
    ) {
        viewModelScope.launch {
            val id = repo.importCollectionImage(uri, title, description, tags, collectionId, cropSpec = cropSpec)
            _storageBytes.value = repo.getImageStorageBytes()
            if (id != null) {
                postFeedback("Đã thêm ảnh vào Bộ sưu tập", "Photo added to Gallery")
            } else {
                postFeedback("Không thể đọc tệp ảnh", "Unable to read image file")
            }
        }
    }

    fun importMultipleImages(uris: List<Uri>, collectionId: Long?) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var imported = 0
            uris.forEach { uri ->
                val id = repo.importCollectionImage(uri, "", "", "", collectionId)
                if (id != null) imported++
            }
            _storageBytes.value = repo.getImageStorageBytes()
            if (imported > 0) {
                postFeedback("Đã thêm $imported ảnh vào Bộ sưu tập", "Added $imported photos to Gallery")
            } else {
                postFeedback("Không thể đọc các tệp ảnh đã chọn", "Unable to read selected image files")
            }
        }
    }

    fun setPhotoGridColumns(columns: Int) {
        val clamped = columns.coerceIn(2, 4)
        _photoGridColumns.value = clamped
        uiPrefs.edit().putInt("photo_grid_columns", clamped).apply()
    }

    fun setPlansCalendarMonthView(isMonthView: Boolean) {
        _plansCalendarMonthView.value = isMonthView
        uiPrefs.edit().putBoolean("plans_calendar_month_view", isMonthView).apply()
    }

    fun dismissFolderInspection() {
        _pendingFolderInspection.value = null
    }

    fun importFolderAsBoard(treeUri: Uri) {
        viewModelScope.launch {
            runCatching { repo.inspectFolderSubfolders(treeUri) }
                .onSuccess { inspection ->
                    if (inspection.subfolders.isEmpty()) {
                        confirmImportMergedFolder(treeUri)
                    } else {
                        _pendingFolderInspection.value = inspection
                    }
                }
                .onFailure {
                    postFeedback("Không thể đọc thư mục đã chọn", "Unable to read selected folder")
                }
        }
    }

    fun confirmImportMergedFolder(treeUri: Uri) {
        _pendingFolderInspection.value = null
        viewModelScope.launch {
            postFeedback("Đang nhập ảnh từ thư mục...", "Importing photos from folder...")
            runCatching { repo.importFolderAsBoard(treeUri) }
                .onSuccess { (folderName, count) ->
                    _storageBytes.value = repo.getImageStorageBytes()
                    if (count > 0) {
                        postFeedback(
                            "Đã tạo Bảng \"$folderName\" với $count ảnh",
                            "Created board \"$folderName\" with $count photos"
                        )
                    } else {
                        postFeedback(
                            "Không tìm thấy ảnh nào trong thư mục \"$folderName\"",
                            "No photos found in \"$folderName\""
                        )
                    }
                }
                .onFailure {
                    postFeedback("Không thể đọc thư mục đã chọn", "Unable to read selected folder")
                }
        }
    }

    fun confirmImportSelectedSubfolders(
        treeUri: Uri,
        selected: List<DaySpaceRepository.SubfolderEntry>
    ) {
        _pendingFolderInspection.value = null
        if (selected.isEmpty()) return
        viewModelScope.launch {
            postFeedback("Đang nhập ${selected.size} thư mục...", "Importing ${selected.size} folders...")
            runCatching { repo.importSelectedSubfolders(treeUri, selected) }
                .onSuccess { (boards, count) ->
                    _storageBytes.value = repo.getImageStorageBytes()
                    if (count > 0) {
                        postFeedback(
                            "Đã tạo $boards Bảng với tổng cộng $count ảnh",
                            "Created $boards boards with $count photos"
                        )
                    } else {
                        postFeedback(
                            "Không tìm thấy ảnh nào trong các thư mục đã chọn",
                            "No photos found in selected folders"
                        )
                    }
                }
                .onFailure {
                    postFeedback("Không thể nhập các thư mục đã chọn", "Unable to import selected folders")
                }
        }
    }

    suspend fun importRawImagePath(uri: Uri, cropSpec: ImageCropSpec? = null): String? {
        val path = repo.importRawImagePath(uri, cropSpec)
        _storageBytes.value = repo.getImageStorageBytes()
        return path
    }

    suspend fun cropExistingRawImage(path: String, cropSpec: ImageCropSpec): String? {
        val cropped = repo.cropExistingRawImage(path, cropSpec)
        _storageBytes.value = repo.getImageStorageBytes()
        return cropped
    }

    fun updateAvatarFromUri(uri: Uri) {
        viewModelScope.launch {
            val path = repo.updateAvatarFromUri(uri)
            _storageBytes.value = repo.getImageStorageBytes()
            if (path != null) {
                postFeedback("Đã cập nhật ảnh đại diện", "Profile photo updated")
            } else {
                postFeedback("Không thể đọc ảnh đại diện", "Unable to read profile photo")
            }
        }
    }

    fun clearAvatar() {
        viewModelScope.launch {
            repo.clearAvatar()
            _storageBytes.value = repo.getImageStorageBytes()
            postFeedback("Đã gỡ ảnh đại diện", "Profile photo removed")
        }
    }

    fun updateImage(image: CollectionImageEntity) {
        viewModelScope.launch {
            repo.updateCollectionImage(image)
        }
    }

    fun deleteImage(image: CollectionImageEntity) {
        viewModelScope.launch {
            repo.deleteCollectionImage(image)
            _storageBytes.value = repo.getImageStorageBytes()
            postFeedback("Đã xóa ảnh", "Photo deleted")
        }
    }

    // Notes & Utilities
    fun saveNote(note: NoteEntity) {
        viewModelScope.launch {
            repo.upsertNote(note)
            postFeedback("Đã lưu ghi chú", "Note saved")
        }
    }

    fun moveNoteToTrash(note: NoteEntity) {
        viewModelScope.launch {
            repo.moveNoteToTrash(note)
            postFeedback("Đã chuyển vào Thùng rác", "Moved to Trash")
        }
    }

    fun restoreNote(note: NoteEntity) {
        viewModelScope.launch {
            repo.restoreNote(note)
            postFeedback("Đã khôi phục", "Restored")
        }
    }

    fun deleteNotePermanently(note: NoteEntity) {
        viewModelScope.launch {
            repo.deleteNotePermanently(note)
            postFeedback("Đã xóa vĩnh viễn", "Permanently deleted")
        }
    }

    // Expenses
    fun saveExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repo.upsertExpense(expense)
            postFeedback("Đã lưu khoản thu/chi", "Transaction saved")
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repo.deleteExpense(expense)
            postFeedback("Đã xóa giao dịch", "Transaction deleted")
        }
    }

    // Settings, Backup, Clear Data
    fun updateSettings(transform: (AppSettingsEntity) -> AppSettingsEntity) {
        viewModelScope.launch {
            val current = repo.getSettingsOnce()
            val updated = transform(current)
            repo.updateSettings(updated)
            uiPrefs.edit().putBoolean("has_pin_lock", isValidSavedPin(updated.pinCode)).apply()
            DailyNotificationManager.scheduleAll(getApplication(), updated, forceReschedule = true)
        }
    }

    fun updatePinCode(rawPin: String) {
        val normalized = normalizePinInput(rawPin)
        if (normalized.isNotEmpty() && normalized.length != 6) return
        _isPinUnlocked.value = true
        viewModelScope.launch {
            val storedValue = if (normalized.isEmpty()) {
                ""
            } else {
                withContext(Dispatchers.Default) { PinSecurityHelper.hashPin(normalized) }
            }
            val current = repo.getSettingsOnce()
            val updated = current.copy(pinCode = storedValue)
            repo.updateSettings(updated)
            uiPrefs.edit().putBoolean("has_pin_lock", isValidSavedPin(storedValue)).apply()
            val isEn = current.language == AppLanguage.EN.code
            postFeedback(
                when {
                    isValidSavedPin(storedValue) -> if (isEn) "Security PIN saved" else "Đã bật khóa mật khẩu 6 số"
                    else -> if (isEn) "Security PIN removed" else "Đã hủy đặt mật khẩu"
                }
            )
        }
    }

    private fun buildGoSnapshot(): GoContextSnapshot {
        val st = uiState.value
        return GoContextSnapshot(
            profile = _goProfile.value,
            tasks = st.tasks,
            goals = st.goals,
            habits = st.habits,
            habitRecords = st.habitRecords,
            events = st.calendarEvents,
            notes = st.notes,
            expenses = st.expenses,
            home2Posts = st.feedPosts.filter { it.spaceId == 2 }
        )
    }

    fun updateGoProfile(profile: GoUserProfile) {
        _goProfile.value = profile
        viewModelScope.launch(Dispatchers.IO) {
            GoProfileStorage.save(getApplication(), profile)
        }
        _goChatMessages.value = listOf(GoAiEngine.buildGreeting(buildGoSnapshot()))
    }

    fun openGoChatIfEmpty() {
        if (_goChatMessages.value.isEmpty()) {
            _goChatMessages.value = listOf(GoAiEngine.buildGreeting(buildGoSnapshot()))
        }
    }

    fun sendGoMessage(rawQuery: String) {
        val clean = rawQuery.trim()
        if (clean.isEmpty()) return
        val baseId = maxOf(
            System.currentTimeMillis(),
            (_goChatMessages.value.lastOrNull()?.id ?: 0L) + 1L
        )
        val userMsg = GoChatMessage(
            id = baseId,
            isUser = true,
            text = clean
        )
        _goChatMessages.value = _goChatMessages.value + userMsg
        viewModelScope.launch {
            kotlinx.coroutines.delay(95L)
            val replyMsg = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                GoAiEngine.respond(clean, buildGoSnapshot()).copy(id = baseId + 1L)
            }
            _goChatMessages.value = _goChatMessages.value + replyMsg
        }
    }

    fun applyGoProposal(messageId: Long, proposal: GoActionProposal) {
        when (proposal) {
            is GoActionProposal.GoalQuiz, is GoActionProposal.HabitQuiz, is GoActionProposal.StartupIdeaRoulette,
            is GoActionProposal.MoodCheckInQuiz, is GoActionProposal.DailyRitualQuiz -> Unit
            is GoActionProposal.FocusChallenge -> {
                startFocusSession(
                    task = TaskEntity(title = proposal.suggestedTitle),
                    durationMinutes = 25,
                    isStopwatch = false
                )
            }
            is GoActionProposal.CreateGoal -> {
                val stepsJson = proposal.steps.map { GoalStepItem(title = it) }.toStepsJson()
                saveGoal(
                    GoalEntity(
                        title = proposal.title,
                        scope = proposal.scope.name,
                        startDate = proposal.startDateMillis,
                        endDate = proposal.endDateMillis,
                        stepsJson = stepsJson
                    )
                )
            }
            is GoActionProposal.CreateTask -> {
                saveTask(
                    TaskEntity(
                        title = proposal.title,
                        priority = proposal.priority.name,
                        dueDate = proposal.dueAtMillis
                    )
                )
            }
            is GoActionProposal.CompleteTask -> {
                val target = uiState.value.tasks.firstOrNull { it.id == proposal.taskId }
                if (target != null) {
                    toggleTaskDone(target)
                }
            }
            is GoActionProposal.CreateHabit -> {
                saveHabit(
                    HabitEntity(
                        title = proposal.title,
                        chartScope = proposal.chartScope
                    )
                )
            }
            is GoActionProposal.CheckHabitToday -> {
                toggleHabitToday(proposal.habitId, java.time.LocalDate.now().toString(), isCurrentlyDone = false)
            }
            is GoActionProposal.CreateEvent -> {
                saveEvent(
                    CalendarEventEntity(
                        title = proposal.title,
                        startMillis = proposal.startMillis,
                        endMillis = proposal.endMillis
                    )
                )
            }
            is GoActionProposal.CreateExpense -> {
                saveExpense(
                    ExpenseEntity(
                        title = proposal.title,
                        amount = proposal.amount,
                        category = proposal.category
                    )
                )
            }
            is GoActionProposal.CreateNote -> {
                saveNote(
                    NoteEntity(
                        title = proposal.title,
                        content = proposal.content
                    )
                )
            }
        }
        _goChatMessages.value = _goChatMessages.value.map { msg ->
            if (msg.id == messageId) msg.copy(proposalApplied = true) else msg
        }
    }

    fun clearGoChat() {
        _goChatMessages.value = listOf(GoAiEngine.buildGreeting(buildGoSnapshot()))
    }

    fun updateJournalPinCode(rawPin: String) {
        val normalized = rawPin.filter { it.isDigit() }.take(4)
        if (normalized.isNotEmpty() && normalized.length != 4) return
        viewModelScope.launch {
            val storedValue = if (normalized.isEmpty()) {
                ""
            } else {
                withContext(Dispatchers.Default) { PinSecurityHelper.hashPin(normalized) }
            }
            val current = repo.getSettingsOnce()
            val updated = current.copy(journalPinCode = storedValue)
            repo.updateSettings(updated)
            val isEn = current.language == AppLanguage.EN.code
            postFeedback(
                when {
                    PinSecurityHelper.isConfiguredPin(storedValue, 4) -> if (isEn) "Journal 4-digit PIN saved" else "Đã đặt mật khẩu Nhật ký 4 số"
                    else -> if (isEn) "Journal PIN removed" else "Đã hủy mật khẩu Nhật ký"
                }
            )
        }
    }

    fun toggleThemeMode(mode: AppThemeMode) {
        updateSettings { it.copy(themeMode = mode.name) }
    }

    fun toggleLanguage(lang: AppLanguage) {
        updateSettings { it.copy(language = lang.code) }
    }

    fun seedStarterData() {
        viewModelScope.launch {
            repo.seedStarterDataIfRequested()
            postFeedback("Đã tạo dữ liệu mẫu khởi đầu", "Starter data created")
        }
    }

    suspend fun exportBackupJson(): String = repo.exportBackupJson()

    fun exportFullBackupToZip(destUri: Uri) {
        viewModelScope.launch {
            val ok = repo.exportFullBackupToZip(destUri)
            if (ok) {
                postFeedback("Đã xuất bản sao lưu .zip (gồm dữ liệu & ảnh)", "Exported .zip backup (data & photos)")
            } else {
                postFeedback("Không thể xuất tệp sao lưu", "Failed to export backup file")
            }
        }
    }

    fun exportMarkdownVaultToZip(destUri: Uri) {
        viewModelScope.launch {
            val count = repo.exportMarkdownVaultToZip(destUri)
            if (count > 0) {
                postFeedback(
                    "Đã xuất $count tệp Markdown (.md) vào kho lưu trữ .zip",
                    "Exported $count Markdown (.md) files into .zip archive"
                )
            } else {
                postFeedback("Không thể xuất Markdown Vault", "Failed to export Markdown Vault")
            }
        }
    }

    private suspend fun reloadAuxStorageAfterRestore() {
        val loadedNotebook = withContext(Dispatchers.IO) { NotebookStorage.load(getApplication()) }
        val loadedProfile = withContext(Dispatchers.IO) { GoProfileStorage.load(getApplication()) }
        val loadedApex = withContext(Dispatchers.IO) { ApexBehavioralStorage.load(getApplication()) }
        _notebookData.value = loadedNotebook
        _goProfile.value = loadedProfile
        _apexState.value = loadedApex
        _customSpaces.value = CustomHomeSpaceCodec.decode(uiPrefs.getString("custom_home_spaces_json", null))
        _storageBytes.value = repo.getImageStorageBytes()
    }

    fun importFullBackupFromZip(sourceUri: Uri, replaceExisting: Boolean = true) {
        viewModelScope.launch {
            runCatching { repo.importFullBackupFromZip(sourceUri, replaceExisting) }
                .onSuccess { count ->
                    reloadAuxStorageAfterRestore()
                    uiPrefs.edit().putBoolean("has_pin_lock", isValidSavedPin(repo.getSettingsOnce().pinCode)).apply()
                    postFeedback(
                        "Đã khôi phục $count mục và toàn bộ ảnh",
                        "Restored $count items and all photos"
                    )
                }
                .onFailure {
                    postFeedback("Tệp sao lưu .zip không hợp lệ", "Invalid .zip backup file")
                }
        }
    }

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            runCatching { repo.importBackupJson(json) }
                .onSuccess { count ->
                    reloadAuxStorageAfterRestore()
                    uiPrefs.edit().putBoolean("has_pin_lock", isValidSavedPin(repo.getSettingsOnce().pinCode)).apply()
                    postFeedback("Đã khôi phục $count mục", "Restored $count items")
                }
                .onFailure {
                    postFeedback("Tệp sao lưu không hợp lệ", "Invalid backup file")
                }
        }
    }

    fun clearAllPersonalData() {
        viewModelScope.launch {
            repo.clearAllPersonalData()
            ApexBehavioralStorage.clear(getApplication())
            _apexState.value = ApexUserState()
            _isPinUnlocked.value = true
            _notebookData.value = NotebookBookData()
            _goProfile.value = GoUserProfile()
            _customSpaces.value = emptyList()
            _hiddenHomeFeedKeys.value = emptySet()
            _activeNotebook.value = null
            _storageBytes.value = 0L
            postFeedback("Đã xóa toàn bộ dữ liệu cá nhân", "All personal data cleared")
        }
    }

    private data class CoreData(
        val tasks: List<TaskEntity>,
        val journals: List<DailyJournalEntity>,
        val feedPosts: List<FeedPostEntity>,
        val goals: List<GoalEntity>,
        val habits: List<HabitEntity>,
        val records: List<HabitRecordEntity>
    )

    private data class SecondaryData(
        val events: List<CalendarEventEntity>,
        val collections: List<CollectionEntity>,
        val images: List<CollectionImageEntity>,
        val notes: List<NoteEntity>,
        val trashed: List<NoteEntity>
    )

    private data class UiExtraFlags(
        val searchActive: Boolean,
        val pendingSharePayload: IncomingSharePayload?,
        val reduceMotion: Boolean,
        val celebrationCounter: Int,
        val activeHomePage: Int,
        val customSpaces: List<CustomHomeSpace>
    )

    private data class UiFlags(
        val tab: MainTab,
        val folder: UtilityFolderType?,
        val journalTarget: JournalEditorTarget?,
        val query: String,
        val searchActive: Boolean,
        val pendingSharePayload: IncomingSharePayload?,
        val reduceMotion: Boolean,
        val celebrationCounter: Int,
        val activeHomePage: Int,
        val customSpaces: List<CustomHomeSpace>
    )

    private data class QuadFlags(
        val photoGridColumns: Int,
        val plansCalendarMonthView: Boolean,
        val pendingFolderInspection: DaySpaceRepository.FolderInspectionResult?,
        val hiddenHomeFeedKeys: Set<String>
    )

    private data class ExtraFlags(
        val feedback: String?,
        val storage: Long,
        val update: AppUpdateInfo?,
        val downloadState: UpdateDownloadState,
        val photoGridColumns: Int,
        val plansCalendarMonthView: Boolean,
        val pendingFolderInspection: DaySpaceRepository.FolderInspectionResult?,
        val hiddenHomeFeedKeys: Set<String>
    )

    private data class ModalFlags(
        val createOpen: Boolean,
        val accountOpen: Boolean,
        val pinUnlocked: Boolean,
        val settingsLoaded: Boolean,
        val feedback: String?,
        val storage: Long,
        val availableUpdate: AppUpdateInfo?,
        val updateDownloadState: UpdateDownloadState,
        val photoGridColumns: Int,
        val plansCalendarMonthView: Boolean,
        val pendingFolderInspection: DaySpaceRepository.FolderInspectionResult?,
        val hiddenHomeFeedKeys: Set<String>
    )
}
