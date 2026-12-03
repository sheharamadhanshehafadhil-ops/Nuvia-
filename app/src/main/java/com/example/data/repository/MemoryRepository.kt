package com.example.data.repository

import com.example.data.local.dao.MemoryDao
import com.example.data.local.entity.MemoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class MemoryRepository(private val memoryDao: MemoryDao) {
    private val _memoryEnabled = MutableStateFlow(true)
    val memoryEnabled = _memoryEnabled.asStateFlow()

    fun getMemories(userId: String): Flow<List<MemoryEntity>> = memoryDao.getMemoriesForUser(userId)

    suspend fun getMemoriesList(userId: String): List<MemoryEntity> {
        return if (_memoryEnabled.value) {
            memoryDao.getMemoriesList(userId)
        } else {
            emptyList()
        }
    }

    suspend fun addMemory(userId: String, key: String, value: String, category: String = "preference") {
        val memory = MemoryEntity(
            id = "mem_${UUID.randomUUID().toString().take(8)}",
            userId = userId,
            key = key,
            value = value,
            category = category
        )
        memoryDao.insertMemory(memory)
    }

    suspend fun deleteMemory(id: String) {
        memoryDao.deleteMemoryById(id)
    }

    suspend fun clearAllMemories(userId: String) {
        memoryDao.clearMemoriesForUser(userId)
    }

    fun toggleMemory(enabled: Boolean) {
        _memoryEnabled.value = enabled
    }

    suspend fun initializeDefaultMemories(userId: String) {
        val existing = memoryDao.getMemoriesList(userId)
        if (existing.isEmpty()) {
            addMemory(userId, "Preferred Languages", "Fluent in English and Kiswahili (Swahili)", "language")
            addMemory(userId, "Communication Style", "Clear, modern, direct, with code blocks when asked", "preference")
            addMemory(userId, "Field of Interest", "Android Jetpack Compose & AI Systems", "work")
        }
    }
}
