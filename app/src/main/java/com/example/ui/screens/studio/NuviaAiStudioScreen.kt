package com.example.ui.screens.studio

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.engine.ImageAspectRatio
import com.example.data.remote.engine.ImageCategoryPreset
import com.example.data.remote.engine.ImageEditOperation
import com.example.data.remote.engine.ImageResolution
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBg
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaError
import com.example.ui.theme.NuviaSurface
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import com.example.ui.theme.NuviaViolet
import com.example.ui.theme.NuviaVioletGlow
import com.example.viewmodel.AppNavTab
import com.example.viewmodel.ImageStudioStatus
import com.example.viewmodel.ImageStudioUiState
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.StudioSubTab

@Composable
fun NuviaAiStudioScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.setNavTab(AppNavTab.HOME)
    }

    val context = LocalContext.current
    val initialSubTab by viewModel.studioInitialSubTab.collectAsState()
    var activeTab by remember { mutableStateOf(initialSubTab) }

    LaunchedEffect(initialSubTab) {
        activeTab = initialSubTab
    }

    val studioState by viewModel.imageStudioState.collectAsState()
    val runtimeConfig by viewModel.runtimeProviderConfig.collectAsState()
    val userImages by viewModel.userImages.collectAsState()
    val userVideos by viewModel.userVideos.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    val referenceImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.setStudioReferenceImage(it.toString()) }
    }

    val editSourcePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.setStudioEditSourceImage(it.toString()) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NuviaBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.setNavTab(AppNavTab.HOME) },
                    modifier = Modifier.testTag("studio_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = NuviaTextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "NUVIA AI Studio",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = NuviaTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    )
                    Text(
                        text = "Multimodal Image & Video Workspace",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = NuviaTextSecondary,
                            fontSize = 11.sp
                        )
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF0E382A),
                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f))
            ) {
                Text(
                    text = "FREE IMAGES",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF34D399),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Studio Navigation Sub-Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(StudioSubTab.entries) { tab ->
                val selected = tab == activeTab
                val icon: ImageVector = when (tab) {
                    StudioSubTab.CREATE_IMAGE -> Icons.Default.Image
                    StudioSubTab.EDIT_IMAGE -> Icons.Default.AutoFixHigh
                    StudioSubTab.CREATE_VIDEO -> Icons.Default.MovieCreation
                    StudioSubTab.HISTORY -> Icons.Default.History
                    StudioSubTab.SETTINGS -> Icons.Default.Settings
                }
                Surface(
                    onClick = { activeTab = tab },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) NuviaViolet.copy(alpha = 0.22f) else NuviaSurface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) NuviaVioletGlow else NuviaCardBorder
                    ),
                    modifier = Modifier.testTag("studio_tab_${tab.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.title,
                            tint = if (selected) NuviaVioletGlow else NuviaTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (selected) Color.White else NuviaTextSecondary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 12.5.sp
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        when (activeTab) {
            StudioSubTab.CREATE_IMAGE -> CreateImageTab(
                state = studioState,
                activeModel = runtimeConfig.imageModelName,
                onPromptChange = { viewModel.setStudioImagePrompt(it) },
                onStyleSelect = { viewModel.setStudioImageStyle(it) },
                onAspectRatioSelect = { viewModel.setStudioAspectRatio(it) },
                onResolutionSelect = { viewModel.setStudioResolution(it) },
                onPickReferencePhoto = {
                    referenceImagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onClearReferencePhoto = { viewModel.setStudioReferenceImage(null) },
                onGenerateClick = { viewModel.generateStudioImage() },
                onRetryClick = { viewModel.retryLastImageAction() },
                onDownloadClick = { uri, prompt -> viewModel.downloadStudioImage(context, uri, prompt) },
                onShareClick = { uri, caption -> viewModel.shareStudioImage(context, uri, caption) },
                onOpenInEditClick = { entity ->
                    viewModel.selectStudioImageForEdit(entity)
                    activeTab = StudioSubTab.EDIT_IMAGE
                },
                onAnimateInVideoClick = { entity -> viewModel.sendStudioImageToVideoStudio(entity) }
            )

            StudioSubTab.EDIT_IMAGE -> EditImageTab(
                state = studioState,
                activeModel = runtimeConfig.imageEditingModelName,
                onPickSourcePhoto = {
                    editSourcePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onOperationSelect = { viewModel.setStudioEditOperation(it) },
                onInstructionChange = { viewModel.setStudioEditInstruction(it) },
                onReplacementBgChange = { viewModel.setStudioReplacementBgPrompt(it) },
                onAspectRatioSelect = { viewModel.setStudioAspectRatio(it) },
                onResolutionSelect = { viewModel.setStudioResolution(it) },
                onApplyEditClick = { viewModel.editStudioImage() },
                onRetryClick = { viewModel.retryLastImageAction() },
                onDownloadClick = { uri, prompt -> viewModel.downloadStudioImage(context, uri, prompt) },
                onShareClick = { uri, caption -> viewModel.shareStudioImage(context, uri, caption) }
            )

            StudioSubTab.CREATE_VIDEO -> StudioCreateVideoTab(viewModel = viewModel)

            StudioSubTab.HISTORY -> StudioHistoryTab(
                images = userImages,
                videos = userVideos,
                onDownloadImage = { uri, prompt -> viewModel.downloadStudioImage(context, uri, prompt) },
                onShareImage = { uri, prompt -> viewModel.shareStudioImage(context, uri, prompt) },
                onEditImage = { img ->
                    viewModel.selectStudioImageForEdit(img)
                    activeTab = StudioSubTab.EDIT_IMAGE
                },
                onAnimateImage = { img -> viewModel.sendStudioImageToVideoStudio(img) },
                onDeleteImage = { id -> viewModel.deleteStudioImage(id) },
                onOpenVideo = { vid ->
                    viewModel.selectVideo(vid)
                    viewModel.setNavTab(AppNavTab.VIDEO_STUDIO)
                },
                onDownloadVideo = { vid -> viewModel.downloadVideoToGallery(context, vid) },
                onRetryVideo = { id -> viewModel.retryVideoJob(id) },
                onDeleteVideo = { id -> viewModel.deleteVideo(id) }
            )

            StudioSubTab.SETTINGS -> StudioSettingsTab(
                config = runtimeConfig,
                user = currentUser,
                onDefaultAspectRatioChange = { viewModel.setStudioAspectRatio(it) },
                onDefaultResolutionChange = { viewModel.setStudioResolution(it) },
                selectedAspectRatio = studioState.selectedAspectRatio,
                selectedResolution = studioState.selectedResolution,
                onOpenAdminControls = { viewModel.openAdminScreen() }
            )
        }
    }
}

@Composable
private fun CreateImageTab(
    state: ImageStudioUiState,
    activeModel: String,
    onPromptChange: (String) -> Unit,
    onStyleSelect: (String) -> Unit,
    onAspectRatioSelect: (ImageAspectRatio) -> Unit,
    onResolutionSelect: (ImageResolution) -> Unit,
    onPickReferencePhoto: () -> Unit,
    onClearReferencePhoto: () -> Unit,
    onGenerateClick: () -> Unit,
    onRetryClick: () -> Unit,
    onDownloadClick: (String, String) -> Unit,
    onShareClick: (String, String) -> Unit,
    onOpenInEditClick: (com.example.data.local.entity.ImageCreationEntity) -> Unit,
    onAnimateInVideoClick: (com.example.data.local.entity.ImageCreationEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("studio_create_image_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
                border = BorderStroke(1.dp, NuviaCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Prompt (Text-to-Image / Img2Img)",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = NuviaTextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = activeModel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = NuviaCyan,
                                fontSize = 10.5.sp
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.prompt,
                        onValueChange = onPromptChange,
                        placeholder = {
                            Text(
                                text = "Describe portraits, landscapes, products, architecture, anime, 3D art...",
                                color = NuviaTextMuted,
                                fontSize = 13.sp
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_image_prompt_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NuviaVioletGlow,
                            unfocusedBorderColor = NuviaCardBorder,
                            focusedContainerColor = Color(0xFF0A0C12),
                            unfocusedContainerColor = Color(0xFF0A0C12),
                            focusedTextColor = NuviaTextPrimary,
                            unfocusedTextColor = NuviaTextPrimary
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Optional Reference Image Attachment for Img2Img
                    if (state.referenceImageUri != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(NuviaSurface)
                                .border(1.dp, NuviaViolet.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = state.referenceImageUri,
                                contentDescription = "Reference photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Image-to-Image Reference Attached",
                                    color = NuviaTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "New generation will follow this visual reference.",
                                    color = NuviaTextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(onClick = onClearReferencePhoto, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Remove reference", tint = NuviaTextMuted)
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onPickReferencePhoto,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NuviaCardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_pick_reference_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = "Attach Reference Image",
                                tint = NuviaCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Add Reference Photo (Optional Image-to-Image)",
                                color = NuviaTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Visual Style Presets
        item {
            SectionTitle("Visual Category & Style")
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ImageCategoryPreset.entries) { preset ->
                    val selected = state.selectedStyle.equals(preset.label, ignoreCase = true)
                    ChoicePill(
                        label = preset.label,
                        selected = selected,
                        onClick = { onStyleSelect(preset.label) },
                        testTag = "studio_style_${preset.id}"
                    )
                }
            }
        }

        // Aspect Ratio & High Resolution
        item {
            SectionTitle("Aspect Ratio & Resolution")
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ImageAspectRatio.entries) { ratio ->
                    ChoicePill(
                        label = ratio.label,
                        selected = state.selectedAspectRatio == ratio,
                        onClick = { onAspectRatioSelect(ratio) },
                        testTag = "studio_ar_${ratio.label}"
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ImageResolution.entries) { res ->
                    ChoicePill(
                        label = "${res.label} (${res.description.substringBefore(" ")})",
                        selected = state.selectedResolution == res,
                        onClick = { onResolutionSelect(res) },
                        testTag = "studio_res_${res.label}"
                    )
                }
            }
        }

        // Primary Generate Button
        item {
            val isLoading = state.status is ImageStudioStatus.Loading
            Button(
                onClick = onGenerateClick,
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NuviaViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("studio_generate_image_btn")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isLoading) "Generating..." else "Generate Image (Free)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
            }
        }

        // Status / Progress / Error / Result Card
        item {
            StudioGenerationStatusSection(
                status = state.status,
                onRetry = onRetryClick,
                onDownload = onDownloadClick,
                onShare = onShareClick,
                onEditImage = onOpenInEditClick,
                onAnimateVideo = onAnimateInVideoClick
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun EditImageTab(
    state: ImageStudioUiState,
    activeModel: String,
    onPickSourcePhoto: () -> Unit,
    onOperationSelect: (ImageEditOperation) -> Unit,
    onInstructionChange: (String) -> Unit,
    onReplacementBgChange: (String) -> Unit,
    onAspectRatioSelect: (ImageAspectRatio) -> Unit,
    onResolutionSelect: (ImageResolution) -> Unit,
    onApplyEditClick: () -> Unit,
    onRetryClick: () -> Unit,
    onDownloadClick: (String, String) -> Unit,
    onShareClick: (String, String) -> Unit
) {
    var showOriginalComparison by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
                border = BorderStroke(1.dp, NuviaCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Source Photo",
                            color = NuviaTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = activeModel,
                            color = NuviaCyan,
                            fontSize = 10.5.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    if (state.editSourceImageUri != null) {
                        AsyncImage(
                            model = state.editSourceImageUri,
                            contentDescription = "Selected photo to edit",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, NuviaCardBorder, RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    OutlinedButton(
                        onClick = onPickSourcePhoto,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NuviaViolet.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("studio_edit_pick_photo_btn")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = NuviaVioletGlow, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.editSourceImageUri == null) "Select Photo from Gallery" else "Change Source Photo",
                            color = NuviaTextPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        item {
            SectionTitle("Editing Operation")
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ImageEditOperation.entries) { op ->
                    ChoicePill(
                        label = op.displayName,
                        selected = state.editOperation == op,
                        onClick = { onOperationSelect(op) },
                        testTag = "studio_edit_op_${op.id}"
                    )
                }
            }
        }

        item {
            when (state.editOperation) {
                ImageEditOperation.REMOVE_BACKGROUND -> {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = NuviaSurface),
                        border = BorderStroke(1.dp, NuviaCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Automatically isolates the main subject and removes clutter into a clean seamless backdrop.",
                            color = NuviaTextSecondary,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                ImageEditOperation.REPLACE_BACKGROUND -> {
                    OutlinedTextField(
                        value = state.replacementBackgroundPrompt,
                        onValueChange = onReplacementBgChange,
                        label = { Text("New Background Description", fontSize = 12.sp) },
                        placeholder = { Text("e.g., Sunset Mount Kilimanjaro savannah or minimalist luxury studio", color = NuviaTextMuted, fontSize = 12.5.sp) },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_edit_bg_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NuviaCyan,
                            unfocusedBorderColor = NuviaCardBorder,
                            focusedTextColor = NuviaTextPrimary,
                            unfocusedTextColor = NuviaTextPrimary
                        )
                    )
                }
                else -> {
                    OutlinedTextField(
                        value = state.editInstruction,
                        onValueChange = onInstructionChange,
                        label = {
                            Text(
                                if (state.editOperation == ImageEditOperation.IMAGE_TO_IMAGE) "Target Style / Transformation"
                                else "Editing Instruction",
                                fontSize = 12.sp
                            )
                        },
                        placeholder = {
                            Text(
                                "e.g., Change jacket to emerald velvet, add golden hour lighting, or convert to cyberpunk art",
                                color = NuviaTextMuted,
                                fontSize = 12.5.sp
                            )
                        },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_edit_instruction_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NuviaVioletGlow,
                            unfocusedBorderColor = NuviaCardBorder,
                            focusedTextColor = NuviaTextPrimary,
                            unfocusedTextColor = NuviaTextPrimary
                        )
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ImageAspectRatio.entries) { ratio ->
                    ChoicePill(
                        label = ratio.label,
                        selected = state.selectedAspectRatio == ratio,
                        onClick = { onAspectRatioSelect(ratio) }
                    )
                }
                items(ImageResolution.entries) { res ->
                    ChoicePill(
                        label = res.label,
                        selected = state.selectedResolution == res,
                        onClick = { onResolutionSelect(res) }
                    )
                }
            }
        }

        item {
            val isLoading = state.status is ImageStudioStatus.Loading
            Button(
                onClick = onApplyEditClick,
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NuviaCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("studio_apply_edit_btn")
            ) {
                Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = Color(0xFF07090E), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isLoading) "Editing Image..." else "Apply ${state.editOperation.displayName} (Free)",
                    color = Color(0xFF07090E),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }

        item {
            if (state.status is ImageStudioStatus.Success && state.status.beforeImageUri != null) {
                Surface(
                    onClick = { showOriginalComparison = !showOriginalComparison },
                    shape = RoundedCornerShape(10.dp),
                    color = NuviaSurface,
                    border = BorderStroke(1.dp, NuviaCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Compare, contentDescription = null, tint = NuviaCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (showOriginalComparison) "Showing: ORIGINAL (Tap for Edited)" else "Showing: EDITED (Tap to Compare Original)",
                            color = NuviaCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            StudioGenerationStatusSection(
                status = state.status,
                forceShowBefore = showOriginalComparison,
                onRetry = onRetryClick,
                onDownload = onDownloadClick,
                onShare = onShareClick
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StudioGenerationStatusSection(
    status: ImageStudioStatus,
    forceShowBefore: Boolean = false,
    onRetry: () -> Unit,
    onDownload: (String, String) -> Unit,
    onShare: (String, String) -> Unit,
    onEditImage: ((com.example.data.local.entity.ImageCreationEntity) -> Unit)? = null,
    onAnimateVideo: ((com.example.data.local.entity.ImageCreationEntity) -> Unit)? = null
) {
    when (status) {
        is ImageStudioStatus.Idle -> Unit

        is ImageStudioStatus.Loading -> {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NuviaSurface),
                border = BorderStroke(1.dp, NuviaViolet.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_loading_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = NuviaCyan, modifier = Modifier.size(34.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = status.stageLabel,
                        color = NuviaTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "AI image rendering typically completes in 10–45 seconds.",
                        color = NuviaTextMuted,
                        fontSize = 11.5.sp
                    )
                }
            }
        }

        is ImageStudioStatus.Error -> {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF231018)),
                border = BorderStroke(1.dp, NuviaError.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_error_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFF87171))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Generation Failed",
                            color = Color(0xFFF87171),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = status.message,
                        color = NuviaTextSecondary,
                        fontSize = 12.5.sp
                    )
                    if (status.canRetry) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onRetry,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("studio_retry_image_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry", color = Color(0xFFF87171), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        is ImageStudioStatus.Success -> {
            val entity = status.resultImage
            val displayUri = if (forceShowBefore && status.beforeImageUri != null) {
                status.beforeImageUri
            } else {
                entity.localImagePath ?: entity.sourceImageUri.orEmpty()
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
                border = BorderStroke(1.dp, NuviaCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_success_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (forceShowBefore) "Original Photo" else "Result • ${entity.resolution} • ${entity.aspectRatio}",
                            color = NuviaCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = entity.modelName,
                            color = NuviaTextMuted,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (displayUri.isNotBlank()) {
                        AsyncImage(
                            model = displayUri,
                            contentDescription = entity.prompt,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onDownload(entity.localImagePath ?: displayUri, entity.prompt) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E382A)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("studio_download_image_btn")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save", color = Color(0xFF34D399), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                        Button(
                            onClick = { onShare(entity.localImagePath ?: displayUri, entity.prompt) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NuviaViolet.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("studio_share_image_btn")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = NuviaVioletGlow, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share", color = NuviaVioletGlow, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }

                    if (onEditImage != null || onAnimateVideo != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onEditImage != null) {
                                OutlinedButton(
                                    onClick = { onEditImage(entity) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, NuviaCardBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Edit Image", color = NuviaTextPrimary, fontSize = 12.sp)
                                }
                            }
                            if (onAnimateVideo != null) {
                                OutlinedButton(
                                    onClick = { onAnimateVideo(entity) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, NuviaCyan.copy(alpha = 0.5f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Animate Video", color = NuviaCyan, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            color = NuviaTextMuted,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            fontSize = 11.sp
        )
    )
}

@Composable
private fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) NuviaCyan.copy(alpha = 0.18f) else NuviaSurface,
        border = BorderStroke(1.dp, if (selected) NuviaCyan else NuviaCardBorder),
        modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = if (selected) NuviaCyan else NuviaTextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.sp
            ),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}
