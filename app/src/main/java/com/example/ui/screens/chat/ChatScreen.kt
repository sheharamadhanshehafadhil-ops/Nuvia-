package com.example.ui.screens.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Upload
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.util.ImageDownloadHelper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.entity.MessageEntity
import com.example.ui.components.AttachmentOptionsDialog
import com.example.ui.components.ExportSessionDialog
import com.example.ui.components.LanguageSelectorDialog
import com.example.ui.components.LiveVoiceAssistantDialog
import com.example.ui.components.NuviaLogoSymbol
import com.example.ui.components.PromptTemplatesDialog
import com.example.ui.components.QuickToolsDialog
import com.example.ui.components.VoiceInputOverlay
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBg
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaPurple
import com.example.ui.theme.NuviaSurface
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.components.FloatingMessageComposer
import com.example.ui.components.FormattedAiMessage
import com.example.ui.components.NuviaTopBar
import com.example.ui.theme.NuviaViolet
import com.example.ui.theme.NuviaVioletGlow
import com.example.util.AudioPermissionHelper
import com.example.util.AudioPermissionRationaleDialog
import com.example.util.MultilingualManager
import com.example.util.SupportedLanguage
import com.example.util.getDisplayNameFromUri
import com.example.util.rememberAudioPermissionState
import com.example.viewmodel.AppNavTab
import com.example.viewmodel.AttachmentState
import com.example.viewmodel.MainViewModel

@Composable
fun ChatScreen(
    viewModel: MainViewModel,
    onOpenMenu: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.setNavTab(AppNavTab.HOME)
    }

    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val messages by viewModel.activeMessages.collectAsState()
    val conversations by viewModel.conversationList.collectAsState()
    val activeConvId by viewModel.activeConversationId.collectAsState()
    val messageInput by viewModel.messageInput.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val attachment by viewModel.attachment.collectAsState()
    val isListeningVoice by viewModel.isListeningVoice.collectAsState()
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()
    val activeThinkingLanguageCode by viewModel.activeThinkingLanguageCode.collectAsState()
    val activeIsDeepReasoning by viewModel.activeIsDeepReasoning.collectAsState()

    val activeTitle = remember(conversations, activeConvId) {
        conversations.firstOrNull { it.id == activeConvId }?.title?.takeIf {
            it.isNotBlank() && it != "New Chat" && it != "Welcome to Nuvia AI"
        }
    }

    var showAttachmentDialog by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showAudioPermissionDialog by remember { mutableStateOf(false) }
    var previewImageUrl by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    // Audio Permission Check & Request Logic
    val audioPermissionState = rememberAudioPermissionState(
        onPermissionGranted = {
            viewModel.startVoiceInput(context)
        },
        onPermissionDenied = {
            showAudioPermissionDialog = true
        }
    )

    // Image Picker Launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            val fileName = getDisplayNameFromUri(context, it) ?: "image_attachment.jpg"
            viewModel.setAttachment(type = "image", uri = it.toString(), name = fileName)
        }
    }

    // Document Picker Launcher
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val fileName = getDisplayNameFromUri(context, it) ?: "document_attachment.pdf"
            viewModel.setAttachment(type = "document", uri = it.toString(), name = fileName)
        }
    }

    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, isGenerating) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NuviaBackground)
    ) {
        val showPromptLibrary by viewModel.showPromptLibraryDialog.collectAsState()
        val showQuickTools by viewModel.showQuickToolsDialog.collectAsState()
        val showLiveVoice by viewModel.showLiveVoiceDialog.collectAsState()
        val liveVoiceTranscript by viewModel.liveVoiceTranscript.collectAsState()
        val lastAiSpokenReply by viewModel.lastAiSpokenReply.collectAsState()
        val isSpeakingTts by viewModel.isSpeakingTts.collectAsState()
        val voiceRmsLevel by viewModel.voiceRmsLevel.collectAsState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .align(Alignment.Center)
        ) {
            // Minimal Chat Top Bar: Menu left, NUVIA AI (or chat title) center, Profile avatar right
            NuviaTopBar(
                user = currentUser,
                onMenuClick = onOpenMenu,
                onProfileClick = { viewModel.setNavTab(AppNavTab.PROFILE) },
                titleOverride = activeTitle ?: "NUVIA AI",
                onLogoClick = { viewModel.setNavTab(AppNavTab.HOME) }
            )

            // Quiet Workspace Controls Strip (Language, Live Voice, Prompt Tools, Export)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(NuviaSurface)
                            .border(1.dp, NuviaCardBorder, RoundedCornerShape(16.dp))
                            .clickable { showLanguagePicker = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("chat_language_badge"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = selectedLanguage.flagEmoji, fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = selectedLanguage.name,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = NuviaTextSecondary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp
                            )
                        )
                    }
                }
                item {
                    ChatFeatureChip(
                        icon = Icons.Default.Mic,
                        label = "Live Voice",
                        tint = NuviaVioletGlow,
                        onClick = { viewModel.openLiveVoice() }
                    )
                }
                item {
                    ChatFeatureChip(
                        icon = Icons.Default.AutoAwesome,
                        label = "Prompts",
                        tint = NuviaTextSecondary,
                        onClick = { viewModel.openPromptLibrary() }
                    )
                }
                item {
                    ChatFeatureChip(
                        icon = Icons.Default.EditNote,
                        label = "Tools",
                        tint = NuviaTextSecondary,
                        onClick = { viewModel.openQuickTools() }
                    )
                }
                if (messages.isNotEmpty()) {
                    item {
                        ChatFeatureChip(
                            icon = Icons.Default.Share,
                            label = "Export",
                            tint = NuviaTextSecondary,
                            onClick = { viewModel.openExportActiveSession() }
                        )
                    }
                }
            }

            // Messages area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (messages.isEmpty()) {
                    WelcomeSuggestedPrompts(
                        selectedLanguage = selectedLanguage,
                        onPromptClick = { prompt, type ->
                            if (type == "image_picker") {
                                imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            } else {
                                viewModel.sendMessage(prompt)
                            }
                        }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("chat_message_list"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val isLast = messages.lastOrNull()?.id == msg.id
                            val isStreamingThisMessage = isGenerating && isLast && msg.sender == "nuvia"
                            val effectiveLang = msg.language ?: activeThinkingLanguageCode
                            ChatMessageItem(
                                message = msg,
                                isStreaming = isStreamingThisMessage,
                                isGenerating = isGenerating,
                                thinkingLanguageCode = effectiveLang,
                                isDeepReasoning = activeIsDeepReasoning,
                                onCopy = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Nuvia AI", msg.content))
                                    viewModel.setToastMessage("Copied to clipboard")
                                },
                                onRegenerate = {
                                    viewModel.regenerateMessage(msg.id)
                                },
                                onSpeak = {
                                    viewModel.speakText(msg.content)
                                },
                                onSaveMemory = {
                                    viewModel.saveMessageAsMemory(msg.content)
                                },
                                onShare = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "NUVIA AI")
                                        putExtra(Intent.EXTRA_TEXT, msg.content)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share NUVIA response"))
                                },
                                onCodeCopied = {
                                    viewModel.setToastMessage("Code copied to clipboard")
                                },
                                onImageClick = { previewImageUrl = it }
                            )
                        }

                        val hasStreamingAiMessage = messages.lastOrNull()?.sender == "nuvia"
                        if (isGenerating && !hasStreamingAiMessage) {
                            item {
                                ThinkingIndicator(
                                    languageCode = activeThinkingLanguageCode,
                                    isDeepReasoning = activeIsDeepReasoning
                                )
                            }
                        }
                    }
                }
            }

            // Accessible Floating Rounded Message Composer
            FloatingMessageComposer(
                text = messageInput,
                onTextChange = { viewModel.setMessageInput(it) },
                onSend = { viewModel.sendMessage() },
                onAttachClick = { showAttachmentDialog = true },
                onVoiceClick = { audioPermissionState.requestPermission() },
                attachment = attachment,
                onRemoveAttachment = { viewModel.clearAttachment() },
                isGenerating = isGenerating,
                placeholder = "Message NUVIA...",
                attachTestTag = "chat_attach_button",
                inputTestTag = "chat_text_input",
                micTestTag = "chat_voice_button",
                sendTestTag = "chat_send_button"
            )
        }

        // Prompt Library Dialog
        if (showPromptLibrary) {
            PromptTemplatesDialog(
                onSelectPrompt = { prompt ->
                    viewModel.setMessageInput(prompt)
                },
                onDismiss = { viewModel.closePromptLibrary() }
            )
        }

        // Quick Tools Dialog
        if (showQuickTools) {
            val initialType = viewModel.quickToolsInitialType.collectAsState().value
            QuickToolsDialog(
                initialTool = initialType,
                onGeneratePrompt = { prompt ->
                    viewModel.sendMessage(prompt)
                },
                onDismiss = { viewModel.closeQuickTools() }
            )
        }

        // Live Voice Assistant Dialog
        if (showLiveVoice) {
            LiveVoiceAssistantDialog(
                isListening = isListeningVoice,
                isSpeaking = isSpeakingTts,
                transcript = liveVoiceTranscript,
                lastAiReply = lastAiSpokenReply,
                languageName = selectedLanguage.name,
                onStartListening = { audioPermissionState.requestPermission() },
                onStopListening = { viewModel.stopVoiceInput() },
                onStopSpeaking = { viewModel.stopSpeaking() },
                onDismiss = { viewModel.closeLiveVoice() }
            )
        }

        // Attachment Sheet / Dialog
        if (showAttachmentDialog) {
            AttachmentOptionsDialog(
                onDismiss = { showAttachmentDialog = false },
                onPickImage = { imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onPickDocument = { docPickerLauncher.launch("*/*") },
                onUseVoice = {
                    showAttachmentDialog = false
                    audioPermissionState.requestPermission()
                }
            )
        }

        // Audio Permission Rationale / Settings Dialog
        if (showAudioPermissionDialog) {
            AudioPermissionRationaleDialog(
                onDismiss = { showAudioPermissionDialog = false },
                onConfirmRequest = {
                    showAudioPermissionDialog = false
                    audioPermissionState.requestPermission()
                },
                onOpenSettings = {
                    showAudioPermissionDialog = false
                    audioPermissionState.openSettings()
                },
                isPermanentlyDenied = !audioPermissionState.hasPermission
            )
        }

        // Language Selector Dialog
        if (showLanguagePicker) {
            LanguageSelectorDialog(
                currentLanguageCode = selectedLanguage.code,
                onLanguageSelected = { lang ->
                    viewModel.selectLanguage(lang)
                },
                onDismiss = { showLanguagePicker = false }
            )
        }

        // Export Session Dialog
        val exportData by viewModel.exportSessionState.collectAsState()
        if (exportData != null) {
            val data = exportData!!
            ExportSessionDialog(
                sessionTitle = data.title,
                messages = data.messages,
                languageName = data.languageName,
                onDismiss = { viewModel.closeExportDialog() },
                onShowToast = { msg -> viewModel.setToastMessage(msg) }
            )
        }

        // Voice Input Overlay
        VoiceInputOverlay(
            isListening = isListeningVoice && !showLiveVoice,
            transcript = liveVoiceTranscript,
            rmsLevel = voiceRmsLevel,
            selectedLanguage = selectedLanguage,
            onLanguageChange = { viewModel.selectLanguage(it) },
            onStopListening = { viewModel.stopVoiceInput() },
            onSendTranscript = { query ->
                viewModel.sendMessage(query)
            }
        )

        // Fullscreen Image Preview Dialog
        if (previewImageUrl != null) {
            Dialog(onDismissRequest = { previewImageUrl = null }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF090D1A)),
                    border = BorderStroke(1.dp, NuviaCyan.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Picha / Visual Preview",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = NuviaCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            IconButton(
                                onClick = { previewImageUrl = null },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close preview",
                                    tint = NuviaTextPrimary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SubcomposeAsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(previewImageUrl)
                                .crossfade(true)
                                .build(),
                            loading = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(260.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = NuviaCyan)
                                }
                            },
                            contentDescription = "Full Preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 200.dp, max = 460.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Download to Gallery Button
                            Button(
                                onClick = {
                                    val url = previewImageUrl ?: return@Button
                                    coroutineScope.launch {
                                        ImageDownloadHelper.downloadAndSaveImageToGallery(
                                            context = context,
                                            imageUrl = url,
                                            prompt = "NUVIA AI Artwork (8K)"
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NuviaCyan),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FileDownload,
                                    contentDescription = "Pakua",
                                    tint = Color.Black,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Pakua Galari",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            // Share Button
                            Button(
                                onClick = {
                                    val url = previewImageUrl ?: return@Button
                                    coroutineScope.launch {
                                        ImageDownloadHelper.shareImage(
                                            context = context,
                                            imageUrl = url,
                                            prompt = "Picha niliyotengeneza kupitia NUVIA AI"
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2846)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Shiriki",
                                    tint = NuviaCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Shiriki Picha",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = NuviaCyan,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getDisplayNameFromUri(context: Context, uri: Uri): String? {
    if (uri.scheme == "content") {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx != -1) return cursor.getString(idx)
                }
            }
        } catch (_: Exception) {}
    }
    return uri.lastPathSegment
}

@Composable
private fun WelcomeSuggestedPrompts(
    selectedLanguage: SupportedLanguage,
    onPromptClick: (String, String?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        NuviaLogoSymbol(size = 52.dp)
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "What can I help you with?",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.SemiBold,
                color = NuviaTextPrimary,
                fontSize = 23.sp
            ),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { onPromptClick("Explain a complex topic simply with practical examples.", null) },
                shape = RoundedCornerShape(20.dp),
                color = NuviaSurface,
                border = BorderStroke(1.dp, NuviaCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = NuviaVioletGlow,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Explain clearly",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = NuviaTextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }

            Surface(
                onClick = { onPromptClick("Help me write a clear, well-structured message or document.", null) },
                shape = RoundedCornerShape(20.dp),
                color = NuviaSurface,
                border = BorderStroke(1.dp, NuviaCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = null,
                        tint = NuviaVioletGlow,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Draft & write",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = NuviaTextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatFeatureChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(NuviaSurface)
            .border(1.dp, NuviaCardBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                color = NuviaTextSecondary,
                fontSize = 11.sp
            )
        )
    }
}

@Composable
private fun ChatMessageItem(
    message: MessageEntity,
    isStreaming: Boolean = false,
    isGenerating: Boolean = false,
    thinkingLanguageCode: String = "en",
    isDeepReasoning: Boolean = false,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onSpeak: () -> Unit,
    onSaveMemory: () -> Unit,
    onShare: () -> Unit,
    onCodeCopied: () -> Unit = {},
    onImageClick: (String) -> Unit = {}
) {
    val isUser = message.sender == "user"
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val timeString = remember(message.timestamp) {
        try {
            java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(message.timestamp))
        } catch (_: Exception) {
            ""
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (isUser) {
            // Minimal Graphite User Message Bubble
            Card(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1D29)),
                border = BorderStroke(1.dp, NuviaViolet.copy(alpha = 0.32f)),
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .widthIn(max = 540.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Multimodal Image Attachment
                    if (message.attachmentUri != null && message.attachmentType == "image") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0E1017))
                                .border(1.dp, NuviaCardBorder, RoundedCornerShape(12.dp))
                                .clickable { onImageClick(message.attachmentUri) }
                        ) {
                            AsyncImage(
                                model = message.attachmentUri,
                                contentDescription = "Attached Image",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 140.dp, max = 220.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.7f))
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = "Image badge",
                                    tint = NuviaVioletGlow,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = message.attachmentName ?: "Image Attachment",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White,
                                        fontSize = 10.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    } else if (message.attachmentName != null || message.attachmentType == "document") {
                        // Multimodal Document Attachment
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF11131C))
                                .border(1.dp, NuviaCardBorder, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NuviaViolet.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = "Document attachment",
                                    tint = NuviaVioletGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = message.attachmentName ?: "Document.pdf",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = NuviaTextPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Attached File",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = NuviaTextMuted,
                                        fontSize = 10.5.sp
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    SelectionContainer {
                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color.White,
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp
                            )
                        )
                    }
                }
            }
        } else {
            // Minimal Clean Editorial AI Response
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalAlignment = Alignment.Top
            ) {
                NuviaLogoSymbol(size = 30.dp)
                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(NuviaSurface.copy(alpha = 0.55f))
                        .border(1.dp, NuviaCardBorder.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    if (message.content.isEmpty() && isStreaming) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            BouncingEllipsisIndicator(
                                dotSize = 7.dp,
                                dotColor = NuviaVioletGlow,
                                bounceHeight = 5.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = MultilingualManager.getThinkingLabel(
                                    languageCode = thinkingLanguageCode,
                                    isDeepReasoning = isDeepReasoning,
                                    isStreaming = false
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = NuviaVioletGlow,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                    } else {
                        FormattedAiMessage(
                            content = message.content,
                            onCodeCopied = onCodeCopied
                        )

                            if (isStreaming) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF0F172A).copy(alpha = 0.7f))
                                        .border(1.dp, NuviaCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    BouncingEllipsisIndicator(
                                        dotSize = 5.dp,
                                        dotColor = NuviaCyan,
                                        bounceHeight = 4.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = MultilingualManager.getThinkingLabel(
                                            languageCode = thinkingLanguageCode,
                                            isDeepReasoning = isDeepReasoning,
                                            isStreaming = true
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = NuviaCyan.copy(alpha = 0.9f),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }

                        // AI Generated Visual Attachment
                        if (message.attachmentUri != null && message.attachmentType == "image") {
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0A0F1D))
                                    .border(1.dp, NuviaCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .clickable { onImageClick(message.attachmentUri) }
                            ) {
                                SubcomposeAsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(message.attachmentUri)
                                        .crossfade(true)
                                        .build(),
                                    loading = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(200.dp)
                                                .background(Color(0xFF0E1424)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(28.dp),
                                                    color = NuviaCyan,
                                                    strokeWidth = 2.5.dp
                                                )
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Text(
                                                    text = "NUVIA AI inatayarisha picha ya 8K...",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = NuviaCyan,
                                                        fontSize = 11.5.sp
                                                    )
                                                )
                                            }
                                        }
                                    },
                                    error = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(160.dp)
                                                .background(Color(0xFF141926)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(
                                                    imageVector = Icons.Default.Image,
                                                    contentDescription = "Tap to load",
                                                    tint = NuviaCyan,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = "Bonyeza ili kufungua picha kamili",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = Color.White,
                                                        fontSize = 11.sp
                                                    )
                                                )
                                            }
                                        }
                                    },
                                    contentDescription = "AI Generated Visual",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 180.dp, max = 340.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )

                                // Overlay Badge: Fullscreen Hint
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.7f))
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Image,
                                        contentDescription = "Kukuza picha",
                                        tint = NuviaCyan,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Bonyeza kukuza (8K)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color.White,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "✨ Picha ya AI Imetengenezwa (Ultra HD)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = NuviaCyan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // Download Button
                                    TextButton(
                                        onClick = {
                                            val url = message.attachmentUri ?: return@TextButton
                                            coroutineScope.launch {
                                                ImageDownloadHelper.downloadAndSaveImageToGallery(
                                                    context = context,
                                                    imageUrl = url,
                                                    prompt = message.content
                                                )
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                        modifier = Modifier.height(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FileDownload,
                                            contentDescription = "Pakua",
                                            tint = NuviaCyan,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "Pakua",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = NuviaCyan,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(4.dp))

                                    // Share Button
                                    TextButton(
                                        onClick = {
                                            val url = message.attachmentUri ?: return@TextButton
                                            coroutineScope.launch {
                                                ImageDownloadHelper.shareImage(
                                                    context = context,
                                                    imageUrl = url,
                                                    prompt = message.content
                                                )
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                        modifier = Modifier.height(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = "Shiriki",
                                            tint = NuviaCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "Shiriki",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = NuviaCyan,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Clean Action Bar: Copy, Regenerate, Share (+ Speak & Save Memory)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                // Copy
                                IconButton(
                                    onClick = onCopy,
                                    modifier = Modifier.size(34.dp).testTag("msg_copy_btn_${message.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy",
                                        tint = NuviaTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                // Regenerate
                                IconButton(
                                    onClick = onRegenerate,
                                    enabled = !isGenerating,
                                    modifier = Modifier.size(34.dp).testTag("msg_regenerate_btn_${message.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Regenerate",
                                        tint = if (!isGenerating) NuviaTextSecondary else NuviaTextMuted,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                // Share
                                IconButton(
                                    onClick = onShare,
                                    modifier = Modifier.size(34.dp).testTag("msg_share_btn_${message.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Share",
                                        tint = NuviaTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                // Speak
                                IconButton(
                                    onClick = onSpeak,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Read aloud",
                                        tint = NuviaVioletGlow,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                // Save to Memory
                                IconButton(
                                    onClick = onSaveMemory,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BookmarkBorder,
                                        contentDescription = "Save to Memory",
                                        tint = NuviaTextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Text(
                                text = timeString,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = NuviaTextMuted,
                                    fontSize = 10.5.sp
                                )
                            )
                        }
                }
            }
        }
    }
}

@Composable
fun BouncingEllipsisIndicator(
    modifier: Modifier = Modifier,
    dotSize: Dp = 6.dp,
    dotColor: Color = NuviaCyan,
    bounceHeight: Dp = 5.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "bouncing_ellipsis_transition")

    val dot1Offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -1f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot1_y"
    )
    val dot2Offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -1f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, delayMillis = 140, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot2_y"
    )
    val dot3Offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -1f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, delayMillis = 280, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot3_y"
    )

    val dot1Alpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot1_alpha"
    )
    val dot2Alpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, delayMillis = 140, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot2_alpha"
    )
    val dot3Alpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, delayMillis = 280, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot3_alpha"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val density = LocalDensity.current
        val bouncePx = with(density) { bounceHeight.toPx() }

        Box(
            modifier = Modifier
                .offset(y = with(density) { (dot1Offset * bouncePx).toDp() })
                .size(dotSize)
                .alpha(dot1Alpha)
                .background(dotColor, CircleShape)
        )
        Box(
            modifier = Modifier
                .offset(y = with(density) { (dot2Offset * bouncePx).toDp() })
                .size(dotSize)
                .alpha(dot2Alpha)
                .background(dotColor, CircleShape)
        )
        Box(
            modifier = Modifier
                .offset(y = with(density) { (dot3Offset * bouncePx).toDp() })
                .size(dotSize)
                .alpha(dot3Alpha)
                .background(dotColor, CircleShape)
        )
    }
}

@Composable
private fun ThinkingIndicator(
    languageCode: String = "en",
    isDeepReasoning: Boolean = false
) {
    val statusText = MultilingualManager.getThinkingLabel(
        languageCode = languageCode,
        isDeepReasoning = isDeepReasoning,
        isStreaming = false
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(start = 42.dp, top = 6.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF131B32))
            .border(1.dp, NuviaCyan.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        BouncingEllipsisIndicator(
            dotSize = 6.dp,
            dotColor = NuviaCyan,
            bounceHeight = 5.dp
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodySmall.copy(
                color = NuviaCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

// Composer replaced by shared FloatingMessageComposer
