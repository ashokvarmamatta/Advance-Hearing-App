package com.thivyanstudios.hark.data.transcription

import com.thivyanstudios.hark.data.transcription.local.TranscriptionDao
import com.thivyanstudios.hark.data.transcription.local.TranscriptionEntity
import kotlinx.coroutines.flow.Flow

class TranscriptionRepository(
    private val transcriptionDao: TranscriptionDao
) {
    val allTranscriptions: Flow<List<TranscriptionEntity>> = transcriptionDao.getAllTranscriptions()

    suspend fun insert(text: String) {
        if (text.isBlank()) return
        transcriptionDao.insertTranscription(TranscriptionEntity(text = text))
    }

    suspend fun deleteAll() {
        transcriptionDao.deleteAll()
    }
    
    suspend fun delete(id: Long) {
        transcriptionDao.deleteById(id)
    }
}
