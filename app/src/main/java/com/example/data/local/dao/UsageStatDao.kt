package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.UsageStatEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UsageStatDao {
    @Query("SELECT * FROM usage_stats ORDER BY timestamp DESC")
    fun getAllStats(): Flow<List<UsageStatEntity>>

    @Query("SELECT * FROM usage_stats WHERE metricName = :metricName ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestStat(metricName: String): UsageStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStat(stat: UsageStatEntity)

    @Query("SELECT COUNT(*) FROM usage_stats")
    fun getStatsCount(): Flow<Int>
}
