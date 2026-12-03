package com.example.ui.screens.studio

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.entity.ImageCreationEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.VideoCreationEntity
import com.example.data.remote.engine.ImageAspectRatio
import com.example.data.remote.engine.ImageResolution
import com.example.data.remote.engine.RuntimeProviderConfig
import com.example.data.repository.AppOwnerSecurity
import com.example.ui.theme.NuviaCardBg
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaGold
import com.example.ui.theme.NuviaSurface
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import com.example.ui.theme.NuviaViolet
import com.example.ui.theme.NuviaVioletGlow
import com.example.viewmodel.AppNavTab
import com.example.viewmodel.MainViewModel

@Composable
fun StudioCreateVideoTab(viewModel: MainViewModel) {
    val user by viewModel.currentUser.collectAsState()
    val prompt by viewModel.videoPrompt.collectAsState()
    val duration by viewModel.videoDuration.collectAsState()
    val aspectRatio by viewModel.videoAspectRatio.collectAsState()
    val isGenerating by viewModel.isVideoGenerating.collectAsState()
    val genStatus by viewModel.videoGenStatus.collectAsState()
    val genProgress by viewModel.videoGenProgress.collectAsState()
    val runtimeCfg by viewModel.runtimeProviderConfig.collectAsState()

    val isOwner = AppOwnerSecurity.isAuthorizedOwner(user?.email) || user?.isAdmin == true
    val isSubscribed = isOwner || viewModel.subscriptionRepo.isSubscriptionActive(user)
    val dailyLimit = viewModel.subscriptionRepo.dailyVideoLimit.collectAsState().value
    val today = viewModel.subscriptionRepo.getTodayDateString()
    val usedToday = if (user?.lastVideoDate == today) user?.dailyVideosUsedToday ?: 0 else 0
    val remaining = if (isOwner) 999 else (dailyLimit - usedToday).coerceAtLeast(0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
                border = BorderStroke(1.dp, if (isSubscribed) NuviaCyan.copy(alpha = 0.5f) else NuviaGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSubscribed) "Video Credits Active ($remaining remaining today)" else "Paid Feature • Video Credits Required",
                            color = if (isSubscribed) Color(0xFF34D399) else NuviaGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Provider: ${runtimeCfg.videoProviderId} • Model: ${runtimeCfg.videoModelName}",
                            color = NuviaTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    if (!isSubscribed) {
                        Button(
                            onClick = { viewModel.openUpgradeScreen() },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NuviaGold)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Unlock", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = prompt,
                onValueChange = { viewModel.setVideoPrompt(it) },
                label = { Text("Describe your 5s–15s cinematic video", fontSize = 12.sp) },
                placeholder = { Text("e.g., Sweeping drone shot over misty emerald mountains at sunrise", color = NuviaTextMuted, fontSize = 12.5.sp) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NuviaCyan,
                    unfocusedBorderColor = NuviaCardBorder,
                    focusedTextColor = NuviaTextPrimary,
                    unfocusedTextColor = NuviaTextPrimary
                )
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("5s", "10s", "15s").forEach { d ->
                    val selected = duration == d
                    Surface(
                        onClick = { viewModel.setVideoDuration(d) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) NuviaViolet.copy(alpha = 0.25f) else NuviaSurface,
                        border = BorderStroke(1.dp, if (selected) NuviaVioletGlow else NuviaCardBorder)
                    ) {
                        Text(
                            text = d,
                            color = if (selected) Color.White else NuviaTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
                listOf("9:16", "16:9", "1:1").forEach { ar ->
                    val selected = aspectRatio == ar
                    Surface(
                        onClick = { viewModel.setVideoAspectRatio(ar) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) NuviaCyan.copy(alpha = 0.22f) else NuviaSurface,
                        border = BorderStroke(1.dp, if (selected) NuviaCyan else NuviaCardBorder)
                    ) {
                        Text(
                            text = ar,
                            color = if (selected) NuviaCyan else NuviaTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        if (isGenerating) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = NuviaSurface),
                    border = BorderStroke(1.dp, NuviaCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Video Status: $genStatus ($genProgress%)", color = NuviaCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (genProgress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = NuviaCyan,
                            trackColor = NuviaCardBorder
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = { viewModel.generateVideo() },
                enabled = !isGenerating,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NuviaCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Default.MovieCreation, contentDescription = null, tint = Color(0xFF07090E))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate Video", color = Color(0xFF07090E), fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { viewModel.setNavTab(AppNavTab.VIDEO_STUDIO) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, NuviaViolet.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Open Full Movie & Character Video Studio", color = NuviaVioletGlow, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun StudioHistoryTab(
    images: List<ImageCreationEntity>,
    videos: List<VideoCreationEntity>,
    onDownloadImage: (String, String) -> Unit,
    onShareImage: (String, String) -> Unit,
    onEditImage: (ImageCreationEntity) -> Unit,
    onAnimateImage: (ImageCreationEntity) -> Unit,
    onDeleteImage: (String) -> Unit,
    onOpenVideo: (VideoCreationEntity) -> Unit,
    onDownloadVideo: (VideoCreationEntity) -> Unit,
    onRetryVideo: (String) -> Unit,
    onDeleteVideo: (String) -> Unit
) {
    var showImages by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = { showImages = true },
                shape = RoundedCornerShape(12.dp),
                color = if (showImages) NuviaViolet.copy(alpha = 0.25f) else NuviaSurface,
                border = BorderStroke(1.dp, if (showImages) NuviaVioletGlow else NuviaCardBorder),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = if (showImages) NuviaVioletGlow else NuviaTextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Images (${images.size})", color = if (showImages) Color.White else NuviaTextSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Surface(
                onClick = { showImages = false },
                shape = RoundedCornerShape(12.dp),
                color = if (!showImages) NuviaCyan.copy(alpha = 0.22f) else NuviaSurface,
                border = BorderStroke(1.dp, if (!showImages) NuviaCyan else NuviaCardBorder),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = if (!showImages) NuviaCyan else NuviaTextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Videos (${videos.size})", color = if (!showImages) Color.White else NuviaTextSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showImages) {
                if (images.isEmpty()) {
                    item {
                        Text(
                            text = "No generated or edited images yet. Create one in Create Image or Edit Image!",
                            color = NuviaTextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                } else {
                    items(images, key = { it.id }) { img ->
                        val src = img.localImagePath ?: img.sourceImageUri.orEmpty()
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
                            border = BorderStroke(1.dp, NuviaCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = src,
                                    contentDescription = img.prompt,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.Black)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = img.prompt,
                                        color = NuviaTextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${img.style} • ${img.aspectRatio} • ${img.resolution}",
                                        color = NuviaTextMuted,
                                        fontSize = 11.sp
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(onClick = { onDownloadImage(src, img.prompt) }) {
                                            Icon(Icons.Default.Download, contentDescription = "Save image", tint = Color(0xFF34D399), modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onShareImage(src, img.prompt) }) {
                                            Icon(Icons.Default.Share, contentDescription = "Share image", tint = NuviaCyan, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onEditImage(img) }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit image", tint = NuviaVioletGlow, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onAnimateImage(img) }) {
                                            Icon(Icons.Default.MovieCreation, contentDescription = "Animate", tint = NuviaGold, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteImage(img.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFF87171), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (videos.isEmpty()) {
                    item {
                        Text(
                            text = "No videos generated yet.",
                            color = NuviaTextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                } else {
                    items(videos, key = { it.id }) { vid ->
                        val isFailed = vid.status.equals("FAILED", ignoreCase = true)
                        val isCompleted = vid.status.equals("COMPLETED", ignoreCase = true) && !vid.videoUrl.isNullOrBlank()
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
                            border = BorderStroke(1.dp, if (isFailed) Color(0xFFF87171).copy(alpha = 0.5f) else NuviaCardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenVideo(vid) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = vid.status,
                                        color = when {
                                            isFailed -> Color(0xFFF87171)
                                            isCompleted -> Color(0xFF34D399)
                                            else -> NuviaCyan
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = "${vid.duration} • ${vid.aspectRatio} • ${vid.providerId}",
                                        color = NuviaTextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = vid.prompt,
                                    color = NuviaTextPrimary,
                                    fontSize = 13.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!vid.errorMessage.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = vid.errorMessage, color = Color(0xFFF87171), fontSize = 11.sp)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (isCompleted) {
                                        OutlinedButton(onClick = { onDownloadVideo(vid) }) {
                                            Icon(Icons.Default.Download, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Download MP4", color = Color(0xFF34D399), fontSize = 11.5.sp)
                                        }
                                    }
                                    if (isFailed) {
                                        OutlinedButton(onClick = { onRetryVideo(vid.id) }) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, tint = NuviaCyan, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Retry", color = NuviaCyan, fontSize = 11.5.sp)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteVideo(vid.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete video", tint = Color(0xFFF87171), modifier = Modifier.size(18.dp))
                                    }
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
fun StudioSettingsTab(
    config: RuntimeProviderConfig,
    user: UserEntity?,
    selectedAspectRatio: ImageAspectRatio,
    selectedResolution: ImageResolution,
    onDefaultAspectRatioChange: (ImageAspectRatio) -> Unit,
    onDefaultResolutionChange: (ImageResolution) -> Unit,
    onOpenAdminControls: () -> Unit
) {
    val isOwner = AppOwnerSecurity.isAuthorizedOwner(user?.email) || user?.isAdmin == true
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
                border = BorderStroke(1.dp, NuviaCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Active AI Engine Routing", color = NuviaTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    SettingDetailRow("Chat Model (Free)", config.chatModelName)
                    SettingDetailRow("Image Provider (Free)", "${config.imageProviderId} / ${config.imageModelName}")
                    SettingDetailRow("Image Editing (Free)", "${config.imageEditingProviderId} / ${config.imageEditingModelName}")
                    SettingDetailRow("Video Provider (Paid Credits)", "${config.videoProviderId} / ${config.videoModelName}")
                    SettingDetailRow(
                        "Video Gateway",
                        config.videoGatewayBaseUrl.ifBlank { "Configured by Admin" }
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
                border = BorderStroke(1.dp, NuviaCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Default Image Output", color = NuviaTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ImageAspectRatio.entries) { ratio ->
                            val selected = selectedAspectRatio == ratio
                            Surface(
                                onClick = { onDefaultAspectRatioChange(ratio) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) NuviaCyan.copy(alpha = 0.2f) else NuviaSurface,
                                border = BorderStroke(1.dp, if (selected) NuviaCyan else NuviaCardBorder)
                            ) {
                                Text(
                                    text = ratio.label,
                                    color = if (selected) NuviaCyan else NuviaTextSecondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ImageResolution.entries) { res ->
                            val selected = selectedResolution == res
                            Surface(
                                onClick = { onDefaultResolutionChange(res) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) NuviaViolet.copy(alpha = 0.22f) else NuviaSurface,
                                border = BorderStroke(1.dp, if (selected) NuviaVioletGlow else NuviaCardBorder)
                            ) {
                                Text(
                                    text = "${res.label} (${res.description})",
                                    color = if (selected) Color.White else NuviaTextSecondary,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isOwner) {
            item {
                Button(
                    onClick = onOpenAdminControls,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF43F5E)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Configure AI Providers & Gateways (Owner)", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SettingDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = NuviaTextSecondary, fontSize = 12.sp)
        Text(value, color = NuviaCyan, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
