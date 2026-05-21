package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "meetings")
data class Meeting(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val quarter: String,
    val title: String,
    val chairman: String,
    val goals: String,
    val sentiment: String,
    val date: String,
    val transcript: String = "",
    val summary: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "action_items")
data class ActionItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val meetingId: Int,
    val task: String,
    val owner: String,
    val status: String, // "Pending", "In-Progress", "Completed"
    val priority: String, // "High", "Medium", "Low"
    val targetQuarter: String,
    val dueDate: String = "",
    val reminderActive: Boolean = true
)
