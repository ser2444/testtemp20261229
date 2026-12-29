package com.example.ui.state

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CheckInRecord
import com.example.data.local.DailyPlan
import com.example.data.model.DailyQuote
import com.example.data.model.JournalStats
import com.example.data.model.MoodType
import com.example.data.model.PlanRepeatRule
import com.example.data.model.PlanTimeSlot
import com.example.data.model.QuoteBank
import com.example.data.model.TaskCategory
import com.example.data.repository.JournalRepository
import com.example.util.DateUtils
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TodayPlanItem(
    val plan: DailyPlan,
    val completedRecord: CheckInRecord?,
) {
    val isCompleted: Boolean get() = completedRecord != null
}

data class CheckInDraft(
    val title: String = "",
    val category: TaskCategory = TaskCategory.STUDY,
    val photoPath: String? = null,
    val mood: MoodType = MoodType.HAPPY,
    val note: String = "",
    val linkedPlanId: Long? = null,
    val editingPhotoRecordId: Long? = null,
    val isSaving: Boolean = false,
)

data class CheckInSuccessEvent(
    val recordId: Long,
    val title: String,
    val totalPoints: Int,
)

data class JournalUiState(
    val todayKey: String = DateUtils.todayKey(),
    val quote: DailyQuote = QuoteBank.quoteForDay(DateUtils.currentDayOfYear()),
    val records: List<CheckInRecord> = emptyList(),
    val allPlans: List<DailyPlan> = emptyList(),
    val todayPlans: List<TodayPlanItem> = emptyList(),
    val otherPlans: List<DailyPlan> = emptyList(),
    val todayRecords: List<CheckInRecord> = emptyList(),
    val stats: JournalStats = JournalStats(),
    val draft: CheckInDraft = CheckInDraft(),
    val successEvent: CheckInSuccessEvent? = null,
    val selectedCategoryFilter: TaskCategory? = null,
    val selectedDateFilter: String? = null,
    val recordCountsByDay: Map<String, Int> = emptyMap(),
)

private data class FilterAndQuoteState(
    val quoteOffset: Int = 0,
    val categoryFilter: TaskCategory? = null,
    val dateFilter: String? = null,
    val draft: CheckInDraft = CheckInDraft(),
    val successEvent: CheckInSuccessEvent? = null,
)

class JournalViewModel(
    private val repository: JournalRepository,
) : ViewModel() {

    private val localState = MutableStateFlow(FilterAndQuoteState())

    val uiState: StateFlow<JournalUiState> = combine(
        repository.allRecords,
        repository.activePlans,
        localState,
    ) { records, plans, local ->
        val today = DateUtils.todayKey()
        val isWeekend = DateUtils.isTodayWeekend()
        val todayRecords = records.filter { it.dateKey == today }

        val todayPlanEntities = plans.filter { plan ->
            when (PlanRepeatRule.fromId(plan.repeatRuleId)) {
                PlanRepeatRule.DAILY -> true
                PlanRepeatRule.WEEKDAYS -> !isWeekend
                PlanRepeatRule.WEEKENDS -> isWeekend
                PlanRepeatRule.TODAY_ONLY -> plan.targetDateKey == today
            }
        }.sortedWith(
            compareBy<DailyPlan> { PlanTimeSlot.fromId(it.timeSlotId).sortOrder }
                .thenBy { it.createdAt },
        )

        val todayPlanIds = todayPlanEntities.map { it.id }.toSet()
        val otherPlanEntities = plans.filter { it.id !in todayPlanIds }

        val todayPlanItems = todayPlanEntities.map { plan ->
            val matched = todayRecords.firstOrNull { it.planId == plan.id }
            TodayPlanItem(plan = plan, completedRecord = matched)
        }

        val dayCounts = records.groupingBy { it.dateKey }.eachCount()
        val uniqueDays = dayCounts.keys
        val stats = JournalStats(
            totalPoints = records.size,
            totalDays = uniqueDays.size,
            currentStreak = DateUtils.calculateStreak(uniqueDays),
            todayCompletedPlans = todayPlanItems.count { it.isCompleted },
            todayTotalPlans = todayPlanItems.size,
        )

        JournalUiState(
            todayKey = today,
            quote = QuoteBank.quoteForDay(DateUtils.currentDayOfYear(), local.quoteOffset),
            records = records,
            allPlans = plans,
            todayPlans = todayPlanItems,
            otherPlans = otherPlanEntities,
            todayRecords = todayRecords,
            stats = stats,
            draft = local.draft,
            successEvent = local.successEvent,
            selectedCategoryFilter = local.categoryFilter,
            selectedDateFilter = local.dateFilter,
            recordCountsByDay = dayCounts,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = JournalUiState(),
    )

    fun nextQuote() {
        localState.update { it.copy(quoteOffset = it.quoteOffset + 1) }
    }

    // ---- Draft & Check-in ----

    fun updateDraftTitle(title: String) {
        localState.update { it.copy(draft = it.draft.copy(title = title)) }
    }

    fun updateDraftCategory(category: TaskCategory) {
        localState.update { it.copy(draft = it.draft.copy(category = category)) }
    }

    fun updateDraftMood(mood: MoodType) {
        localState.update { it.copy(draft = it.draft.copy(mood = mood)) }
    }

    fun updateDraftNote(note: String) {
        localState.update { it.copy(draft = it.draft.copy(note = note)) }
    }

    fun prefillDraftFromPlan(plan: DailyPlan) {
        localState.update {
            it.copy(
                draft = CheckInDraft(
                    title = plan.title,
                    category = TaskCategory.fromId(plan.categoryId),
                    mood = MoodType.HAPPY,
                    note = "",
                    linkedPlanId = plan.id,
                    editingPhotoRecordId = null,
                ),
            )
        }
    }

    fun prefillDraftToAttachPhoto(record: CheckInRecord) {
        localState.update {
            it.copy(
                draft = CheckInDraft(
                    title = record.title,
                    category = TaskCategory.fromId(record.categoryId),
                    photoPath = record.photoPath,
                    mood = MoodType.fromId(record.moodId),
                    note = record.note,
                    linkedPlanId = record.planId,
                    editingPhotoRecordId = record.id,
                ),
            )
        }
    }

    fun resetDraft() {
        localState.update { it.copy(draft = CheckInDraft()) }
    }

    fun createCameraCaptureUri(): Pair<File, Uri> {
        return repository.photoStorage.createCameraCaptureUri()
    }

    fun handleCameraResult(file: File, success: Boolean, onError: () -> Unit) {
        viewModelScope.launch {
            if (!success) {
                file.delete()
                return@launch
            }
            val savedPath = repository.photoStorage.savePhotoFromFile(file)
            if (savedPath != null) {
                val oldPath = localState.value.draft.photoPath
                val isEditingExisting = localState.value.draft.editingPhotoRecordId != null
                localState.update { it.copy(draft = it.draft.copy(photoPath = savedPath)) }
                if (!isEditingExisting && oldPath != null) {
                    repository.photoStorage.deletePhoto(oldPath)
                }
            } else {
                onError()
            }
        }
    }

    fun handleGalleryUri(uri: Uri, onError: () -> Unit) {
        viewModelScope.launch {
            val savedPath = repository.photoStorage.savePhotoFromUri(uri)
            if (savedPath != null) {
                val oldPath = localState.value.draft.photoPath
                val isEditingExisting = localState.value.draft.editingPhotoRecordId != null
                localState.update { it.copy(draft = it.draft.copy(photoPath = savedPath)) }
                if (!isEditingExisting && oldPath != null) {
                    repository.photoStorage.deletePhoto(oldPath)
                }
            } else {
                onError()
            }
        }
    }

    fun removeDraftPhoto() {
        val current = localState.value.draft
        val oldPath = current.photoPath
        localState.update { it.copy(draft = it.draft.copy(photoPath = null)) }
        if (current.editingPhotoRecordId == null && oldPath != null) {
            viewModelScope.launch {
                repository.photoStorage.deletePhoto(oldPath)
            }
        }
    }

    fun submitCheckIn(onEmptyTitle: () -> Unit) {
        val draft = localState.value.draft
        if (draft.title.isBlank()) {
            onEmptyTitle()
            return
        }
        if (draft.isSaving) return

        localState.update { it.copy(draft = it.draft.copy(isSaving = true)) }
        viewModelScope.launch {
            val editingId = draft.editingPhotoRecordId
            if (editingId != null) {
                val existing = uiState.value.records.firstOrNull { it.id == editingId }
                if (existing != null) {
                    val oldPhoto = existing.photoPath
                    repository.updateCheckIn(
                        existing.copy(
                            title = draft.title.trim(),
                            categoryId = draft.category.id,
                            photoPath = draft.photoPath,
                            moodId = draft.mood.id,
                            note = draft.note.trim(),
                        ),
                    )
                    if (oldPhoto != null && oldPhoto != draft.photoPath) {
                        repository.photoStorage.deletePhoto(oldPhoto)
                    }
                    localState.update {
                        it.copy(
                            draft = CheckInDraft(),
                            successEvent = CheckInSuccessEvent(
                                recordId = existing.id,
                                title = draft.title.trim(),
                                totalPoints = uiState.value.records.size,
                            ),
                        )
                    }
                    return@launch
                }
            }

            val insertedId = repository.addCheckIn(
                title = draft.title,
                categoryId = draft.category.id,
                photoPath = draft.photoPath,
                moodId = draft.mood.id,
                note = draft.note,
                planId = draft.linkedPlanId,
            )
            val newTotal = uiState.value.records.size + 1
            localState.update {
                it.copy(
                    draft = CheckInDraft(),
                    successEvent = CheckInSuccessEvent(
                        recordId = insertedId,
                        title = draft.title.trim(),
                        totalPoints = newTotal,
                    ),
                )
            }
        }
    }

    fun dismissSuccessEvent() {
        localState.update { it.copy(successEvent = null) }
    }

    // ---- Quick Complete Plan from Home ----

    fun quickTogglePlan(
        item: TodayPlanItem,
        onCompleted: (CheckInRecord) -> Unit,
    ) {
        viewModelScope.launch {
            if (item.completedRecord != null) {
                repository.deleteCheckIn(item.completedRecord)
            } else {
                val timestamp = System.currentTimeMillis()
                val newId = repository.addCheckIn(
                    title = item.plan.title,
                    categoryId = item.plan.categoryId,
                    photoPath = null,
                    moodId = MoodType.HAPPY.id,
                    note = item.plan.note,
                    planId = item.plan.id,
                    timestamp = timestamp,
                )
                val record = CheckInRecord(
                    id = newId,
                    title = item.plan.title,
                    categoryId = item.plan.categoryId,
                    photoPath = null,
                    moodId = MoodType.HAPPY.id,
                    note = item.plan.note,
                    timestamp = timestamp,
                    dateKey = DateUtils.formatDayKey(timestamp),
                    planId = item.plan.id,
                )
                onCompleted(record)
            }
        }
    }

    fun undoQuickCheckIn(recordId: Long) {
        viewModelScope.launch {
            repository.deleteCheckInById(recordId)
        }
    }

    // ---- Plans CRUD ----

    fun savePlan(
        existing: DailyPlan?,
        title: String,
        category: TaskCategory,
        timeSlot: PlanTimeSlot,
        repeatRule: PlanRepeatRule,
        note: String,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            if (existing == null) {
                repository.addPlan(
                    title = title,
                    categoryId = category.id,
                    timeSlotId = timeSlot.id,
                    repeatRuleId = repeatRule.id,
                    note = note,
                )
            } else {
                repository.updatePlan(
                    existing.copy(
                        title = title.trim(),
                        categoryId = category.id,
                        timeSlotId = timeSlot.id,
                        repeatRuleId = repeatRule.id,
                        note = note.trim(),
                    ),
                )
            }
        }
    }

    fun deletePlan(plan: DailyPlan) {
        viewModelScope.launch {
            repository.deletePlan(plan)
        }
    }

    fun addStarterPlanTemplates() {
        viewModelScope.launch {
            repository.addStarterTemplates()
        }
    }

    // ---- Records CRUD & Filter ----

    fun setCategoryFilter(category: TaskCategory?) {
        localState.update { it.copy(categoryFilter = category) }
    }

    fun toggleDateFilter(dateKey: String) {
        localState.update {
            it.copy(dateFilter = if (it.dateFilter == dateKey) null else dateKey)
        }
    }

    fun updateRecord(
        record: CheckInRecord,
        title: String,
        category: TaskCategory,
        mood: MoodType,
        note: String,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.updateCheckIn(
                record.copy(
                    title = title.trim(),
                    categoryId = category.id,
                    moodId = mood.id,
                    note = note.trim(),
                ),
            )
        }
    }

    fun deleteRecord(record: CheckInRecord) {
        viewModelScope.launch {
            repository.deleteCheckIn(record)
        }
    }

    class Factory(private val repository: JournalRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return JournalViewModel(repository) as T
        }
    }
}
