package com.example.data

import kotlinx.coroutines.flow.Flow

class MeetingRepository(private val meetingDao: MeetingDao) {
    val allMeetings: Flow<List<Meeting>> = meetingDao.getAllMeetings()
    val allActionItems: Flow<List<ActionItem>> = meetingDao.getAllActionItems()

    suspend fun getMeetingById(id: Int): Meeting? = meetingDao.getMeetingById(id)

    suspend fun insertMeeting(meeting: Meeting): Long {
        return meetingDao.insertMeeting(meeting)
    }

    suspend fun updateMeeting(meeting: Meeting) {
        meetingDao.updateMeeting(meeting)
    }

    suspend fun deleteMeetingById(id: Int) {
        meetingDao.deleteMeetingById(id)
        meetingDao.deleteActionItemsForMeeting(id)
    }

    fun getActionItemsForMeeting(meetingId: Int): Flow<List<ActionItem>> =
        meetingDao.getActionItemsForMeeting(meetingId)

    suspend fun insertActionItem(actionItem: ActionItem) =
        meetingDao.insertActionItem(actionItem)

    suspend fun insertActionItems(actionItems: List<ActionItem>) =
        meetingDao.insertActionItems(actionItems)

    suspend fun updateActionItem(actionItem: ActionItem) =
        meetingDao.updateActionItem(actionItem)

    suspend fun deleteActionItemById(id: Int) =
        meetingDao.deleteActionItemById(id)
}
