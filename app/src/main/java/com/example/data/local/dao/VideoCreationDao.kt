package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.VideoCreationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoCreationDao {
    @Query("SELECT * FROM video_creations WHERE userId = :userId ORDER BY createdAt DESC")
    fun getVideosForUser(userId: String): Flow<List<VideoCreationEntity>>

    @Query("SELECT * FROM video_creations WHERE id = :id LIMIT 1")
    suspend fun getVideoById(id: String): VideoCreationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideo(video: VideoCreationEntity)

    @Update
    suspend fun updateVideo(video: VideoCreationEntity)

    @Query("UPDATE video_creations SET status = :status, progressPercent = :progress, videoUrl = :videoUrl, errorMessage = :errorMessage WHERE id = :id")
    suspend fun updateVideoStatus(id: String, status: String, progress: Int, videoUrl: String? = null, errorMessage: String? = null)

    @Query("UPDATE video_creations SET remoteJobId = :remoteJobId, providerId = :providerId, modelName = :modelName WHERE id = :id")
    suspend fun updateVideoJobMetadata(id: String, remoteJobId: String?, providerId: String, modelName: String)

    @Query("UPDATE video_creations SET localVideoPath = :localVideoPath WHERE id = :id")
    suspend fun updateLocalVideoPath(id: String, localVideoPath: String)

    @Query("DELETE FROM video_creations WHERE id = :id")
    suspend fun deleteVideo(id: String)

    @Query("DELETE FROM video_creations WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)

    @Query("SELECT COUNT(*) FROM video_creations")
    fun getTotalVideoCount(): Flow<Int>
}
