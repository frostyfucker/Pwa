package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MeetingDao {
    @Query("SELECT * FROM meetings ORDER BY timestamp DESC")
    fun getAllMeetings(): Flow<List<Meeting>>

    @Query("SELECT * FROM meetings WHERE id = :id")
    suspend fun getMeetingById(id: Int): Meeting?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeeting(meeting: Meeting): Long

    @Update
    suspend fun updateMeeting(meeting: Meeting)

    @Query("DELETE FROM meetings WHERE id = :id")
    suspend fun deleteMeetingById(id: Int)

    // Action Items
    @Query("SELECT * FROM action_items WHERE meetingId = :meetingId")
    fun getActionItemsForMeeting(meetingId: Int): Flow<List<ActionItem>>

    @Query("SELECT * FROM action_items ORDER BY id DESC")
    fun getAllActionItems(): Flow<List<ActionItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActionItem(actionItem: ActionItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActionItems(actionItems: List<ActionItem>)

    @Update
    suspend fun updateActionItem(actionItem: ActionItem)

    @Query("DELETE FROM action_items WHERE meetingId = :meetingId")
    suspend fun deleteActionItemsForMeeting(meetingId: Int)

    @Query("DELETE FROM action_items WHERE id = :id")
    suspend fun deleteActionItemById(id: Int)
}
