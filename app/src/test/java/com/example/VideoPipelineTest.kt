package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.UserEntity
import com.example.data.remote.IVideoGenerationProvider
import com.example.data.remote.VideoBackendConfig
import com.example.data.remote.VideoJobRequest
import com.example.data.remote.VideoJobResponse
import com.example.data.remote.SubscriptionManagementService
import com.example.data.repository.SubscriptionRepository
import com.example.data.repository.VideoRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VideoPipelineTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var subscriptionRepo: SubscriptionRepository
    private lateinit var videoRepo: VideoRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setProjectId("gen-lang-client-0692718582")
                    .setApplicationId("1:611550224195:android:test")
                    .setApiKey("test-api-key")
                    .build()
            )
        }
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val subService = SubscriptionManagementService(db.userDao(), context = context)
        subscriptionRepo = SubscriptionRepository(db.userDao(), subService)
        videoRepo = VideoRepository(
            videoCreationDao = db.videoCreationDao(),
            userDao = db.userDao(),
            subscriptionRepo = subscriptionRepo,
            pollIntervalMs = 1L,
            maxPollAttempts = 10
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `async poll completes with real url and deducts daily video quota once`() = runTest {
        val futureExpiry = System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L
        db.userDao().insertUser(
            UserEntity(
                id = "user_paid",
                displayName = "Paid User",
                email = "paid@example.com",
                isPremium = true,
                isVideoSubscribed = true,
                subscriptionStatus = "ACTIVE",
                planId = "weekly",
                planName = "Weekly Plan",
                subscriptionExpiryDate = futureExpiry,
                dailyVideosUsedToday = 0,
                lastVideoDate = ""
            )
        )

        var pollCount = 0
        val fakeGatewayProvider = object : IVideoGenerationProvider {
            override val providerId = "google_veo"
            override val providerName = "Google Veo 2"
            override val defaultModelName = "veo-2.0-generate-001"
            override fun isConfigured() = true
            override fun getConfigurationInfo() = VideoBackendConfig(
                providerId = providerId,
                providerName = providerName,
                apiKeyConfigured = true,
                apiUrl = "https://gateway.example.com",
                modelName = defaultModelName
            )

            override suspend fun createVideoJob(request: VideoJobRequest): Result<String> {
                return Result.success("remote_job_101")
            }

            override suspend fun checkJobStatus(jobId: String): Result<VideoJobResponse> {
                pollCount++
                return when (pollCount) {
                    1 -> Result.success(VideoJobResponse(jobId = jobId, status = "GENERATING", progress = 45))
                    2 -> Result.success(VideoJobResponse(jobId = jobId, status = "FINALIZING", progress = 85))
                    else -> Result.success(
                        VideoJobResponse(
                            jobId = jobId,
                            status = "COMPLETED",
                            progress = 100,
                            videoUrl = "https://cdn.example.com/renders/remote_job_101.mp4"
                        )
                    )
                }
            }
        }

        val result = videoRepo.generateVideo(
            userId = "user_paid",
            prompt = "A golden hour drone flight over Mount Kilimanjaro",
            duration = "15s",
            aspectRatio = "16:9",
            providerOverride = fakeGatewayProvider
        )

        assertTrue(result.isSuccess)
        val created = result.getOrThrow()
        assertEquals("COMPLETED", created.status)
        assertEquals("https://cdn.example.com/renders/remote_job_101.mp4", created.videoUrl)
        assertFalse(created.videoUrl.orEmpty().contains("storage.googleapis.com"))

        val updatedUser = db.userDao().getUserByIdSync("user_paid")!!
        assertEquals(1, updatedUser.dailyVideosUsedToday)
    }

    @Test
    fun `failed video job does not charge daily quota and supports retry`() = runTest {
        val futureExpiry = System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L
        db.userDao().insertUser(
            UserEntity(
                id = "user_retry",
                displayName = "Retry User",
                email = "retry@example.com",
                isPremium = true,
                isVideoSubscribed = true,
                subscriptionStatus = "ACTIVE",
                planId = "weekly",
                planName = "Weekly Plan",
                subscriptionExpiryDate = futureExpiry,
                dailyVideosUsedToday = 0,
                lastVideoDate = ""
            )
        )

        val failingProvider = object : IVideoGenerationProvider {
            override val providerId = "google_veo"
            override val providerName = "Google Veo 2"
            override val defaultModelName = "veo-2.0-generate-001"
            override fun isConfigured() = true
            override fun getConfigurationInfo() = VideoBackendConfig(
                providerId = providerId,
                providerName = providerName,
                apiKeyConfigured = true,
                apiUrl = "https://gateway.example.com",
                modelName = defaultModelName
            )

            override suspend fun createVideoJob(request: VideoJobRequest): Result<String> =
                Result.success("remote_fail_1")

            override suspend fun checkJobStatus(jobId: String): Result<VideoJobResponse> =
                Result.success(VideoJobResponse(jobId = jobId, status = "FAILED", errorMessage = "Backend render timeout"))
        }

        val firstAttempt = videoRepo.generateVideo(
            userId = "user_retry",
            prompt = "Sunset over Zanzibar harbor",
            providerOverride = failingProvider
        )
        assertTrue(firstAttempt.isFailure)

        val userAfterFail = db.userDao().getUserByIdSync("user_retry")!!
        assertEquals(0, userAfterFail.dailyVideosUsedToday)

        val storedVideos = videoRepo.getVideos("user_retry").first()
        assertEquals(1, storedVideos.size)
        val failedEntity = storedVideos.first()
        assertEquals("FAILED", failedEntity.status)
        assertEquals(null, failedEntity.videoUrl)

        val succeedingProvider = object : IVideoGenerationProvider by failingProvider {
            override suspend fun createVideoJob(request: VideoJobRequest): Result<String> =
                Result.success("remote_retry_ok")

            override suspend fun checkJobStatus(jobId: String): Result<VideoJobResponse> =
                Result.success(
                    VideoJobResponse(
                        jobId = jobId,
                        status = "COMPLETED",
                        progress = 100,
                        videoUrl = "https://cdn.example.com/renders/zanzibar.mp4"
                    )
                )
        }

        val retryAttempt = videoRepo.retryVideoJob(
            videoId = failedEntity.id,
            providerOverride = succeedingProvider
        )
        assertTrue(retryAttempt.isSuccess)
        val completedEntity = retryAttempt.getOrThrow()
        assertEquals("COMPLETED", completedEntity.status)
        assertNotEquals(null, completedEntity.videoUrl)
        assertEquals(1, db.userDao().getUserByIdSync("user_retry")!!.dailyVideosUsedToday)
    }
}
