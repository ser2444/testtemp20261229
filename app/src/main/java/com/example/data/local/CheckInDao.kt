package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CheckInDao {
    @Query("SELECT * FROM checkin_records ORDER BY timestamp DESC")
    fun observeAllRecords(): Flow<List<CheckInRecord>>

    @Query("SELECT * FROM checkin_records WHERE dateKey = :dateKey ORDER BY timestamp DESC")
    fun observeRecordsByDate(dateKey: String): Flow<List<CheckInRecord>>

    @Query("SELECT * FROM checkin_records WHERE id = :id LIMIT 1")
    suspend fun getRecordById(id: Long): CheckInRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: CheckInRecord): Long

    @Update
    suspend fun updateRecord(record: CheckInRecord)

    @Delete
    suspend fun deleteRecord(record: CheckInRecord)

    @Query("DELETE FROM checkin_records WHERE id = :id")
    suspend fun deleteRecordById(id: Long)
}
