package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyPlanDao {
    @Query("SELECT * FROM daily_plans WHERE isActive = 1 ORDER BY createdAt ASC")
    fun observeActivePlans(): Flow<List<DailyPlan>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: DailyPlan): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlans(plans: List<DailyPlan>)

    @Update
    suspend fun updatePlan(plan: DailyPlan)

    @Delete
    suspend fun deletePlan(plan: DailyPlan)

    @Query("DELETE FROM daily_plans WHERE id = :id")
    suspend fun deletePlanById(id: Long)
}
