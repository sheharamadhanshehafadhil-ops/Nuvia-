package com.example.ui.screens.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AttachmentOptionsDialog
import com.example.ui.components.FloatingMessageComposer
import com.example.ui.components.NuviaLogoSymbol
import com.example.ui.components.NuviaTopBar
import com.example.ui.components.VoiceInputOverlay
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaSurface
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import com.example.ui.theme.NuviaViolet
import com.example.ui.theme.NuviaVioletGlow
import com.example.util.AudioPermissionRationaleDialog
import com.example.util.getDisplayNameFromUri
import com.example.util.rememberAudioPermissionState
import com.example.viewmodel.AppNavTab
import com.example.viewmodel.MainViewModel

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val messageInput by viewModel.messageInput.collectAsState()
    val attachment by viewModel.attachment.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val isListeningVoice by viewModel.isListeningVoice.collectAsState()
    val liveVoiceTranscript by viewModel.liveVoiceTranscript.collectAsState()
    val voiceRmsLevel by viewModel.voiceRmsLevel.collectAsState()
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()

    var showAttachmentDialog by remember { mutableStateOf(false) }
    var showAudioPermissionDialog by remember { mutableStateOf(false) }

    val audioPermissionState = rememberAudioPermissionState(
        onPermissionGranted = {
            viewModel.startVoiceInput(context)
        },
        onPermissionDenied = {
            showAudioPermissionDialog = true
        }
    )

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            val fileName = getDisplayNameFromUri(context, it) ?: "image_attachment.jpg"
            viewModel.setAttachment("image", it.toString(), fileName)
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val fileName = getDisplayNameFromUri(context, it) ?: "document_attachment.pdf"
            viewModel.setAttachment("document", it.toString(), fileName)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NuviaBackground)
    ) {
        // Subtle ambient violet radial lighting in the center backdrop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            NuviaViolet.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        radius = 680f
                    )
                )
        )

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Bar: Menu left, NUVIA AI center, Profile avatar right
            NuviaTopBar(
                user = currentUser,
                onMenuClick = onOpenMenu,
                onProfileClick = { viewModel.setNavTab(AppNavTab.PROFILE) }
            )

            // Center Workspace: Centered Question + Only Two Small Suggestion Prompts
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    NuviaLogoSymbol(size = 54.dp)

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "What can I help you with?",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = NuviaTextPrimary,
                            fontSize = 24.sp,
                            letterSpacing = (-0.3).sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("home_center_prompt")
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Strictly two small suggestion prompts
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MinimalSuggestionPill(
                            icon = Icons.Default.AutoAwesome,
                            label = "Explain clearly",
                            onClick = {
                                viewModel.sendMessageFromHome("Explain a complex topic simply with practical examples.")
                            },
                            modifier = Modifier.testTag("home_suggestion_1")
                        )

                        MinimalSuggestionPill(
                            icon = Icons.Default.EditNote,
                            label = "Draft & write",
                            onClick = {
                                viewModel.sendMessageFromHome("Help me write a clear, well-structured message or document.")
                            },
                            modifier = Modifier.testTag("home_suggestion_2")
                        )
                    }
                }
            }

            // Bottom Floating Rounded Message Composer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                FloatingMessageComposer(
                    text = messageInput,
                    onTextChange = { viewModel.setMessageInput(it) },
                    onSend = { viewModel.sendMessageFromHome() },
                    onAttachClick = { showAttachmentDialog = true },
                    onVoiceClick = { audioPermissionState.requestPermission() },
                    attachment = attachment,
                    onRemoveAttachment = { viewModel.clearAttachment() },
                    isGenerating = isGenerating,
                    placeholder = "Message NUVIA...",
                    attachTestTag = "home_attach_btn",
                    inputTestTag = "home_input_textfield",
                    micTestTag = "home_mic_btn",
                    sendTestTag = "home_send_btn"
                )
            }
        }

        if (showAttachmentDialog) {
            AttachmentOptionsDialog(
                onDismiss = { showAttachmentDialog = false },
                onPickImage = { imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onPickDocument = { documentPickerLauncher.launch("*/*") },
                onUseVoice = {
                    showAttachmentDialog = false
                    audioPermissionState.requestPermission()
                }
            )
        }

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

        VoiceInputOverlay(
            isListening = isListeningVoice,
            transcript = liveVoiceTranscript,
            rmsLevel = voiceRmsLevel,
            selectedLanguage = selectedLanguage,
            onLanguageChange = { viewModel.selectLanguage(it) },
            onStopListening = { viewModel.stopVoiceInput() },
            onSendTranscript = { query ->
                viewModel.sendMessageFromHome(query)
            }
        )
    }
}

@Composable
private fun MinimalSuggestionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = NuviaSurface,
        border = BorderStroke(1.dp, NuviaCardBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NuviaVioletGlow,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = NuviaTextSecondary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp
                ),
                maxLines = 1
            )
        }
    }
}
