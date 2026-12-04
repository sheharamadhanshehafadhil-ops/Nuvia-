package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import com.example.data.local.dao.ConversationDao
import com.example.data.local.dao.ImageCreationDao
import com.example.data.local.dao.MessageDao
import com.example.data.local.dao.UserDao
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.ImageCreationEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.remote.SafetyFilter
import com.example.data.remote.engine.AiProviderRegistry
import com.example.data.remote.engine.ApiUsageMonitor
import com.example.data.remote.engine.ChatGenerationOptions
import com.example.data.remote.engine.ChatTurnMessage
import com.example.data.remote.engine.GeminiErrorCategory
import com.example.data.remote.engine.GeminiErrorClassifier
import com.example.data.remote.engine.ImageAspectRatio
import com.example.data.remote.engine.ImageGenerationRequest
import com.example.data.remote.engine.ImageResolution
import com.example.data.remote.engine.NuviaGeminiCoordinator
import com.example.data.remote.engine.NuviaIntelligencePlanner
import com.example.data.remote.engine.QueryComplexity
import com.example.data.remote.engine.QuotaExhaustedUserException
import com.example.data.remote.engine.ResponseSpeedMode
import com.example.util.MediaDownloadManager
import com.example.util.MultilingualManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class StreamingMessageDelta(
    val conversationId: String,
    val messageId: String,
    val partialContent: String,
    val languageCode: String,
    val isDeepReasoning: Boolean
)

class ChatRepository(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val userDao: UserDao,
    private val memoryRepository: MemoryRepository,
    private val imageCreationDao: ImageCreationDao? = null
) {
    private val _liveStreamingMessage = MutableStateFlow<StreamingMessageDelta?>(null)
    val liveStreamingMessage: StateFlow<StreamingMessageDelta?> = _liveStreamingMessage.asStateFlow()

    private val inFlightSends = ConcurrentHashMap<String, CompletableDeferred<Result<MessageEntity>>>()

    fun getConversations(userId: String): Flow<List<ConversationEntity>> {
        return conversationDao.getConversationsForUser(userId)
    }

    fun searchConversations(userId: String, query: String): Flow<List<ConversationEntity>> {
        return conversationDao.searchConversations(userId, query)
    }

    fun getMessages(conversationId: String): Flow<List<MessageEntity>> {
        return messageDao.getMessagesForConversation(conversationId)
    }

    suspend fun getMessagesForConversationOnce(conversationId: String): List<MessageEntity> {
        return messageDao.getMessagesList(conversationId)
    }

    suspend fun createNewConversation(userId: String, title: String = "New Chat"): ConversationEntity {
        val id = "conv_${UUID.randomUUID().toString().take(8)}"
        val conv = ConversationEntity(
            id = id,
            userId = userId,
            title = title,
            preview = "Ready to assist you.",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            messageCount = 0
        )
        conversationDao.insertConversation(conv)
        return conv
    }

    suspend fun renameConversation(conversationId: String, newTitle: String) {
        conversationDao.renameConversation(conversationId, newTitle)
    }

    suspend fun getLatestConversation(userId: String): ConversationEntity? {
        return conversationDao.getLatestConversation(userId)
    }

    suspend fun getConversationById(id: String): ConversationEntity? {
        return conversationDao.getConversationById(id)
    }

    suspend fun deleteConversation(conversationId: String) {
        messageDao.deleteMessagesForConversation(conversationId)
        conversationDao.deleteConversation(conversationId)
    }

    suspend fun togglePinConversation(conversationId: String) {
        conversationDao.togglePin(conversationId)
    }

    suspend fun clearAllHistory(userId: String) {
        messageDao.deleteAllMessagesForUser(userId)
        conversationDao.deleteAllForUser(userId)
    }

    suspend fun sendMessage(
        context: Context,
        userId: String,
        conversationId: String,
        content: String,
        preferredLanguageCode: String = "auto",
        attachmentType: String? = null,
        attachmentUri: String? = null,
        attachmentName: String? = null,
        speedMode: ResponseSpeedMode = ResponseSpeedMode.ADAPTIVE,
        customInstructions: String = ""
    ): Result<MessageEntity> = withContext(Dispatchers.IO) {
        val normalizedContent = content.trim()
        val dedupFingerprint = "send:$conversationId:${normalizedContent.lowercase().hashCode()}:${attachmentUri.orEmpty()}"

        val existingInFlight = inFlightSends[dedupFingerprint]
        if (existingInFlight != null && !existingInFlight.isCompleted) {
            ApiUsageMonitor.recordDeduplicated("chat", AiProviderRegistry.config.value.chatModelName)
            return@withContext existingInFlight.await()
        }

        val sendDeferred = CompletableDeferred<Result<MessageEntity>>()
        val raced = inFlightSends.putIfAbsent(dedupFingerprint, sendDeferred)
        if (raced != null && !raced.isCompleted) {
            ApiUsageMonitor.recordDeduplicated("chat", AiProviderRegistry.config.value.chatModelName)
            return@withContext raced.await()
        }

        try {
            val result = executeSendMessageInternal(
                context = context,
                userId = userId,
                conversationId = conversationId,
                content = content,
                dedupKey = dedupFingerprint,
                preferredLanguageCode = preferredLanguageCode,
                attachmentType = attachmentType,
                attachmentUri = attachmentUri,
                attachmentName = attachmentName,
                speedMode = speedMode,
                customInstructions = customInstructions
            )
            sendDeferred.complete(result)
            result
        } catch (e: CancellationException) {
            sendDeferred.cancel(e)
            throw e
        } catch (t: Throwable) {
            val res = Result.failure<MessageEntity>(t)
            sendDeferred.complete(res)
            res
        } finally {
            inFlightSends.remove(dedupFingerprint, sendDeferred)
        }
    }

    private suspend fun executeSendMessageInternal(
        context: Context,
        userId: String,
        conversationId: String,
        content: String,
        dedupKey: String,
        preferredLanguageCode: String,
        attachmentType: String?,
        attachmentUri: String?,
        attachmentName: String?,
        speedMode: ResponseSpeedMode,
        customInstructions: String
    ): Result<MessageEntity> {
        // 1. Safety check
        val safetyCheck = SafetyFilter.checkContent(content)
        if (!safetyCheck.isAllowed) {
            val userMsg = MessageEntity(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                conversationId = conversationId,
                sender = "user",
                content = content,
                attachmentType = attachmentType,
                attachmentUri = attachmentUri,
                attachmentName = attachmentName,
                timestamp = System.currentTimeMillis(),
                status = "sent"
            )
            messageDao.insertMessage(userMsg)

            val refusalMsg = MessageEntity(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                conversationId = conversationId,
                sender = "nuvia",
                content = safetyCheck.reason ?: "Request cannot be completed due to safety policies.",
                timestamp = System.currentTimeMillis() + 100,
                status = "delivered"
            )
            messageDao.insertMessage(refusalMsg)
            conversationDao.updateLastMessage(conversationId, refusalMsg.content.take(60))
            return Result.success(refusalMsg)
        }

        // 2. Detect language & intent
        val detectedLang = MultilingualManager.detectLanguageFromText(content)
        val explicitSwitchLang = MultilingualManager.detectExplicitLanguageSwitchRequest(content)
        val effectiveLangCode = when {
            explicitSwitchLang != null && explicitSwitchLang.code != "auto" -> explicitSwitchLang.code
            preferredLanguageCode != "auto" -> preferredLanguageCode
            else -> detectedLang.code
        }

        // 3. Save User Message cleanly
        val userMsgId = "msg_${UUID.randomUUID().toString().take(8)}"
        val userMsg = MessageEntity(
            id = userMsgId,
            conversationId = conversationId,
            sender = "user",
            content = content,
            attachmentType = attachmentType,
            attachmentUri = attachmentUri,
            attachmentName = attachmentName,
            timestamp = System.currentTimeMillis(),
            status = "sent",
            language = detectedLang.code
        )
        messageDao.insertMessage(userMsg)

        // Update title automatically on first message
        val conv = conversationDao.getConversationById(conversationId)
        if (conv != null && (conv.title == "New Chat" || conv.title.isBlank() || conv.title == "Welcome to Nuvia AI")) {
            val autoTitle = content.take(36).trim()
            if (autoTitle.length >= 3) {
                conversationDao.renameConversation(conversationId, autoTitle)
            }
        }

        // 4. Load multimodal attachments (image, document, or audio)
        val attachedBitmap: Bitmap? = if (attachmentType == "image" && !attachmentUri.isNullOrBlank()) {
            MediaDownloadManager.loadBitmapFromSource(context, attachmentUri)
        } else null

        val attachedInline: Pair<ByteArray, String>? = if (
            (attachmentType == "document" || attachmentType == "audio") && !attachmentUri.isNullOrBlank()
        ) {
            MediaDownloadManager.readAttachmentInlineData(context, attachmentUri, attachmentName)
        } else null

        // 5. Image Generation Route (strictly guarded against questions/analysis false positives)
        if (NuviaIntelligencePlanner.shouldGenerateImage(content)) {
            val cleanSubject = NuviaIntelligencePlanner.extractCleanImagePrompt(content)
            val runtimeCfg = AiProviderRegistry.config.value

            val imgResult = NuviaGeminiCoordinator.instance.executeImageGenerationResilient(
                dedupKey = "img_chat:$conversationId:${cleanSubject.lowercase().hashCode()}",
                request = ImageGenerationRequest(
                    prompt = cleanSubject,
                    style = "Photorealistic",
                    aspectRatio = ImageAspectRatio.SQUARE_1_1,
                    resolution = ImageResolution.RES_1K,
                    referenceBitmap = attachedBitmap,
                    modelOverride = runtimeCfg.imageModelName
                )
            )
            userDao.incrementChatUsage(userId)

            return imgResult.fold(
                onSuccess = { generated ->
                    val savedUri = MediaDownloadManager.saveBitmapToAppStorage(context, generated.bitmap, "nuvia_chat")
                    val imageId = "img_${UUID.randomUUID().toString().take(8)}"
                    imageCreationDao?.insertImage(
                        ImageCreationEntity(
                            id = imageId,
                            userId = userId,
                            prompt = cleanSubject,
                            style = "Photorealistic",
                            aspectRatio = generated.aspectRatio,
                            resolution = generated.resolution,
                            mode = if (attachedBitmap != null) "img2img" else "text_to_image",
                            sourceImageUri = attachmentUri,
                            localImagePath = savedUri,
                            providerId = generated.providerId,
                            modelName = generated.modelName,
                            status = "COMPLETED"
                        )
                    )

                    val replyText = "Image generated using ${generated.modelName} (${generated.resolution}, ${generated.aspectRatio}).\n\nPrompt: \"$cleanSubject\""
                    val aiMsg = MessageEntity(
                        id = "msg_${UUID.randomUUID().toString().take(8)}",
                        conversationId = conversationId,
                        sender = "nuvia",
                        content = replyText,
                        attachmentType = "image",
                        attachmentUri = savedUri,
                        attachmentName = "NUVIA_${imageId}.png",
                        timestamp = System.currentTimeMillis(),
                        status = "delivered",
                        language = effectiveLangCode
                    )
                    messageDao.insertMessage(aiMsg)
                    conversationDao.updateLastMessage(conversationId, replyText.take(60))
                    Result.success(aiMsg)
                },
                onFailure = { err ->
                    val friendly = GeminiErrorClassifier.classify(err).userFriendlyMessage
                    val errText = "Image generation paused: $friendly"
                    val errorMsg = MessageEntity(
                        id = "msg_${UUID.randomUUID().toString().take(8)}",
                        conversationId = conversationId,
                        sender = "nuvia",
                        content = errText,
                        timestamp = System.currentTimeMillis(),
                        status = "error",
                        language = effectiveLangCode
                    )
                    messageDao.insertMessage(errorMsg)
                    conversationDao.updateLastMessage(conversationId, errText.take(60))
                    Result.failure(Exception(friendly, err))
                }
            )
        }

        // 6. Adaptive Complexity, Memory Context & Resilient Streaming AI Pipeline
        val historyMessages = messageDao.getMessagesList(conversationId)
            .filter { it.id != userMsgId && it.status != "error" }
            .takeLast(16)
            .map { ChatTurnMessage(isUser = it.sender == "user", text = it.content) }

        val complexity = NuviaIntelligencePlanner.classifyComplexity(
            prompt = content,
            hasImage = attachedBitmap != null,
            hasDocument = attachedInline != null,
            speedMode = speedMode,
            conversationTurnCount = historyMessages.size
        )
        val enableSearch = NuviaIntelligencePlanner.shouldUseWebSearch(content)

        val memories = memoryRepository.getMemoriesList(userId)
        val memoryContext = if (memories.isNotEmpty()) {
            "User profile memories:\n" + memories.joinToString("\n") { "- ${it.key}: ${it.value}" }
        } else ""

        val systemInstructionText = MultilingualManager.buildSystemInstruction(
            preferredLanguageCode = preferredLanguageCode,
            memoryContext = memoryContext,
            detectedInputLanguage = detectedLang,
            explicitRequestedLanguage = explicitSwitchLang,
            complexity = complexity,
            customInstructions = customInstructions,
            webSearchEnabled = enableSearch
        )

        val aiMsgId = "msg_${UUID.randomUUID().toString().take(8)}"
        val placeholderMsg = MessageEntity(
            id = aiMsgId,
            conversationId = conversationId,
            sender = "nuvia",
            content = "",
            timestamp = System.currentTimeMillis(),
            status = "streaming",
            language = effectiveLangCode
        )
        messageDao.insertMessage(placeholderMsg)
        _liveStreamingMessage.value = StreamingMessageDelta(
            conversationId = conversationId,
            messageId = aiMsgId,
            partialContent = "",
            languageCode = effectiveLangCode,
            isDeepReasoning = complexity == QueryComplexity.DEEP_REASONING
        )

        val generationOptions = ChatGenerationOptions(
            complexity = complexity,
            enableGoogleSearch = enableSearch,
            attachedBytes = attachedInline?.first,
            attachedMimeType = attachedInline?.second,
            explicitDeepMode = speedMode == ResponseSpeedMode.DEEP
        )
        var finalReply = ""
        var lastPersistAt = System.currentTimeMillis()

        try {
            NuviaGeminiCoordinator.instance.streamChatResilient(
                dedupKey = "$dedupKey:stream",
                history = historyMessages,
                userPrompt = content,
                systemInstruction = systemInstructionText,
                attachedImage = attachedBitmap,
                options = generationOptions
            ).collect { partial ->
                finalReply = partial
                _liveStreamingMessage.value = StreamingMessageDelta(
                    conversationId = conversationId,
                    messageId = aiMsgId,
                    partialContent = partial,
                    languageCode = effectiveLangCode,
                    isDeepReasoning = complexity == QueryComplexity.DEEP_REASONING
                )
                val now = System.currentTimeMillis()
                if (now - lastPersistAt >= 650L) {
                    lastPersistAt = now
                    messageDao.updateMessageContent(aiMsgId, partial)
                }
            }

            if (finalReply.isBlank()) {
                throw IllegalStateException("AI returned an empty response.")
            }

            val completedMsg = placeholderMsg.copy(
                content = finalReply,
                timestamp = System.currentTimeMillis(),
                status = "delivered",
                language = effectiveLangCode
            )
            messageDao.insertMessage(completedMsg)
            conversationDao.updateLastMessage(conversationId, finalReply.take(60))
            userDao.incrementChatUsage(userId)
            _liveStreamingMessage.value = null
            return Result.success(completedMsg)
        } catch (e: CancellationException) {
            _liveStreamingMessage.value = null
            throw e
        } catch (e: Exception) {
            val shouldSkipSyncFallback = e is QuotaExhaustedUserException && (
                e.category == GeminiErrorCategory.QUOTA_OR_RATE_LIMIT ||
                    e.category == GeminiErrorCategory.BILLING_REQUIRED_FOR_MODEL ||
                    e.category == GeminiErrorCategory.NETWORK_UNAVAILABLE
                )
            if (!shouldSkipSyncFallback) {
                // Attempt synchronous fallback if streaming transport failed before quota/network exhaustion
                val fallback = NuviaGeminiCoordinator.instance.executeChatResilient(
                    dedupKey = "$dedupKey:sync_fallback",
                    history = historyMessages,
                    userPrompt = content,
                    systemInstruction = systemInstructionText,
                    attachedImage = attachedBitmap,
                    options = generationOptions
                )
                if (fallback.isSuccess) {
                    val reply = fallback.getOrThrow()
                    val completedMsg = placeholderMsg.copy(
                        content = reply,
                        timestamp = System.currentTimeMillis(),
                        status = "delivered",
                        language = effectiveLangCode
                    )
                    messageDao.insertMessage(completedMsg)
                    conversationDao.updateLastMessage(conversationId, reply.take(60))
                    userDao.incrementChatUsage(userId)
                    _liveStreamingMessage.value = null
                    return Result.success(completedMsg)
                }
                val terminalErr = fallback.exceptionOrNull() ?: e
                val friendlyMessage = GeminiErrorClassifier.classify(terminalErr).userFriendlyMessage
                val failedMsg = placeholderMsg.copy(
                    content = friendlyMessage,
                    status = "error",
                    language = effectiveLangCode
                )
                messageDao.insertMessage(failedMsg)
                conversationDao.updateLastMessage(conversationId, failedMsg.content.take(60))
                _liveStreamingMessage.value = null
                return Result.failure(Exception(friendlyMessage, terminalErr))
            }

            val friendlyMessage = e.message ?: GeminiErrorClassifier.classify(e).userFriendlyMessage
            val failedMsg = placeholderMsg.copy(
                content = friendlyMessage,
                status = "error",
                language = effectiveLangCode
            )
            messageDao.insertMessage(failedMsg)
            conversationDao.updateLastMessage(conversationId, failedMsg.content.take(60))
            _liveStreamingMessage.value = null
            return Result.failure(Exception(friendlyMessage, e))
        }
    }

    suspend fun regenerateMessage(
        context: Context,
        userId: String,
        conversationId: String,
        aiMessageId: String,
        preferredLanguageCode: String = "auto",
        speedMode: ResponseSpeedMode = ResponseSpeedMode.ADAPTIVE,
        customInstructions: String = ""
    ): Result<MessageEntity> = withContext(Dispatchers.IO) {
        val allMessages = messageDao.getMessagesList(conversationId)
        val aiIndex = allMessages.indexOfFirst { it.id == aiMessageId }
        if (aiIndex == -1) {
            return@withContext Result.failure(IllegalArgumentException("Message not found"))
        }

        val userMsg = allMessages.take(aiIndex).lastOrNull { it.sender == "user" }
            ?: return@withContext Result.failure(IllegalArgumentException("No prompt found to regenerate"))

        val historyBeforeUser = allMessages.takeWhile { it.id != userMsg.id }
            .filter { it.status != "error" }
            .takeLast(16)
            .map { ChatTurnMessage(isUser = it.sender == "user", text = it.content) }

        val content = userMsg.content
        val detectedLang = MultilingualManager.detectLanguageFromText(content)
        val explicitSwitchLang = MultilingualManager.detectExplicitLanguageSwitchRequest(content)
        val effectiveLangCode = when {
            explicitSwitchLang != null && explicitSwitchLang.code != "auto" -> explicitSwitchLang.code
            preferredLanguageCode != "auto" -> preferredLanguageCode
            else -> detectedLang.code
        }

        val attachedBitmap: Bitmap? = if (userMsg.attachmentType == "image" && !userMsg.attachmentUri.isNullOrBlank()) {
            MediaDownloadManager.loadBitmapFromSource(context, userMsg.attachmentUri)
        } else null

        val attachedInline: Pair<ByteArray, String>? = if (
            (userMsg.attachmentType == "document" || userMsg.attachmentType == "audio") && !userMsg.attachmentUri.isNullOrBlank()
        ) {
            MediaDownloadManager.readAttachmentInlineData(context, userMsg.attachmentUri, userMsg.attachmentName)
        } else null

        val runtimeCfg = AiProviderRegistry.config.value

        if (NuviaIntelligencePlanner.shouldGenerateImage(content)) {
            val cleanSubject = NuviaIntelligencePlanner.extractCleanImagePrompt(content)
            val imgResult = NuviaGeminiCoordinator.instance.executeImageGenerationResilient(
                dedupKey = "regen_img:$aiMessageId",
                request = ImageGenerationRequest(
                    prompt = cleanSubject,
                    style = "Photorealistic",
                    aspectRatio = ImageAspectRatio.SQUARE_1_1,
                    resolution = ImageResolution.RES_1K,
                    referenceBitmap = attachedBitmap,
                    modelOverride = runtimeCfg.imageModelName
                )
            )
            return@withContext imgResult.fold(
                onSuccess = { generated ->
                    val savedUri = MediaDownloadManager.saveBitmapToAppStorage(context, generated.bitmap, "nuvia_regen")
                    val imageId = "img_${UUID.randomUUID().toString().take(8)}"
                    imageCreationDao?.insertImage(
                        ImageCreationEntity(
                            id = imageId,
                            userId = userId,
                            prompt = cleanSubject,
                            style = "Photorealistic",
                            aspectRatio = generated.aspectRatio,
                            resolution = generated.resolution,
                            mode = if (attachedBitmap != null) "img2img" else "text_to_image",
                            sourceImageUri = userMsg.attachmentUri,
                            localImagePath = savedUri,
                            providerId = generated.providerId,
                            modelName = generated.modelName,
                            status = "COMPLETED"
                        )
                    )
                    val reply = "Regenerated image via ${generated.modelName} (${generated.resolution}).\n\nPrompt: \"$cleanSubject\""
                    val updated = allMessages[aiIndex].copy(
                        content = reply,
                        attachmentType = "image",
                        attachmentUri = savedUri,
                        attachmentName = "NUVIA_${imageId}.png",
                        timestamp = System.currentTimeMillis(),
                        status = "delivered",
                        language = effectiveLangCode
                    )
                    messageDao.insertMessage(updated)
                    conversationDao.updateLastMessage(conversationId, reply.take(60))
                    Result.success(updated)
                },
                onFailure = { err ->
                    val friendly = GeminiErrorClassifier.classify(err).userFriendlyMessage
                    messageDao.updateMessageContent(aiMessageId, "Image regeneration paused: $friendly")
                    Result.failure(Exception(friendly, err))
                }
            )
        }

        val complexity = NuviaIntelligencePlanner.classifyComplexity(
            prompt = content,
            hasImage = attachedBitmap != null,
            hasDocument = attachedInline != null,
            speedMode = speedMode,
            conversationTurnCount = historyBeforeUser.size
        )
        val enableSearch = NuviaIntelligencePlanner.shouldUseWebSearch(content)

        val memories = memoryRepository.getMemoriesList(userId)
        val memoryContext = if (memories.isNotEmpty()) {
            "User profile memories:\n" + memories.joinToString("\n") { "- ${it.key}: ${it.value}" }
        } else ""
        val systemInstructionText = MultilingualManager.buildSystemInstruction(
            preferredLanguageCode = preferredLanguageCode,
            memoryContext = memoryContext,
            detectedInputLanguage = detectedLang,
            explicitRequestedLanguage = explicitSwitchLang,
            complexity = complexity,
            customInstructions = customInstructions,
            webSearchEnabled = enableSearch
        )

        messageDao.updateMessageContent(aiMessageId, "")
        _liveStreamingMessage.value = StreamingMessageDelta(
            conversationId = conversationId,
            messageId = aiMessageId,
            partialContent = "",
            languageCode = effectiveLangCode,
            isDeepReasoning = complexity == QueryComplexity.DEEP_REASONING
        )

        val generationOptions = ChatGenerationOptions(
            complexity = complexity,
            enableGoogleSearch = enableSearch,
            attachedBytes = attachedInline?.first,
            attachedMimeType = attachedInline?.second,
            explicitDeepMode = speedMode == ResponseSpeedMode.DEEP
        )
        var finalReply = ""
        var lastPersistAt = System.currentTimeMillis()

        return@withContext try {
            NuviaGeminiCoordinator.instance.streamChatResilient(
                dedupKey = "regen:$aiMessageId",
                history = historyBeforeUser,
                userPrompt = content,
                systemInstruction = systemInstructionText,
                attachedImage = attachedBitmap,
                options = generationOptions
            ).collect { partial ->
                finalReply = partial
                _liveStreamingMessage.value = StreamingMessageDelta(
                    conversationId = conversationId,
                    messageId = aiMessageId,
                    partialContent = partial,
                    languageCode = effectiveLangCode,
                    isDeepReasoning = complexity == QueryComplexity.DEEP_REASONING
                )
                val now = System.currentTimeMillis()
                if (now - lastPersistAt >= 650L) {
                    lastPersistAt = now
                    messageDao.updateMessageContent(aiMessageId, partial)
                }
            }
            if (finalReply.isBlank()) throw IllegalStateException("Empty response")
            val updated = allMessages[aiIndex].copy(
                content = finalReply,
                timestamp = System.currentTimeMillis(),
                status = "delivered",
                language = effectiveLangCode
            )
            messageDao.insertMessage(updated)
            conversationDao.updateLastMessage(conversationId, finalReply.take(60))
            _liveStreamingMessage.value = null
            Result.success(updated)
        } catch (e: CancellationException) {
            _liveStreamingMessage.value = null
            throw e
        } catch (e: Exception) {
            val friendly = GeminiErrorClassifier.classify(e).userFriendlyMessage
            messageDao.updateMessageContent(aiMessageId, friendly)
            _liveStreamingMessage.value = null
            Result.failure(Exception(friendly, e))
        }
    }
}

