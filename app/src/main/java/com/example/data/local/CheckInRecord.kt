package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "checkin_records")
data class CheckInRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val categoryId: String,
    val photoPath: String? = null,
    val moodId: String = "happy",
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val dateKey: String,
    val planId: Long? = null,
)
