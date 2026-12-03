package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ImageCreationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ImageCreationDao {
    @Query("SELECT * FROM image_creations WHERE userId = :userId ORDER BY createdAt DESC")
    fun getImagesForUser(userId: String): Flow<List<ImageCreationEntity>>

    @Query("SELECT * FROM image_creations WHERE id = :id LIMIT 1")
    suspend fun getImageById(id: String): ImageCreationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImage(image: ImageCreationEntity)

    @Update
    suspend fun updateImage(image: ImageCreationEntity)

    @Query("UPDATE image_creations SET status = :status, localImagePath = :localImagePath, revisedPrompt = :revisedPrompt, errorMessage = :errorMessage WHERE id = :id")
    suspend fun updateImageStatus(
        id: String,
        status: String,
        localImagePath: String? = null,
        revisedPrompt: String? = null,
        errorMessage: String? = null
    )

    @Query("DELETE FROM image_creations WHERE id = :id")
    suspend fun deleteImage(id: String)

    @Query("DELETE FROM image_creations WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)

    @Query("SELECT COUNT(*) FROM image_creations")
    fun getTotalImageCount(): Flow<Int>
}
