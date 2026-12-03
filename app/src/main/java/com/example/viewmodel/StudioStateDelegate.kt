package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import com.example.data.local.dao.ImageCreationDao
import com.example.data.local.entity.ImageCreationEntity
import com.example.data.remote.FirestoreGenerationJobDoc
import com.example.data.remote.FirestoreGenerationRepository
import com.example.data.remote.SafetyFilter
import com.example.data.remote.engine.AiProviderRegistry
import com.example.data.remote.engine.GeminiErrorClassifier
import com.example.data.remote.engine.ImageAspectRatio
import com.example.data.remote.engine.ImageEditOperation
import com.example.data.remote.engine.ImageEditRequest
import com.example.data.remote.engine.ImageGenerationRequest
import com.example.data.remote.engine.ImageResolution
import com.example.data.remote.engine.NuviaGeminiCoordinator
import com.example.util.MediaDownloadManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

enum class StudioSubTab(val title: String) {
    CREATE_IMAGE("Create Image"),
    EDIT_IMAGE("Edit Image"),
    CREATE_VIDEO("Create Video"),
    HISTORY("History"),
    SETTINGS("Settings")
}

sealed class ImageStudioStatus {
    data object Idle : ImageStudioStatus()
    data class Loading(val stageLabel: String, val isEditing: Boolean = false) : ImageStudioStatus()
    data class Success(val resultImage: ImageCreationEntity, val beforeImageUri: String? = null) : ImageStudioStatus()
    data class Error(val message: String, val canRetry: Boolean = true) : ImageStudioStatus()
}

data class ImageStudioUiState(
    val prompt: String = "",
    val selectedStyle: String = "Photorealistic",
    val selectedAspectRatio: ImageAspectRatio = ImageAspectRatio.SQUARE_1_1,
    val selectedResolution: ImageResolution = ImageResolution.RES_1K,
    val referenceImageUri: String? = null,
    val editSourceImageUri: String? = null,
    val editOperation: ImageEditOperation = ImageEditOperation.EDIT,
    val editInstruction: String = "",
    val replacementBackgroundPrompt: String = "",
    val status: ImageStudioStatus = ImageStudioStatus.Idle
)

class ImageStudioDelegate(
    private val application: Application,
    private val imageCreationDao: ImageCreationDao,
    private val firestoreGenRepo: FirestoreGenerationRepository,
    private val scope: CoroutineScope,
    private val toastEmitter: MutableStateFlow<String?>
) {
    private val _uiState = MutableStateFlow(ImageStudioUiState())
    val uiState: StateFlow<ImageStudioUiState> = _uiState.asStateFlow()

    private var lastWasEdit: Boolean = false

    fun setPrompt(value: String) {
        _uiState.value = _uiState.value.copy(prompt = value)
    }

    fun setStyle(style: String) {
        _uiState.value = _uiState.value.copy(selectedStyle = style)
    }

    fun setAspectRatio(aspectRatio: ImageAspectRatio) {
        _uiState.value = _uiState.value.copy(selectedAspectRatio = aspectRatio)
    }

    fun setResolution(resolution: ImageResolution) {
        _uiState.value = _uiState.value.copy(selectedResolution = resolution)
    }

    fun setReferenceImageUri(uri: String?) {
        _uiState.value = _uiState.value.copy(referenceImageUri = uri)
    }

    fun setEditSourceImageUri(uri: String?) {
        _uiState.value = _uiState.value.copy(editSourceImageUri = uri)
    }

    fun setEditOperation(operation: ImageEditOperation) {
        _uiState.value = _uiState.value.copy(editOperation = operation)
    }

    fun setEditInstruction(instruction: String) {
        _uiState.value = _uiState.value.copy(editInstruction = instruction)
    }

    fun setReplacementBackgroundPrompt(prompt: String) {
        _uiState.value = _uiState.value.copy(replacementBackgroundPrompt = prompt)
    }

    fun previewSavedImage(entity: ImageCreationEntity) {
        _uiState.value = _uiState.value.copy(
            status = ImageStudioStatus.Success(
                resultImage = entity,
                beforeImageUri = entity.sourceImageUri
            )
        )
    }

    fun generateImage(userId: String) {
        val state = _uiState.value
        val cleanPrompt = state.prompt.trim()
        if (cleanPrompt.isBlank()) {
            toastEmitter.value = "Please describe the image you want to create."
            return
        }

        val safetyCheck = SafetyFilter.checkContent(cleanPrompt)
        if (!safetyCheck.isAllowed) {
            _uiState.value = state.copy(
                status = ImageStudioStatus.Error(
                    message = safetyCheck.reason ?: "Prompt blocked by NUVIA AI safety policy.",
                    canRetry = false
                )
            )
            return
        }

        lastWasEdit = false
        scope.launch {
            _uiState.value = _uiState.value.copy(
                status = ImageStudioStatus.Loading(
                    stageLabel = if (state.referenceImageUri != null) {
                        "Reimagining reference photo with ${AiProviderRegistry.config.value.imageModelName}..."
                    } else {
                        "Generating ${state.selectedResolution.label} ${state.selectedAspectRatio.label} artwork..."
                    },
                    isEditing = false
                )
            )

            try {
                val refBitmap: Bitmap? = state.referenceImageUri?.let {
                    MediaDownloadManager.loadBitmapFromSource(application, it)
                }

                val cfg = AiProviderRegistry.config.value
                val dedup = "studio_gen:$userId:${cleanPrompt.lowercase().hashCode()}:${state.selectedAspectRatio.label}:${state.selectedResolution.label}"
                val res = NuviaGeminiCoordinator.instance.executeImageGenerationResilient(
                    dedupKey = dedup,
                    request = ImageGenerationRequest(
                        prompt = cleanPrompt,
                        style = state.selectedStyle,
                        aspectRatio = state.selectedAspectRatio,
                        resolution = state.selectedResolution,
                        referenceBitmap = refBitmap,
                        modelOverride = cfg.imageModelName
                    )
                )

                res.fold(
                    onSuccess = { generated ->
                        val localUri = MediaDownloadManager.saveBitmapToAppStorage(application, generated.bitmap, "nuvia_studio")
                        val imageId = "img_${UUID.randomUUID().toString().take(8)}"
                        val entity = ImageCreationEntity(
                            id = imageId,
                            userId = userId,
                            prompt = cleanPrompt,
                            style = state.selectedStyle,
                            aspectRatio = generated.aspectRatio,
                            resolution = generated.resolution,
                            mode = if (refBitmap != null) "img2img" else "text_to_image",
                            sourceImageUri = state.referenceImageUri,
                            localImagePath = localUri,
                            providerId = generated.providerId,
                            modelName = generated.modelName,
                            status = "COMPLETED"
                        )
                        imageCreationDao.insertImage(entity)
                        firestoreGenRepo.saveGenerationJob(
                            FirestoreGenerationJobDoc(
                                id = imageId,
                                userId = userId,
                                mediaType = "image",
                                operationType = entity.mode,
                                prompt = cleanPrompt,
                                aspectRatio = entity.aspectRatio,
                                resolution = entity.resolution,
                                providerId = entity.providerId,
                                modelName = entity.modelName,
                                status = "COMPLETED",
                                localUri = localUri
                            )
                        )
                        _uiState.value = _uiState.value.copy(
                            status = ImageStudioStatus.Success(
                                resultImage = entity,
                                beforeImageUri = state.referenceImageUri
                            )
                        )
                        toastEmitter.value = "Image generated successfully (${entity.resolution})!"
                    },
                    onFailure = { err ->
                        val friendly = GeminiErrorClassifier.classify(err).userFriendlyMessage
                        _uiState.value = _uiState.value.copy(
                            status = ImageStudioStatus.Error(
                                message = friendly,
                                canRetry = true
                            )
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    status = ImageStudioStatus.Error(
                        message = GeminiErrorClassifier.classify(e).userFriendlyMessage,
                        canRetry = true
                    )
                )
            }
        }
    }

    fun editImage(userId: String) {
        val state = _uiState.value
        val sourceUri = state.editSourceImageUri
        if (sourceUri.isNullOrBlank()) {
            toastEmitter.value = "Please pick an image first to edit."
            return
        }

        val effectiveInstruction = when (state.editOperation) {
            ImageEditOperation.REMOVE_BACKGROUND -> "Remove background cleanly"
            ImageEditOperation.REPLACE_BACKGROUND -> state.replacementBackgroundPrompt.trim().ifBlank { state.editInstruction.trim() }
            ImageEditOperation.IMAGE_TO_IMAGE, ImageEditOperation.EDIT -> state.editInstruction.trim()
        }

        if (state.editOperation != ImageEditOperation.REMOVE_BACKGROUND && effectiveInstruction.isBlank()) {
            toastEmitter.value = "Please describe the edit or new background you want."
            return
        }

        val safetyCheck = SafetyFilter.checkContent(effectiveInstruction)
        if (!safetyCheck.isAllowed) {
            _uiState.value = state.copy(
                status = ImageStudioStatus.Error(
                    message = safetyCheck.reason ?: "Edit blocked by NUVIA AI safety policy.",
                    canRetry = false
                )
            )
            return
        }

        lastWasEdit = true
        scope.launch {
            _uiState.value = _uiState.value.copy(
                status = ImageStudioStatus.Loading(
                    stageLabel = "Applying ${state.editOperation.displayName}...",
                    isEditing = true
                )
            )

            try {
                val srcBitmap = MediaDownloadManager.loadBitmapFromSource(application, sourceUri)
                    ?: throw IllegalStateException("Could not load selected image from storage.")

                val cfg = AiProviderRegistry.config.value
                val dedup = "studio_edit:$userId:${state.editOperation.id}:${effectiveInstruction.lowercase().hashCode()}:${sourceUri.hashCode()}"
                val res = NuviaGeminiCoordinator.instance.executeImageEditResilient(
                    dedupKey = dedup,
                    request = ImageEditRequest(
                        sourceBitmap = srcBitmap,
                        instruction = effectiveInstruction,
                        operation = state.editOperation,
                        replacementBackgroundPrompt = state.replacementBackgroundPrompt.takeIf { it.isNotBlank() },
                        aspectRatio = state.selectedAspectRatio,
                        resolution = state.selectedResolution,
                        modelOverride = cfg.imageEditingModelName
                    )
                )

                res.fold(
                    onSuccess = { edited ->
                        val localUri = MediaDownloadManager.saveBitmapToAppStorage(application, edited.bitmap, "nuvia_edit")
                        val imageId = "edit_${UUID.randomUUID().toString().take(8)}"
                        val entity = ImageCreationEntity(
                            id = imageId,
                            userId = userId,
                            prompt = effectiveInstruction,
                            style = state.editOperation.displayName,
                            aspectRatio = edited.aspectRatio,
                            resolution = edited.resolution,
                            mode = state.editOperation.id,
                            sourceImageUri = sourceUri,
                            localImagePath = localUri,
                            providerId = edited.providerId,
                            modelName = edited.modelName,
                            status = "COMPLETED"
                        )
                        imageCreationDao.insertImage(entity)
                        firestoreGenRepo.saveGenerationJob(
                            FirestoreGenerationJobDoc(
                                id = imageId,
                                userId = userId,
                                mediaType = "image",
                                operationType = state.editOperation.id,
                                prompt = effectiveInstruction,
                                aspectRatio = entity.aspectRatio,
                                resolution = entity.resolution,
                                providerId = entity.providerId,
                                modelName = entity.modelName,
                                status = "COMPLETED",
                                localUri = localUri
                            )
                        )
                        _uiState.value = _uiState.value.copy(
                            status = ImageStudioStatus.Success(
                                resultImage = entity,
                                beforeImageUri = sourceUri
                            )
                        )
                        toastEmitter.value = "${state.editOperation.displayName} completed!"
                    },
                    onFailure = { err ->
                        _uiState.value = _uiState.value.copy(
                            status = ImageStudioStatus.Error(
                                message = err.localizedMessage ?: "Image editing failed. Please retry.",
                                canRetry = true
                            )
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    status = ImageStudioStatus.Error(
                        message = e.localizedMessage ?: "Unexpected error while editing image.",
                        canRetry = true
                    )
                )
            }
        }
    }

    fun retryLastAction(userId: String) {
        if (lastWasEdit) editImage(userId) else generateImage(userId)
    }

    fun saveToDeviceGallery(context: Context, sourceUri: String, prompt: String) {
        scope.launch {
            val res = MediaDownloadManager.saveImageSourceToGallery(context, sourceUri, prompt)
            res.onSuccess {
                toastEmitter.value = "Saved to Pictures/NuviaAI in your Gallery."
            }.onFailure { err ->
                toastEmitter.value = err.localizedMessage ?: "Failed to save image to Gallery."
            }
        }
    }

    fun shareImage(context: Context, sourceUri: String, caption: String) {
        scope.launch {
            MediaDownloadManager.shareImageSource(context, sourceUri, caption)
        }
    }

    fun deleteImage(imageId: String) {
        scope.launch {
            imageCreationDao.deleteImage(imageId)
            firestoreGenRepo.deleteGenerationJob(imageId)
            val currentStatus = _uiState.value.status
            if (currentStatus is ImageStudioStatus.Success && currentStatus.resultImage.id == imageId) {
                _uiState.value = _uiState.value.copy(status = ImageStudioStatus.Idle)
            }
            toastEmitter.value = "Image deleted."
        }
    }
}
