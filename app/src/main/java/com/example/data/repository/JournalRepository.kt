package com.example.data.repository

import com.example.data.local.CheckInDao
import com.example.data.local.CheckInRecord
import com.example.data.local.DailyPlan
import com.example.data.local.DailyPlanDao
import com.example.data.local.PhotoStorageHelper
import com.example.data.model.PlanRepeatRule
import com.example.data.model.StarterPlanTemplates
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow

class JournalRepository(
    private val checkInDao: CheckInDao,
    private val dailyPlanDao: DailyPlanDao,
    val photoStorage: PhotoStorageHelper,
) {
    val allRecords: Flow<List<CheckInRecord>> = checkInDao.observeAllRecords()
    val activePlans: Flow<List<DailyPlan>> = dailyPlanDao.observeActivePlans()

    suspend fun addCheckIn(
        title: String,
        categoryId: String,
        photoPath: String?,
        moodId: String,
        note: String,
        planId: Long?,
        timestamp: Long = System.currentTimeMillis(),
    ): Long {
        val record = CheckInRecord(
            title = title.trim(),
            categoryId = categoryId,
            photoPath = photoPath,
            moodId = moodId,
            note = note.trim(),
            timestamp = timestamp,
            dateKey = DateUtils.formatDayKey(timestamp),
            planId = planId,
        )
        return checkInDao.insertRecord(record)
    }

    suspend fun updateCheckIn(record: CheckInRecord) {
        checkInDao.updateRecord(record)
    }

    suspend fun deleteCheckIn(record: CheckInRecord) {
        checkInDao.deleteRecord(record)
        photoStorage.deletePhoto(record.photoPath)
    }

    suspend fun deleteCheckInById(id: Long) {
        val existing = checkInDao.getRecordById(id) ?: return
        deleteCheckIn(existing)
    }

    suspend fun addPlan(
        title: String,
        categoryId: String,
        timeSlotId: String,
        repeatRuleId: String,
        note: String,
    ): Long {
        val targetDate = if (repeatRuleId == PlanRepeatRule.TODAY_ONLY.id) {
            DateUtils.todayKey()
        } else {
            null
        }
        val plan = DailyPlan(
            title = title.trim(),
            categoryId = categoryId,
            timeSlotId = timeSlotId,
            repeatRuleId = repeatRuleId,
            targetDateKey = targetDate,
            note = note.trim(),
        )
        return dailyPlanDao.insertPlan(plan)
    }

    suspend fun updatePlan(plan: DailyPlan) {
        val updated = if (plan.repeatRuleId == PlanRepeatRule.TODAY_ONLY.id) {
            plan.copy(targetDateKey = plan.targetDateKey ?: DateUtils.todayKey())
        } else {
            plan.copy(targetDateKey = null)
        }
        dailyPlanDao.updatePlan(updated)
    }

    suspend fun deletePlan(plan: DailyPlan) {
        dailyPlanDao.deletePlan(plan)
    }

    suspend fun addStarterTemplates() {
        val now = System.currentTimeMillis()
        val plans = StarterPlanTemplates.templates.mapIndexed { idx, template ->
            DailyPlan(
                title = template.title,
                categoryId = template.category.id,
                timeSlotId = template.timeSlot.id,
                repeatRuleId = template.repeatRule.id,
                targetDateKey = null,
                note = template.note,
                createdAt = now + idx,
            )
        }
        dailyPlanDao.insertPlans(plans)
    }
}
