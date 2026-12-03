package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ImageCreationEntity
import com.example.data.local.entity.UserEntity
import com.example.data.remote.SubscriptionManagementService
import com.example.data.remote.engine.AiProviderRegistry
import com.example.data.remote.engine.IImageGenerationProvider
import com.example.data.remote.engine.ImageGenerationRequest
import com.example.data.remote.engine.ImageGenerationResult
import com.example.data.remote.engine.RuntimeProviderConfig
import com.example.data.repository.AppFeature
import com.example.data.repository.FeatureAccessResult
import com.example.data.repository.FeatureGatingManager
import com.example.data.repository.SubscriptionRepository
import com.example.util.MediaDownloadManager
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ImageStudioTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        AiProviderRegistry.resetForTest()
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
    }

    @After
    fun tearDown() {
        AiProviderRegistry.resetForTest()
        db.close()
    }

    @Test
    fun `image creation dao inserts persists and deletes studio artwork`() = runTest {
        val sampleBitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val localUri = MediaDownloadManager.saveBitmapToAppStorage(context, sampleBitmap, "studio_test")
        assertTrue(localUri.startsWith("file://"))
        val file = File(android.net.Uri.parse(localUri).path!!)
        assertTrue(file.exists())

        val entity = ImageCreationEntity(
            id = "img_test_01",
            userId = "user_free",
            prompt = "Architectural villa at twilight",
            style = "Architecture",
            aspectRatio = "16:9",
            resolution = "2K",
            mode = "text_to_image",
            localImagePath = localUri,
            providerId = "firebase_ai",
            modelName = "gemini-nano-banana-2.1",
            status = "COMPLETED"
        )
        db.imageCreationDao().insertImage(entity)

        val stored = db.imageCreationDao().getImagesForUser("user_free").first()
        assertEquals(1, stored.size)
        assertEquals("2K", stored.first().resolution)

        db.imageCreationDao().deleteImage("img_test_01")
        val afterDelete = db.imageCreationDao().getImagesForUser("user_free").first()
        assertTrue(afterDelete.isEmpty())
    }

    @Test
    fun `image generation failure never emits a fallback image`() = runTest {
        val failingProvider = object : IImageGenerationProvider {
            override val providerId = "failing_gen"
            override val providerName = "Failing Gen"
            override val supportedModels = listOf("test-model")
            override suspend fun generateImage(request: ImageGenerationRequest): Result<ImageGenerationResult> {
                return Result.failure(IllegalStateException("Provider quota exceeded"))
            }
        }
        AiProviderRegistry.registerImageProvider(failingProvider)
        AiProviderRegistry.updateConfig(RuntimeProviderConfig(imageProviderId = "failing_gen"))

        val result = AiProviderRegistry.getImageProvider()
            .generateImage(ImageGenerationRequest(prompt = "Mountain sunrise"))
        assertTrue(result.isFailure)
        assertEquals("Provider quota exceeded", result.exceptionOrNull()?.message)
    }

    @Test
    fun `free user gets free chat while video studio remains credit gated`() = runTest {
        db.userDao().insertUser(
            UserEntity(
                id = "free_user",
                displayName = "Free User",
                email = "free@example.com",
                isPremium = false,
                subscriptionStatus = "FREE"
            )
        )
        val subService = SubscriptionManagementService(db.userDao(), context = context)
        val subRepo = SubscriptionRepository(db.userDao(), subService)
        val gating = FeatureGatingManager(db.userDao(), subRepo)

        val chatAccess = gating.evaluateFeatureAccess("free_user", AppFeature.UNLIMITED_CHAT)
        val videoAccess = gating.evaluateFeatureAccess("free_user", AppFeature.AI_VIDEO_STUDIO_GENERATE)

        assertTrue(chatAccess is FeatureAccessResult.Granted)
        assertTrue(videoAccess is FeatureAccessResult.RequiresUpgrade)
    }
}
