package com.example.data.repository

import com.example.data.local.dao.UserDao
import com.example.data.local.dao.VideoCreationDao
import com.example.data.local.entity.VideoCreationEntity
import com.example.data.remote.IVideoGenerationProvider
import com.example.data.remote.SafetyFilter
import com.example.data.remote.VideoBackendConfig
import com.example.data.remote.VideoJobRequest
import com.example.data.remote.VideoProviderRegistry
import com.example.data.remote.engine.AiProviderRegistry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class VideoRepository(
    private val videoCreationDao: VideoCreationDao,
    private val userDao: UserDao,
    private val subscriptionRepo: SubscriptionRepository,
    private val pollIntervalMs: Long = 2000L,
    private val maxPollAttempts: Int = 60
) {
    fun getVideos(userId: String): Flow<List<VideoCreationEntity>> {
        return videoCreationDao.getVideosForUser(userId)
    }

    fun getVideoConfig(): VideoBackendConfig {
        return VideoProviderRegistry.getActiveProvider().getConfigurationInfo()
    }

    fun getActiveProviderName(): String {
        return VideoProviderRegistry.getActiveProvider().providerName
    }

    suspend fun generateVideo(
        userId: String,
        prompt: String,
        duration: String = "5s",
        aspectRatio: String = "9:16",
        style: String = "Cinematic",
        quality: String = "1080p",
        cameraMovement: String = "Pan Right",
        sourceImageUri: String? = null,
        sourceImageBase64: String? = null,
        providerOverride: IVideoGenerationProvider? = null,
        onProgressUpdate: suspend (String, Int) -> Unit = { _, _ -> }
    ): Result<VideoCreationEntity> {
        val safetyCheck = SafetyFilter.checkContent(prompt)
        if (!safetyCheck.isAllowed) {
            return Result.failure(
                Exception(safetyCheck.reason ?: "This video prompt cannot be processed because it does not meet NUVIA AI safety guidelines.")
            )
        }

        val rawUser = userDao.getUserByIdSync(userId)
            ?: return Result.failure(Exception("User account not found."))

        val isOwner = AppOwnerSecurity.isAuthorizedOwner(rawUser.email) || rawUser.isAdmin
        val user = if (isOwner) rawUser else subscriptionRepo.checkAndExpireUserSubscription(rawUser)

        if (!isOwner) {
            val expiryCheck = subscriptionRepo.subscriptionService.checkUserExpiryAndEnforce(userId)
            if (!expiryCheck.isVideoGenerationAllowed || expiryCheck.isExpired) {
                return Result.failure(Exception(expiryCheck.message))
            }

            if (!subscriptionRepo.isSubscriptionActive(user)) {
                val isExpired = subscriptionRepo.isSubscriptionExpired(user)
                val message = if (isExpired) {
                    "Kifurushi chako cha AI Video kimekwisha muda wake (Subscription Expired). Tafadhali lipia tena ili uendelee kutumia NUVIA Video Studio."
                } else {
                    "AI Video Generation requires an active Video subscription or credits. Please choose a plan to unlock NUVIA Video Studio."
                }
                return Result.failure(Exception(message))
            }

            val (usedToday, remainingToday) = subscriptionRepo.getOrResetDailyUsage(user)
            val dailyLimit = subscriptionRepo.dailyVideoLimit.value
            if (usedToday >= dailyLimit || remainingToday <= 0) {
                return Result.failure(
                    Exception("You've reached today's video allowance ($dailyLimit/$dailyLimit). Your video quota resets at midnight.")
                )
            }
        }

        val activeProvider = providerOverride ?: VideoProviderRegistry.getActiveProvider()
        val activeModel = AiProviderRegistry.config.value.videoModelName.ifBlank { activeProvider.defaultModelName }

        val videoId = "vid_${UUID.randomUUID().toString().take(8)}"
        val initialEntity = VideoCreationEntity(
            id = videoId,
            userId = userId,
            prompt = prompt,
            duration = duration,
            aspectRatio = aspectRatio,
            style = style,
            quality = quality,
            cameraMovement = cameraMovement,
            sourceImageUri = sourceImageUri,
            providerId = activeProvider.providerId,
            modelName = activeModel,
            status = "PREPARING",
            progressPercent = 10
        )
        videoCreationDao.insertVideo(initialEntity)
        onProgressUpdate("PREPARING", 10)

        return executeJobPipeline(
            videoId = videoId,
            baseEntity = initialEntity,
            user = user,
            isOwner = isOwner,
            activeProvider = activeProvider,
            activeModel = activeModel,
            sourceImageBase64 = sourceImageBase64,
            onProgressUpdate = onProgressUpdate
        )
    }

    suspend fun retryVideoJob(
        videoId: String,
        sourceImageBase64: String? = null,
        providerOverride: IVideoGenerationProvider? = null,
        onProgressUpdate: suspend (String, Int) -> Unit = { _, _ -> }
    ): Result<VideoCreationEntity> {
        val existing = videoCreationDao.getVideoById(videoId)
            ?: return Result.failure(IllegalArgumentException("Video job not found."))
        val rawUser = userDao.getUserByIdSync(existing.userId)
            ?: return Result.failure(Exception("User account not found."))

        val isOwner = AppOwnerSecurity.isAuthorizedOwner(rawUser.email) || rawUser.isAdmin
        val user = if (isOwner) rawUser else subscriptionRepo.checkAndExpireUserSubscription(rawUser)

        if (!isOwner) {
            if (!subscriptionRepo.isSubscriptionActive(user)) {
                return Result.failure(Exception("Active Video subscription required to retry."))
            }
            val (usedToday, remainingToday) = subscriptionRepo.getOrResetDailyUsage(user)
            val dailyLimit = subscriptionRepo.dailyVideoLimit.value
            if (usedToday >= dailyLimit || remainingToday <= 0) {
                return Result.failure(Exception("Daily video allowance reached ($dailyLimit/$dailyLimit)."))
            }
        }

        val activeProvider = providerOverride ?: VideoProviderRegistry.getActiveProvider()
        val activeModel = AiProviderRegistry.config.value.videoModelName.ifBlank { activeProvider.defaultModelName }

        val resetEntity = existing.copy(
            status = "PREPARING",
            progressPercent = 10,
            errorMessage = null,
            providerId = activeProvider.providerId,
            modelName = activeModel
        )
        videoCreationDao.updateVideo(resetEntity)
        onProgressUpdate("PREPARING", 10)

        return executeJobPipeline(
            videoId = videoId,
            baseEntity = resetEntity,
            user = user,
            isOwner = isOwner,
            activeProvider = activeProvider,
            activeModel = activeModel,
            sourceImageBase64 = sourceImageBase64,
            onProgressUpdate = onProgressUpdate
        )
    }

    private suspend fun executeJobPipeline(
        videoId: String,
        baseEntity: VideoCreationEntity,
        user: com.example.data.local.entity.UserEntity,
        isOwner: Boolean,
        activeProvider: IVideoGenerationProvider,
        activeModel: String,
        sourceImageBase64: String?,
        onProgressUpdate: suspend (String, Int) -> Unit
    ): Result<VideoCreationEntity> {
        try {
            val durSec = baseEntity.duration.filter { it.isDigit() }.toIntOrNull() ?: 5
            val jobRequest = VideoJobRequest(
                prompt = baseEntity.prompt,
                durationSeconds = durSec,
                aspectRatio = baseEntity.aspectRatio,
                style = baseEntity.style,
                quality = baseEntity.quality,
                cameraMovement = baseEntity.cameraMovement,
                sourceImageBase64 = sourceImageBase64,
                sourceImageUri = baseEntity.sourceImageUri,
                providerId = activeProvider.providerId,
                modelName = activeModel
            )

            val submitResult = activeProvider.createVideoJob(jobRequest)
            val remoteJobId = submitResult.getOrElse { err ->
                throw err
            }
            videoCreationDao.updateVideoJobMetadata(videoId, remoteJobId, activeProvider.providerId, activeModel)

            var pollCount = 0
            while (pollCount < maxPollAttempts) {
                val pollRes = activeProvider.checkJobStatus(remoteJobId)
                val jobStatus = pollRes.getOrElse { err -> throw err }

                val normalizedStatus = jobStatus.status.uppercase()
                val progress = jobStatus.progress.coerceIn(10, 99)

                when (normalizedStatus) {
                    "COMPLETED" -> {
                        val realVideoUrl = jobStatus.videoUrl?.trim().orEmpty()
                        if (realVideoUrl.isBlank()) {
                            throw IllegalStateException("Video job completed without a downloadable video URL.")
                        }
                        val completedEntity = baseEntity.copy(
                            remoteJobId = remoteJobId,
                            status = "COMPLETED",
                            progressPercent = 100,
                            videoUrl = realVideoUrl,
                            errorMessage = null
                        )
                        videoCreationDao.updateVideo(completedEntity)
                        onProgressUpdate("COMPLETED", 100)

                        // Deduct daily video quota ONLY after verified COMPLETED status & valid URL
                        if (!isOwner) {
                            val (usedToday, _) = subscriptionRepo.getOrResetDailyUsage(user)
                            val todayStr = subscriptionRepo.getTodayDateString()
                            userDao.updateDailyVideoUsage(user.id, usedToday + 1, todayStr)
                        }
                        return Result.success(completedEntity)
                    }
                    "FAILED", "CANCELLED", "ERROR" -> {
                        throw IllegalStateException(
                            jobStatus.errorMessage?.ifBlank { null }
                                ?: jobStatus.statusMessage?.ifBlank { null }
                                ?: "Video generation failed on ${activeProvider.providerName}."
                        )
                    }
                    else -> {
                        videoCreationDao.updateVideoStatus(videoId, normalizedStatus, progress)
                        onProgressUpdate(normalizedStatus, progress)
                    }
                }

                pollCount++
                if (pollCount < maxPollAttempts) {
                    delay(pollIntervalMs)
                }
            }

            throw IllegalStateException("Video generation timed out waiting for ${activeProvider.providerName} to finish rendering.")
        } catch (e: CancellationException) {
            videoCreationDao.updateVideoStatus(videoId, "FAILED", 0, errorMessage = "Cancelled")
            throw e
        } catch (e: Exception) {
            val errMsg = e.message ?: "Unknown video generation error"
            videoCreationDao.updateVideoStatus(videoId, "FAILED", 0, errorMessage = errMsg)
            return Result.failure(Exception("Video generation failed: $errMsg. Your credits have NOT been charged."))
        }
    }

    suspend fun updateLocalVideoPath(videoId: String, localPath: String) {
        videoCreationDao.updateLocalVideoPath(videoId, localPath)
    }

    suspend fun deleteVideo(id: String) {
        videoCreationDao.deleteVideo(id)
    }

    /**
     * Preserved for startup initialization compatibility — never fabricates fake video URLs.
     */
    suspend fun initializeSampleCreations(userId: String) {
        // Intentionally a no-op: do not insert fabricated video renders or dummy URLs.
    }
}
