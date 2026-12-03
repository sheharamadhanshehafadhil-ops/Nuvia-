package com.example.ui.screens.video

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import com.example.util.AudioFxItem
import com.example.util.MovieAudioFxManager
import com.example.util.VoiceFilterItem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import com.example.data.repository.AppOwnerSecurity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.entity.VideoCreationEntity
import com.example.data.model.MovieGenreInfo
import com.example.data.model.MovieGenres
import com.example.data.model.MovieScene
import com.example.data.model.MovieStoryScript
import com.example.data.remote.VideoProviderRegistry
import com.example.ui.components.LanguageSelectorDialog
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBg
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaGold
import com.example.ui.theme.NuviaPurple
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import com.example.viewmodel.AppNavTab
import com.example.viewmodel.MainViewModel

@Composable
fun VideoStudioScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.setNavTab(AppNavTab.HOME)
    }

    val user = viewModel.currentUser.collectAsState().value
    val userVideos = viewModel.userVideos.collectAsState().value
    val videoPrompt = viewModel.videoPrompt.collectAsState().value
    val duration = viewModel.videoDuration.collectAsState().value
    val aspectRatio = viewModel.videoAspectRatio.collectAsState().value
    val style = viewModel.videoStyle.collectAsState().value
    val quality = viewModel.videoQuality.collectAsState().value
    val cameraMovement = viewModel.videoCameraMovement.collectAsState().value
    val sourceImage = viewModel.videoSourceImage.collectAsState().value
    val isGenerating = viewModel.isVideoGenerating.collectAsState().value
    val genStatus = viewModel.videoGenStatus.collectAsState().value
    val genProgress = viewModel.videoGenProgress.collectAsState().value
    val selectedVideo = viewModel.selectedVideo.collectAsState().value

    val isOwner = AppOwnerSecurity.isAuthorizedOwner(user?.email) || user?.isAdmin == true
    val isSubscribed = isOwner || viewModel.subscriptionRepo.isSubscriptionActive(user)
    val isExpired = if (isOwner) false else viewModel.subscriptionRepo.isSubscriptionExpired(user)
    val dailyLimit = viewModel.subscriptionRepo.dailyVideoLimit.value
    val todayDate = viewModel.subscriptionRepo.getTodayDateString()
    val usedToday = if (user?.lastVideoDate == todayDate) user.dailyVideosUsedToday else 0
    val remainingToday = if (isOwner) 999 else (dailyLimit - usedToday).coerceAtLeast(0)

    val movieStoryScript = viewModel.movieStoryScript.collectAsState().value
    val isGeneratingMovie = viewModel.isGeneratingMovie.collectAsState().value
    val selectedMovieGenre = viewModel.selectedMovieGenre.collectAsState().value
    val selectedMovieLanguage = viewModel.selectedMovieLanguage.collectAsState().value
    val moviePlotInput = viewModel.moviePlotInput.collectAsState().value
    val movieSceneCount = viewModel.movieSceneCount.collectAsState().value
    val renderingSceneIndex = viewModel.renderingSceneIndex.collectAsState().value

    val currentlyPlayingFxId = viewModel.currentlyPlayingFxId.collectAsState().value
    val isPlayingUserVoice = viewModel.isPlayingUserVoice.collectAsState().value
    val isRecordingMovieVoice = viewModel.isRecordingMovieVoice.collectAsState().value
    val movieVoicePath = viewModel.movieVoicePath.collectAsState().value
    val selectedVoiceFilter = viewModel.selectedVoiceFilter.collectAsState().value
    val selectedGlobalSfxId = viewModel.selectedGlobalSfxId.collectAsState().value
    val isDictatingMovieIdea = viewModel.isDictatingMovieIdea.collectAsState().value

    val characterRoleInput = viewModel.characterRoleInput.collectAsState().value
    val characterDialogueInput = viewModel.characterDialogueInput.collectAsState().value
    val characterActionSelection = viewModel.characterActionSelection.collectAsState().value
    val characterLocationSelection = viewModel.characterLocationSelection.collectAsState().value
    val characterCostumeSelection = viewModel.characterCostumeSelection.collectAsState().value
    val characterEmotionSelection = viewModel.characterEmotionSelection.collectAsState().value
    val movieLeadActorImage = viewModel.movieLeadActorImage.collectAsState().value

    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0: Text to Video, 1: Picha ya Mtu Yeyote, 2: AI Movie Studio, 3: My Creations
    var showLanguageDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { viewModel.setVideoSourceImage(it.toString()) }
    }

    val movieActorPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { viewModel.setMovieLeadActorImage(it.toString()) }
    }

    if (showLanguageDialog) {
        LanguageSelectorDialog(
            currentLanguageCode = selectedMovieLanguage.code,
            onLanguageSelected = { lang ->
                viewModel.setSelectedMovieLanguage(lang)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NuviaBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with credits & daily limit info
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = { viewModel.setNavTab(AppNavTab.SAVED_PROJECTS) },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("video_studio_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = NuviaTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.MovieCreation,
                                    contentDescription = null,
                                    tint = NuviaCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "NUVIA Video Studio",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = NuviaTextPrimary
                                    )
                                )
                            }
                            Text(
                                text = "Next-gen AI video rendering engine",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = NuviaTextSecondary,
                                    fontSize = 11.5.sp
                                )
                            )
                        }
                    }

                    // Daily Videos Indicator Pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    isExpired -> Color(0xFF3B1219)
                                    isSubscribed -> Color(0xFF141A2D)
                                    else -> Color(0xFF2A1520)
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    isExpired -> Color(0xFFF43F5E)
                                    isSubscribed -> NuviaCyan.copy(alpha = 0.5f)
                                    else -> Color(0xFFF43F5E).copy(alpha = 0.5f)
                                },
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { viewModel.openUpgradeScreen() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = when {
                                isOwner -> "👑 Owner Access: Unlimited"
                                isExpired -> "Kifurushi Kimeisha (Expired)"
                                isSubscribed -> "Today: $remainingToday/$dailyLimit left"
                                else -> "Subscription Required"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isOwner) NuviaGold else if (isSubscribed) NuviaCyan else Color(0xFFFB7185),
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            // Modular Video Backend Engine Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1528)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = NuviaCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "MODULAR VIDEO GENERATION ENGINE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = NuviaCyan,
                                        letterSpacing = 0.8.sp
                                    )
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF0D2818),
                                border = androidx.compose.foundation.BorderStroke(0.8.dp, Color(0xFF10B981).copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(Color(0xFF10B981), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Secure API Active",
                                        color = Color(0xFF10B981),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Provider selection chips
                        val activeProvider = VideoProviderRegistry.getActiveProvider()
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(VideoProviderRegistry.getAllProviders()) { provider ->
                                val isSelected = provider.providerId == activeProvider.providerId
                                Surface(
                                    onClick = {
                                        VideoProviderRegistry.setActiveProvider(provider.providerId)
                                        viewModel.setToastMessage("Active Engine: ${provider.providerName}")
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) NuviaCyan.copy(alpha = 0.18f) else Color(0xFF131B30),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (isSelected) NuviaCyan else NuviaCardBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = NuviaCyan,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                        }
                                        Text(
                                            text = provider.providerName,
                                            color = if (isSelected) NuviaCyan else NuviaTextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Subscription Notice Card if expired or unsubscribed
            if (isExpired) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF241017)),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            Color(0xFFF43F5E)
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color(0xFFFB7185),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Kifurushi Kimekwisha Muda Wake (Expired)",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFB7185)
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tarehe ya mwisho ya kulipia imeshafika. Uwezo wa kutengeneza AI Video umefungwa hadi utakapolipia tena kifurushi kipya cha wiki, mwezi au mwaka.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = NuviaTextSecondary,
                                    fontSize = 12.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.openUpgradeScreen() },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF43F5E))
                            ) {
                                Text(
                                    text = "Lipia Tena Kifurushi (Renew Subscription)",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            } else if (!isSubscribed) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF151930)),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(listOf(NuviaCyan, NuviaPurple))
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "AI Video Subscription Required",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextPrimary
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Subscribe to unlock NUVIA Video Studio with up to 6 AI videos generated every single day. Plans start at TSh 10,000/week.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = NuviaTextSecondary,
                                    fontSize = 12.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.openUpgradeScreen() },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NuviaCyan)
                            ) {
                                Text(
                                    text = "View Subscription Plans (from TSh 10,000)",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = Color(0xFF07090E),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            } else if (remainingToday <= 0) {
                // Daily limit reached notice
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF281E12)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaGold.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = NuviaGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Daily Limit Reached (6/6 Videos)",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = NuviaGold
                                    )
                                )
                                Text(
                                    text = "You have generated 6 AI videos today. Your daily allowance will refresh at midnight.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = NuviaTextSecondary,
                                        fontSize = 11.5.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Tabs (Text-to-Video / Image-to-Video / AI Movie Studio / Creations)
            item {
                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = Color(0xFF0F1424),
                    contentColor = NuviaCyan,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                            color = NuviaCyan
                        )
                    },
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = { Text("Text to Video", fontSize = 11.sp, fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Normal) }
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = { Text("👤 Picha ya Mtu Yeyote", fontSize = 11.sp, fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Normal, color = if (selectedTabIndex == 1) NuviaCyan else NuviaTextSecondary) }
                    )
                    Tab(
                        selected = selectedTabIndex == 2,
                        onClick = { selectedTabIndex = 2 },
                        text = { Text("🎬 AI Movie Studio", fontSize = 11.sp, fontWeight = if (selectedTabIndex == 2) FontWeight.Bold else FontWeight.Normal, color = if (selectedTabIndex == 2) NuviaGold else NuviaTextSecondary) }
                    )
                    Tab(
                        selected = selectedTabIndex == 3,
                        onClick = { selectedTabIndex = 3 },
                        text = { Text("My Vault (${userVideos.size})", fontSize = 11.sp, fontWeight = if (selectedTabIndex == 3) FontWeight.Bold else FontWeight.Normal) }
                    )
                }
            }

            // Active Tab Content: Tab 0 (Text to Video)
            if (selectedTabIndex == 0) {
                // Prompt Input
                item {
                    Text(
                        text = "VIDEO GENERATION PROMPT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = videoPrompt,
                        onValueChange = { viewModel.setVideoPrompt(it) },
                        placeholder = {
                            Text(
                                "Describe your scene (e.g. Glowing cybernetic butterfly fluttering through dense foggy neon streets in slow motion...)",
                                style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextMuted)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .testTag("video_prompt_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NuviaCyan,
                            unfocusedBorderColor = NuviaCardBorder,
                            focusedContainerColor = Color(0xFF0F1526),
                            unfocusedContainerColor = Color(0xFF0F1526),
                            focusedTextColor = NuviaTextPrimary,
                            unfocusedTextColor = NuviaTextPrimary
                        )
                    )
                }

                // Aspect Ratio
                item {
                    Text(
                        text = "ASPECT RATIO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("9:16 (Story/Short)", "16:9 (Cinema)", "1:1 (Square)").forEach { opt ->
                            val code = opt.substringBefore(" ")
                            val isSelected = aspectRatio == code
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) NuviaCyan.copy(alpha = 0.15f) else Color(0xFF101628))
                                    .border(
                                        1.dp,
                                        if (isSelected) NuviaCyan else NuviaCardBorder,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { viewModel.setVideoAspectRatio(code) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) NuviaCyan else NuviaTextSecondary
                                    )
                                )
                            }
                        }
                    }
                }

                // Duration & Camera Motion
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DURATION",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextMuted,
                                    letterSpacing = 0.8.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("5s", "10s", "15s").forEach { d ->
                                    val isSelected = duration == d
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) NuviaPurple.copy(alpha = 0.2f) else Color(0xFF101628))
                                            .border(1.dp, if (isSelected) NuviaPurple else NuviaCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { viewModel.setVideoDuration(d) }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = d,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) NuviaPurple else NuviaTextSecondary
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CAMERA MOTION",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextMuted,
                                    letterSpacing = 0.8.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("Pan Right", "Zoom In", "Orbit", "Drone Shot", "Static")) { cm ->
                                    val isSelected = cameraMovement == cm
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) NuviaCyan.copy(alpha = 0.15f) else Color(0xFF101628))
                                            .border(1.dp, if (isSelected) NuviaCyan else NuviaCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { viewModel.setVideoCameraMovement(cm) }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = cm,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) NuviaCyan else NuviaTextSecondary,
                                                fontSize = 10.5.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Style Selector
                item {
                    Text(
                        text = "AESTHETIC STYLE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Cinematic", "Cyberpunk", "Photorealistic", "Anime", "3D Render")) { s ->
                            val isSelected = style == s
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) NuviaCyan.copy(alpha = 0.18f) else Color(0xFF101628))
                                    .border(1.dp, if (isSelected) NuviaCyan else NuviaCardBorder, RoundedCornerShape(10.dp))
                                    .clickable { viewModel.setVideoStyle(s) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = s,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) NuviaCyan else NuviaTextPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                // Pre-Generation Generation Specs Summary Card
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1629)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "GENERATION SPECIFICATIONS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaCyan,
                                    letterSpacing = 0.8.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.MovieCreation,
                                        contentDescription = null,
                                        tint = NuviaCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Selected Duration:",
                                        style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary)
                                    )
                                }
                                Text(
                                    text = if (duration == "15s") "15 Seconds (Full HD)" else "10 Seconds (Full HD)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = NuviaTextPrimary
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (remainingToday > 0) Color(0xFF10B981) else Color(0xFFF43F5E),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Remaining Daily Generations:",
                                        style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary)
                                    )
                                }
                                Text(
                                    text = "$remainingToday / $dailyLimit Videos Left Today",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (remainingToday > 0) Color(0xFF10B981) else Color(0xFFF43F5E)
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = NuviaGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Current Subscription:",
                                        style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary)
                                    )
                                }
                                Text(
                                    text = if (isSubscribed) (user?.planName ?: "Active Plan") else if (isExpired) "Expired" else "Free Explorer",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSubscribed) NuviaGold else Color(0xFFFB7185)
                                    )
                                )
                            }
                        }
                    }
                }

                // Generate Button or Progress
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    if (isGenerating) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF10182C)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCyan.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Rendering: $genStatus",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = NuviaCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Text(
                                        text = "$genProgress%",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = NuviaTextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { genProgress / 100f },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = NuviaCyan,
                                    trackColor = Color(0xFF1E293B)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Synthesizing neural frame sequences & motion interpolation...",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = NuviaTextMuted,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                if (!isSubscribed) {
                                    viewModel.openUpgradeScreen()
                                } else {
                                    viewModel.generateVideo()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("video_generate_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        when {
                                            isExpired -> Brush.horizontalGradient(listOf(Color(0xFFE11D48), Color(0xFF9F1239)))
                                            isSubscribed && remainingToday > 0 -> Brush.horizontalGradient(listOf(NuviaCyan, NuviaPurple))
                                            isSubscribed -> Brush.horizontalGradient(listOf(Color(0xFF475569), Color(0xFF334155)))
                                            else -> Brush.horizontalGradient(listOf(NuviaCyan, NuviaPurple))
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = when {
                                            isExpired -> Icons.Default.Info
                                            !isSubscribed -> Icons.Default.CheckCircle
                                            else -> Icons.Default.AutoAwesome
                                        },
                                        contentDescription = null,
                                        tint = if (isExpired) Color.White else Color(0xFF07090E),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            isOwner -> "Generate AI Video (Owner Unlimited)"
                                            isExpired -> "Kifurushi Kimeisha (Lipia Tena)"
                                            !isSubscribed -> "Unlock Video Studio (Subscribe)"
                                            remainingToday <= 0 -> "Daily Limit Reached (6/6 Used)"
                                            else -> "Generate AI Video ($remainingToday of $dailyLimit Left)"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (isExpired) Color.White else Color(0xFF07090E)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tab 1: 👤 Picha ya Mtu Yeyote & Mhusika wa AI (Any Person Video Studio)
            if (selectedTabIndex == 1) {
                // Header card explaining Any Person Video Studio
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF11172A)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Brush.horizontalGradient(listOf(NuviaCyan, NuviaPurple)))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = NuviaCyan,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "👤 MTU YEYOTE KWENYE VIDEO (ANY PERSON AI)",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = NuviaCyan,
                                        letterSpacing = 0.5.sp
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tumia picha ya mtu yeyote yule (wako mwenyewe, rafiki, ndugu, kiongozi au msanii maarufu), kisha ingiza unachotaka aseme, afanye na mazingira atakayokuwepo kwenye video ya 4K!",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = NuviaTextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                            )
                        }
                    }
                }

                // Person's Photo Selector / Preview Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1528)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "PICHA YA MTU (PERSON'S PHOTO)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = NuviaCyan,
                                        letterSpacing = 0.8.sp
                                    )
                                )
                                if (sourceImage != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF0D2818),
                                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Color(0xFF10B981).copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = "✓ Picha Imeunganishwa",
                                            color = Color(0xFF10B981),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (sourceImage != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                ) {
                                    AsyncImage(
                                        model = sourceImage,
                                        contentDescription = "Selected Person",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)),
                                                    startY = 100f
                                                )
                                            )
                                    )
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                            colors = ButtonDefaults.buttonColors(containerColor = NuviaCyan.copy(alpha = 0.9f)),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Default.Image, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Badilisha Picha", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }

                                        IconButton(
                                            onClick = { viewModel.setVideoSourceImage(null) },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .background(Color.Red.copy(alpha = 0.8f), CircleShape)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            } else {
                                // Upload Trigger Box
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF131A30))
                                        .border(1.dp, NuviaCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                        .clickable { imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                                        .padding(20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Default.Image,
                                            contentDescription = "Upload Photo",
                                            tint = NuviaCyan,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Pakia Picha ya Mtu Yeyote Kutoka Simuni",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                color = NuviaTextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = "Selfie yako, picha ya rafiki, ndugu, au picha yoyote unayotaka aigize",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = NuviaTextSecondary,
                                                fontSize = 11.sp
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = NuviaCyan
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Chagua Picha ya Mtu",
                                                    color = Color.Black,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Quick 1-tap Sample Avatars
                                Text(
                                    text = "✨ AU CHAGUA MHUSIKA WA HARAKA (SAMPLE AVATARS):",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = NuviaGold,
                                        letterSpacing = 0.6.sp,
                                        fontSize = 10.sp
                                    )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(SAMPLE_PERSON_AVATARS) { avatar ->
                                        Card(
                                            modifier = Modifier
                                                .width(115.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    viewModel.setVideoSourceImage(avatar.imageUrl)
                                                    viewModel.setCharacterRoleInput(avatar.role)
                                                },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFF131A30)),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(54.dp)
                                                        .clip(CircleShape)
                                                        .border(1.5.dp, NuviaGold.copy(alpha = 0.7f), CircleShape)
                                                ) {
                                                    AsyncImage(
                                                        model = avatar.imageUrl,
                                                        contentDescription = avatar.name,
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = "${avatar.emoji} ${avatar.name}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = NuviaTextPrimary,
                                                        fontSize = 11.sp
                                                    ),
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = avatar.role,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        color = NuviaTextSecondary,
                                                        fontSize = 9.5.sp
                                                    ),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // "INGIZA UNACHOTAKA MTU HUYU AFANYE / ASEME"
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1528)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = NuviaCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "INGIZA UNACHOTAKA MTU HUYU AFANYE / ASEME",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = NuviaCyan,
                                        letterSpacing = 0.8.sp
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // 1. Dialogue / Speech
                            Text(
                                text = "💬 1. ANACHOTAKIWA KUSEMA (SPEECH / DIALOGUE)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextMuted,
                                    letterSpacing = 0.6.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = characterDialogueInput,
                                onValueChange = { viewModel.setCharacterDialogueInput(it) },
                                placeholder = {
                                    Text(
                                        "Mfano: Habari ndugu zangu! Mimi ni msimamizi wenu mpya, leo nawaletea habari nzuri sana...",
                                        style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextMuted)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(95.dp)
                                    .testTag("character_dialogue_input"),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NuviaCyan,
                                    unfocusedBorderColor = NuviaCardBorder,
                                    focusedContainerColor = Color(0xFF131A30),
                                    unfocusedContainerColor = Color(0xFF131A30),
                                    focusedTextColor = NuviaTextPrimary,
                                    unfocusedTextColor = NuviaTextPrimary
                                )
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // 2. Character Name / Role
                            Text(
                                text = "👤 2. JINA AU CHEO CHA MHUSIKA (CHARACTER ROLE)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextMuted,
                                    letterSpacing = 0.6.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = characterRoleInput,
                                onValueChange = { viewModel.setCharacterRoleInput(it) },
                                placeholder = {
                                    Text(
                                        "Mfano: Rais wa Baadaye, Shujaa wa Mtaa, Bosi Kijana, Daktari Bingwa...",
                                        style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextMuted)
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("character_role_input"),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NuviaCyan,
                                    unfocusedBorderColor = NuviaCardBorder,
                                    focusedContainerColor = Color(0xFF131A30),
                                    unfocusedContainerColor = Color(0xFF131A30),
                                    focusedTextColor = NuviaTextPrimary,
                                    unfocusedTextColor = NuviaTextPrimary
                                )
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // 3. Action & Motion
                            Text(
                                text = "🎬 3. MATENDO NA HARAKATI (ACTION & MOTION)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextMuted,
                                    letterSpacing = 0.6.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val actionOptions = listOf(
                                "Kuongea & Kutabasamu",
                                "Kung Fu / Karate Action",
                                "Kucheka kwa Furaha",
                                "Kuimba kwa Hisia",
                                "Kutembea Kama Bosi",
                                "Kulala Chini & Kulia",
                                "Mtangazaji wa Habari TV",
                                "Kucheza Muziki (Dancing)",
                                "Kukimbia Kwenye Mvua",
                                "Kunywa Kahawa Kistaarabu"
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(actionOptions) { act ->
                                    val isSelected = characterActionSelection == act
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) NuviaCyan.copy(alpha = 0.2f) else Color(0xFF131A30))
                                            .border(1.dp, if (isSelected) NuviaCyan else NuviaCardBorder, RoundedCornerShape(10.dp))
                                            .clickable { viewModel.setCharacterActionSelection(act) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = act,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) NuviaCyan else NuviaTextSecondary,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 4. Location & Environment
                            Text(
                                text = "📍 4. MAZINGIRA NA MAHALI (LOCATION)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextMuted,
                                    letterSpacing = 0.6.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val locationOptions = listOf(
                                "Kariakoo & Mitaa ya Dar",
                                "Pwani ya Zanzibar & Machweo",
                                "Ikulu ya Kifahari ya Dhahabu",
                                "Mji wa Baadaye (Cyberpunk 2099)",
                                "Chombo cha Anga za Mbali (Spaceship)",
                                "Mbuga ya Serengeti & Wanyama",
                                "Jukwaa Kuu la Tamasha la Muziki",
                                "Ukumbi Mkuu wa Mikutano"
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(locationOptions) { loc ->
                                    val isSelected = characterLocationSelection == loc
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) NuviaPurple.copy(alpha = 0.2f) else Color(0xFF131A30))
                                            .border(1.dp, if (isSelected) NuviaPurple else NuviaCardBorder, RoundedCornerShape(10.dp))
                                            .clickable { viewModel.setCharacterLocationSelection(loc) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = loc,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) NuviaPurple else NuviaTextSecondary,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 5. Costume & Attire
                            Text(
                                text = "👔 5. MAVAZI NA MUONEKANO (COSTUME / ATTIRE)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextMuted,
                                    letterSpacing = 0.6.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val costumeOptions = listOf(
                                "Suti Rasmi ya Kifahari",
                                "Mavazi ya Kifalme ya Kente",
                                "Suti ya Karate / Ninja Gi",
                                "Suti ya Wanaanga (Astronaut)",
                                "Koti Refu la Upelelezi",
                                "Mavazi ya Kawaida ya Mtaani"
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(costumeOptions) { cos ->
                                    val isSelected = characterCostumeSelection == cos
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) NuviaGold.copy(alpha = 0.2f) else Color(0xFF131A30))
                                            .border(1.dp, if (isSelected) NuviaGold else NuviaCardBorder, RoundedCornerShape(10.dp))
                                            .clickable { viewModel.setCharacterCostumeSelection(cos) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = cos,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) NuviaGold else NuviaTextSecondary,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 6. Facial Emotion
                            Text(
                                text = "😊 6. HISIA ZA USO (FACIAL EMOTION)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextMuted,
                                    letterSpacing = 0.6.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val emotionOptions = listOf(
                                "Tabasamu la Furaha",
                                "Uso Makini wa Kishujaa",
                                "Mshtuko & Mshangao",
                                "Machozi ya Hisia",
                                "Kujiamini & Ujanja"
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(emotionOptions) { emo ->
                                    val isSelected = characterEmotionSelection == emo
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFF131A30))
                                            .border(1.dp, if (isSelected) Color(0xFF10B981) else NuviaCardBorder, RoundedCornerShape(10.dp))
                                            .clickable { viewModel.setCharacterEmotionSelection(emo) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = emo,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) Color(0xFF10B981) else NuviaTextSecondary,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 7. Custom directions
                            Text(
                                text = "📝 7. MAELEKEZO MAALUM YA ZIADA (CUSTOM DIRECTIONS)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextMuted,
                                    letterSpacing = 0.6.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = videoPrompt,
                                onValueChange = { viewModel.setVideoPrompt(it) },
                                placeholder = {
                                    Text(
                                        "Maelekezo ya hiari (mfano: taa za studio, mwanga mkali, kamera ikimsogelea taratibu usoni...)",
                                        style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextMuted)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(80.dp)
                                    .testTag("character_custom_prompt_input"),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NuviaCyan,
                                    unfocusedBorderColor = NuviaCardBorder,
                                    focusedContainerColor = Color(0xFF131A30),
                                    unfocusedContainerColor = Color(0xFF131A30),
                                    focusedTextColor = NuviaTextPrimary,
                                    unfocusedTextColor = NuviaTextPrimary
                                )
                            )
                        }
                    }
                }

                // Controls: Aspect Ratio & Duration
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ASPECT RATIO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextMuted,
                                    letterSpacing = 0.8.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("9:16", "16:9", "1:1").forEach { code ->
                                    val isSelected = aspectRatio == code
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) NuviaCyan.copy(alpha = 0.15f) else Color(0xFF101628))
                                            .border(1.dp, if (isSelected) NuviaCyan else NuviaCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { viewModel.setVideoAspectRatio(code) }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = code,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) NuviaCyan else NuviaTextSecondary,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DURATION",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextMuted,
                                    letterSpacing = 0.8.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("5s", "10s", "15s").forEach { d ->
                                    val isSelected = duration == d
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) NuviaPurple.copy(alpha = 0.2f) else Color(0xFF101628))
                                            .border(1.dp, if (isSelected) NuviaPurple else NuviaCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { viewModel.setVideoDuration(d) }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = d,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) NuviaPurple else NuviaTextSecondary,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Specs Summary Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1629)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = if (remainingToday > 0) Color(0xFF10B981) else Color(0xFFF43F5E), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Video za Leo Zilizobaki:", style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary))
                                }
                                Text("$remainingToday / $dailyLimit Zimebaki Leo", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = if (remainingToday > 0) Color(0xFF10B981) else Color(0xFFF43F5E)))
                            }
                        }
                    }
                }

                // Primary Generate Character Video Button
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    if (isGenerating) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF10182C)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCyan.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Rendering Character: $genStatus",
                                        style = MaterialTheme.typography.titleSmall.copy(color = NuviaCyan, fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "$genProgress%",
                                        style = MaterialTheme.typography.labelMedium.copy(color = NuviaTextPrimary, fontWeight = FontWeight.Bold)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { genProgress / 100f },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = NuviaCyan,
                                    trackColor = Color(0xFF1E293B)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Inatengeneza muonekano wa mtu, sura, maneno, na mwendo wa 4K...",
                                    style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextMuted, fontSize = 11.sp)
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                if (!isSubscribed) {
                                    viewModel.openUpgradeScreen()
                                } else {
                                    viewModel.compileAndGenerateCharacterVideo()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("generate_character_video_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        when {
                                            isExpired -> Brush.horizontalGradient(listOf(Color(0xFFE11D48), Color(0xFF9F1239)))
                                            isSubscribed && remainingToday > 0 -> Brush.horizontalGradient(listOf(NuviaCyan, NuviaPurple))
                                            isSubscribed -> Brush.horizontalGradient(listOf(Color(0xFF475569), Color(0xFF334155)))
                                            else -> Brush.horizontalGradient(listOf(NuviaCyan, NuviaPurple))
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (isExpired) Color.White else Color(0xFF07090E),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            isOwner -> "🎬 Tengeneza Video ya Mtu Huyu (Owner Unlimited)"
                                            isExpired -> "Kifurushi Kimeisha (Lipia Tena)"
                                            !isSubscribed -> "Unlock Video Studio (Subscribe)"
                                            remainingToday <= 0 -> "Daily Limit Reached (6/6 Used)"
                                            else -> "🎬 Tengeneza Video ya Mtu Huyu ($remainingToday Left)"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (isExpired) Color.White else Color(0xFF07090E)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tab 2: 🎬 AI Movie Studio (Story & Multi-Scene Director)
            if (selectedTabIndex == 2) {
                // Movie Director Header Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF13172E)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Brush.horizontalGradient(listOf(NuviaGold, NuviaCyan)))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Theaters,
                                        contentDescription = null,
                                        tint = NuviaGold,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "AI MOVIE & STORY STUDIO",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = NuviaGold,
                                            letterSpacing = 0.5.sp
                                        )
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF231A0E))
                                        .border(1.dp, NuviaGold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "DIRECTOR 4K",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = NuviaGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tengeneza movie kamili yenye scene nyingi, script ya hadithi, dialogue, na video za 4K kwa lugha zote duniani.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = NuviaTextSecondary,
                                    fontSize = 11.5.sp
                                )
                            )
                        }
                    }
                }

                // Lead Actor Photo Selector Card (Picha ya Muigizaji Mkuu wa Movie)
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { movieActorPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF13182B)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (movieLeadActorImage != null) NuviaGold else NuviaCardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                if (movieLeadActorImage != null) {
                                    AsyncImage(
                                        model = movieLeadActorImage,
                                        contentDescription = "Muigizaji Mkuu",
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF1E243A)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null, tint = NuviaGold, modifier = Modifier.size(24.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (movieLeadActorImage != null) "✓ Picha ya Muigizaji Mkuu Imeunganishwa" else "👤 Picha ya Muigizaji Mkuu wa Movie (Lead Actor)",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (movieLeadActorImage != null) NuviaGold else NuviaTextPrimary
                                        )
                                    )
                                    Text(
                                        text = if (movieLeadActorImage != null) "Mtu huyu atakuwa mhusika mkuu wa scene zote za movie" else "Pakia picha ya mtu yeyote awe shujaa na muigizaji wa movie nzima",
                                        style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary, fontSize = 11.sp)
                                    )
                                }
                            }
                            if (movieLeadActorImage != null) {
                                IconButton(onClick = { viewModel.setMovieLeadActorImage(null) }) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = "Ondoa", tint = Color.White)
                                }
                            }
                        }
                    }
                }

                // Global Language Selector Bar (Lugha Zote Duniani)
                item {
                    Text(
                        text = "LUGHA YA HADITHI & DIALOGUE (ALL WORLD LANGUAGES)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showLanguageDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1527)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCyan.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = selectedMovieLanguage.flagEmoji,
                                    fontSize = 22.sp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${selectedMovieLanguage.name} (${selectedMovieLanguage.nativeName})",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = NuviaTextPrimary
                                        )
                                    )
                                    Text(
                                        text = "Lugha iliyochaguliwa kwa script, hadithi na sauti",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = NuviaTextMuted,
                                            fontSize = 10.5.sp
                                        )
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NuviaCyan.copy(alpha = 0.15f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Translate,
                                        contentDescription = "Change Language",
                                        tint = NuviaCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Badili Lugha",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = NuviaCyan,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Movie Genre Selector
                item {
                    Text(
                        text = "AINA YA MOVIE & GENRE (VISUAL STYLE)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MovieGenres.ALL) { genre ->
                            val isSelected = selectedMovieGenre.id == genre.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) Brush.horizontalGradient(listOf(Color(0xFF2A1C3D), Color(0xFF132B3A)))
                                        else Brush.linearGradient(listOf(Color(0xFF101628), Color(0xFF101628)))
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) NuviaCyan else NuviaCardBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.setSelectedMovieGenre(genre) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = genre.iconEmoji, fontSize = 16.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = genre.name,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) NuviaCyan else NuviaTextPrimary,
                                                fontSize = 11.sp
                                            )
                                        )
                                        Text(
                                            text = genre.swahiliName,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = NuviaTextMuted,
                                                fontSize = 9.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Scene Count Selector
                item {
                    Text(
                        text = "IDADI YA SCENE (SCENE LENGTH)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Pair(3, "3 Scenes (Teaser)"),
                            Pair(4, "4 Scenes (Kawaida)"),
                            Pair(5, "5 Scenes (Story Kamili)"),
                            Pair(7, "7 Scenes (Epic Blockbuster)")
                        ).forEach { (count, label) ->
                            val isSelected = movieSceneCount == count
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) NuviaCyan.copy(alpha = 0.18f) else Color(0xFF101628))
                                    .border(
                                        1.dp,
                                        if (isSelected) NuviaCyan else NuviaCardBorder,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { viewModel.setMovieSceneCount(count) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) NuviaCyan else NuviaTextSecondary
                                    )
                                )
                            }
                        }
                    }
                }

                // Movie Plot Input & Voice Dictate & Inspire Button
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "WAZO AU PLOT YA MOVIE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = NuviaTextMuted,
                                letterSpacing = 0.8.sp
                            )
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Voice Dictation Button (Taja kwa sauti)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isDictatingMovieIdea) Color(0xFF3B1219) else Color(0xFF132B3A))
                                    .border(
                                        1.dp,
                                        if (isDictatingMovieIdea) Color(0xFFF43F5E) else NuviaCyan.copy(alpha = 0.5f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        if (isDictatingMovieIdea) {
                                            viewModel.stopMovieIdeaVoiceInput()
                                        } else {
                                            viewModel.startMovieIdeaVoiceInput(context)
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isDictatingMovieIdea) Icons.Default.Stop else Icons.Default.Mic,
                                        contentDescription = "Voice Dictate",
                                        tint = if (isDictatingMovieIdea) Color(0xFFF43F5E) else NuviaCyan,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isDictatingMovieIdea) "🔴 Sikiliza..." else "🎙️ Taja kwa Sauti",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (isDictatingMovieIdea) Color(0xFFF43F5E) else NuviaCyan,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }

                            // Inspire Button
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF261D10))
                                    .border(1.dp, NuviaGold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .clickable { viewModel.generateRandomMoviePlot() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Lightbulb,
                                        contentDescription = "Inspire",
                                        tint = NuviaGold,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "💡 Wazo la Story",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = NuviaGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = moviePlotInput,
                        onValueChange = { viewModel.setMoviePlotInput(it) },
                        placeholder = {
                            Text(
                                "Andika wazo au maelezo ya movie unayotaka (mfano: Hadithi ya shujaa wa Kilwa anayesafiri baharini kuokoa hekalu la kale la dhahabu dhidi ya maadui...)",
                                style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextMuted)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(115.dp)
                            .testTag("movie_plot_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NuviaGold,
                            unfocusedBorderColor = NuviaCardBorder,
                            focusedContainerColor = Color(0xFF0F1526),
                            unfocusedContainerColor = Color(0xFF0F1526),
                            focusedTextColor = NuviaTextPrimary,
                            unfocusedTextColor = NuviaTextPrimary
                        )
                    )
                }

                // User Custom Voiceover & Voice FX Filters Section
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1528)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Brush.horizontalGradient(listOf(NuviaPurple, NuviaCyan)))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = null,
                                        tint = NuviaCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "SAUTI YAKO (USER VOICEOVER)",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = NuviaCyan,
                                            letterSpacing = 0.5.sp
                                        )
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF221535))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "7 VOICE FX FILTERS",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = NuviaPurple,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Weka sauti yako ya simulizi au maongezi ya movie na uibadilishe kuwa sauti nzito ya movie trailer, roboti, upepo wa radio, n.k.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = NuviaTextSecondary,
                                    fontSize = 11.sp
                                )
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Voice Recording Controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        if (isRecordingMovieVoice) {
                                            viewModel.stopMovieVoiceRecording()
                                        } else {
                                            viewModel.startMovieVoiceRecording()
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isRecordingMovieVoice) Color(0xFFE11D48) else Color(0xFF2A1B40)
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (isRecordingMovieVoice) Color(0xFFFDA4AF) else NuviaPurple
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (isRecordingMovieVoice) Icons.Default.Stop else Icons.Default.Mic,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isRecordingMovieVoice) "Simamisha Kurekodi" else if (movieVoicePath != null) "Rekodi Tena Sauti" else "Rekodi Sauti Yako",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            fontSize = 11.sp
                                        )
                                    )
                                }

                                if (movieVoicePath != null) {
                                    // Play User Voice
                                    Button(
                                        onClick = {
                                            if (isPlayingUserVoice) {
                                                viewModel.stopAllMovieAudio()
                                            } else {
                                                viewModel.playRecordedMovieVoice()
                                            }
                                        },
                                        modifier = Modifier.height(42.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isPlayingUserVoice) NuviaGold else Color(0xFF102820)
                                        ),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF10B981))
                                    ) {
                                        Icon(
                                            imageVector = if (isPlayingUserVoice) Icons.Default.Stop else Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = if (isPlayingUserVoice) Color.Black else Color(0xFF10B981),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isPlayingUserVoice) "Inacheza..." else "Play Sauti",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (isPlayingUserVoice) Color.Black else Color(0xFF10B981),
                                                fontSize = 11.sp
                                            )
                                        )
                                    }

                                    // Clear Voice
                                    IconButton(
                                        onClick = { viewModel.clearMovieVoice() },
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF261219))
                                            .border(1.dp, Color(0xFFF43F5E).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Futa Sauti",
                                            tint = Color(0xFFFB7185),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            if (movieVoicePath != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0C241B))
                                        .border(1.dp, Color(0xFF10B981).copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Sauti yako imerekodiwa na imeunganishwa na Movie! Effect: ${selectedVoiceFilter.name}",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = Color(0xFF6EE7B7),
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "CHAGUA EFFECT YA SAUTI (VOICE MODULATION):",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextMuted,
                                    letterSpacing = 0.5.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(MovieAudioFxManager.ALL_VOICE_FILTERS) { filter ->
                                    val isSelected = selectedVoiceFilter.id == filter.id
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) Brush.horizontalGradient(listOf(Color(0xFF2E1749), Color(0xFF1A2644)))
                                                else Brush.linearGradient(listOf(Color(0xFF131A2D), Color(0xFF131A2D)))
                                            )
                                            .border(
                                                1.dp,
                                                if (isSelected) NuviaCyan else NuviaCardBorder,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                viewModel.setSelectedVoiceFilter(filter)
                                                if (movieVoicePath != null) {
                                                    viewModel.playRecordedMovieVoice()
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(text = filter.iconEmoji, fontSize = 16.sp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column {
                                                Text(
                                                    text = filter.name,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isSelected) NuviaCyan else NuviaTextPrimary,
                                                        fontSize = 10.5.sp
                                                    )
                                                )
                                                Text(
                                                    text = filter.swahiliName,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        color = NuviaTextMuted,
                                                        fontSize = 9.sp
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

                // Sound Effects & Audio FX Library (Milio na Effects za Sinema za Kila Aina)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1528)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Brush.horizontalGradient(listOf(NuviaGold, Color(0xFFEC4899))))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.VolumeUp,
                                        contentDescription = null,
                                        tint = NuviaGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "SOUND EFFECTS (SFX) ZA KILA AINA",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = NuviaGold,
                                            letterSpacing = 0.5.sp
                                        )
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF281E10))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "19 CINEMA SFX",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = NuviaGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Milio ya milipuko, mapigo ya karate, risasi, radi, kelele za kutisha, piano ya huzuni, vichekesho na milio ya kisayansi. Bonyeza ili kusikiliza preview mara moja!",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = NuviaTextSecondary,
                                    fontSize = 11.sp
                                )
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Horizontal scroll of all sound effects with instant live preview
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(MovieAudioFxManager.ALL_SOUND_EFFECTS) { fx ->
                                    val isPlayingThis = currentlyPlayingFxId == fx.id
                                    val isSelectedGlobal = selectedGlobalSfxId == fx.id
                                    Box(
                                        modifier = Modifier
                                            .width(160.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isPlayingThis) Color(0xFF261D10)
                                                else if (isSelectedGlobal) Color(0xFF132B3A)
                                                else Color(0xFF131A2C)
                                            )
                                            .border(
                                                1.dp,
                                                if (isPlayingThis) NuviaGold
                                                else if (isSelectedGlobal) NuviaCyan
                                                else NuviaCardBorder,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .padding(10.dp)
                                    ) {
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(text = fx.iconEmoji, fontSize = 20.sp)
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(if (isPlayingThis) NuviaGold else NuviaCyan.copy(alpha = 0.2f))
                                                        .clickable {
                                                            if (isPlayingThis) {
                                                                viewModel.stopAllMovieAudio()
                                                            } else {
                                                                viewModel.playSoundEffect(fx.id)
                                                            }
                                                        }
                                                        .padding(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isPlayingThis) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                        contentDescription = "Play SFX",
                                                        tint = if (isPlayingThis) Color.Black else NuviaCyan,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = fx.name,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isPlayingThis) NuviaGold else NuviaTextPrimary,
                                                    fontSize = 11.sp
                                                ),
                                                maxLines = 1
                                            )
                                            Text(
                                                text = fx.swahiliName,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    color = NuviaTextMuted,
                                                    fontSize = 9.sp
                                                ),
                                                maxLines = 1
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (isSelectedGlobal) NuviaCyan.copy(alpha = 0.25f) else Color(0xFF1A2238))
                                                    .clickable { viewModel.setSelectedGlobalSfx(fx.id) }
                                                    .padding(vertical = 3.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (isSelectedGlobal) "✓ Mlio Mkuu" else "Tumia Kwenye Movie",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelectedGlobal) NuviaCyan else NuviaTextSecondary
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

                // Generate Movie Script Button / Progress
                item {
                    if (isGeneratingMovie) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1832)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NuviaPurple)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "🎬 AI Movie Director anatengeneza Script & Scenes kwa ${selectedMovieLanguage.name}...",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = NuviaTextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = NuviaGold,
                                    trackColor = Color(0xFF261D10)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Kuandika logline, wahusika, dialogues, na maelekezo ya 4K camera angles...",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = NuviaTextMuted,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = { viewModel.generateMovieStory() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("generate_movie_script_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.horizontalGradient(listOf(Color(0xFFD97706), Color(0xFF9333EA)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Theaters,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "🎬 Tengeneza Movie & Story ya AI (${selectedMovieLanguage.name})",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Render Generated Movie Screenplay Storyboard
                if (movieStoryScript != null) {
                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        // Movie Poster Card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF13182B)),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(NuviaGold, NuviaCyan)))
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFF261D10))
                                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = movieStoryScript.genre,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = NuviaGold,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFF132B3A))
                                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = "🌐 ${movieStoryScript.language}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = NuviaCyan,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFF221530))
                                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = "🎞️ ${movieStoryScript.scenes.size} Scenes",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = NuviaPurple,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = movieStoryScript.title,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "\"${movieStoryScript.logline}\"",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = NuviaGold,
                                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "SYNOPSIS YA HADITHI:",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = NuviaTextMuted,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = movieStoryScript.synopsis,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = NuviaTextSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp
                                    )
                                )

                                if (movieStoryScript.characters.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "WAHUSIKA WAKUU:",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = NuviaTextMuted,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(movieStoryScript.characters) { char ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFF1E243A))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "👤 $char",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = NuviaTextPrimary,
                                                        fontSize = 11.sp
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Scenes Storyboard Header
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STORYBOARD & SCENE RENDERER (${movieStoryScript.scenes.size} SCENES)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaCyan,
                                    letterSpacing = 0.8.sp
                                )
                            )
                            Button(
                                onClick = { viewModel.renderAllMovieScenes() },
                                colors = ButtonDefaults.buttonColors(containerColor = NuviaCyan.copy(alpha = 0.2f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = NuviaCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Render Scene Zote", color = NuviaCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Scene-by-Scene Cards
                    movieStoryScript.scenes.forEachIndexed { index, scene ->
                        item(key = "scene_${scene.sceneNumber}") {
                            val isThisRendering = renderingSceneIndex == index
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF101526)),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (scene.renderedVideoUrl != null) Color(0xFF10B981)
                                    else if (isThisRendering) NuviaCyan
                                    else NuviaCardBorder
                                )
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    // Scene Heading & Status
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = scene.heading,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = NuviaGold
                                            )
                                        )
                                        if (scene.renderedVideoUrl != null) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFF0C2B1E))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = "✓ VIDEO TAYARI",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = Color(0xFF10B981),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    // Story Narration
                                    Text(
                                        text = scene.storyNarration,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = NuviaTextPrimary,
                                            fontSize = 12.5.sp,
                                            lineHeight = 18.sp
                                        )
                                    )

                                    if (scene.dialogue.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        // Dialogue quote box
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF181F38))
                                                .border(1.dp, NuviaPurple.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = "💬 DIALOGUE: ${scene.dialogue}",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    color = Color(0xFFE2E8F0),
                                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                                    fontSize = 11.5.sp
                                                )
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    // Badges for Camera and Lighting
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFF161E33))
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "🎥 ${scene.cameraAngle}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = NuviaCyan,
                                                    fontSize = 9.5.sp
                                                )
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFF161E33))
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "✨ ${scene.lightingAndAtmosphere}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = NuviaGold,
                                                    fontSize = 9.5.sp
                                                )
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    // Scene Audio FX & User Voiceover Badges
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val sfxId = scene.selectedSoundEffectId ?: selectedGlobalSfxId ?: "boom_impact"
                                        val isPlayingSfx = currentlyPlayingFxId == sfxId
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isPlayingSfx) Color(0xFF2E2010) else Color(0xFF22172D))
                                                .border(
                                                    1.dp,
                                                    if (isPlayingSfx) NuviaGold else NuviaPurple.copy(alpha = 0.5f),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable {
                                                    if (isPlayingSfx) {
                                                        viewModel.stopAllMovieAudio()
                                                    } else {
                                                        viewModel.playSoundEffect(sfxId)
                                                    }
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isPlayingSfx) Icons.Default.Stop else Icons.Default.VolumeUp,
                                                contentDescription = null,
                                                tint = if (isPlayingSfx) NuviaGold else NuviaPurple,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "🔊 SFX: ${scene.selectedSoundEffectName ?: sfxId.replace("_", " ").uppercase()}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = if (isPlayingSfx) NuviaGold else Color(0xFFE2E8F0),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                )
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isPlayingSfx) "⏹️" else "▶",
                                                fontSize = 10.sp,
                                                color = NuviaCyan
                                            )
                                        }

                                        if (movieVoicePath != null) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFF0C241B))
                                                    .border(1.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        if (isPlayingUserVoice) {
                                                            viewModel.stopAllMovieAudio()
                                                        } else {
                                                            viewModel.playRecordedMovieVoice()
                                                        }
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.Mic,
                                                        contentDescription = null,
                                                        tint = Color(0xFF10B981),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "🎙️ Sauti Yako (${if (isPlayingUserVoice) "Inacheza..." else selectedVoiceFilter.name.take(10)})",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = Color(0xFF6EE7B7),
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 9.5.sp
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    // Scene Render Action Buttons
                                    if (isThisRendering) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "🎬 Inatengeneza Video ya Scene ${scene.sceneNumber} (${genStatus})...",
                                                style = MaterialTheme.typography.labelSmall.copy(color = NuviaCyan)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            LinearProgressIndicator(
                                                progress = { genProgress / 100f },
                                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                                color = NuviaCyan
                                            )
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { viewModel.renderMovieScene(index) },
                                                modifier = Modifier.weight(1f).height(38.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (scene.renderedVideoUrl != null) Color(0xFF0F3A29) else NuviaCyan
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = if (scene.renderedVideoUrl != null) Icons.Default.CheckCircle else Icons.Default.Videocam,
                                                    contentDescription = null,
                                                    tint = if (scene.renderedVideoUrl != null) Color(0xFF10B981) else Color(0xFF07090E),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (scene.renderedVideoUrl != null) "Tengeneza Tena Video" else "Tengeneza Video ya Scene Hii",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = if (scene.renderedVideoUrl != null) Color(0xFF10B981) else Color(0xFF07090E),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Screenplay Action Toolbar
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { viewModel.copyMovieScript(context) },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2642))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    tint = NuviaCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Nakili Script Nzima",
                                    style = MaterialTheme.typography.labelSmall.copy(color = NuviaCyan, fontWeight = FontWeight.Bold)
                                )
                            }

                            Button(
                                onClick = {
                                    viewModel.setMoviePlotInput("")
                                    viewModel.generateMovieStory()
                                },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E1C38))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = NuviaPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Story Mpya",
                                    style = MaterialTheme.typography.labelSmall.copy(color = NuviaPurple, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            // Tab 3: My Creations & Rendered Movies Vault
            if (selectedTabIndex == 3 || (selectedTabIndex != 2 && selectedVideo != null)) {
                if (selectedVideo != null) {
                    item {
                        VideoPlayerPreviewCard(
                            video = selectedVideo,
                            onClose = { viewModel.selectVideo(null) },
                            onDelete = { viewModel.deleteVideo(selectedVideo.id) },
                            onRegenerate = {
                                viewModel.setVideoPrompt(selectedVideo.prompt)
                                viewModel.setVideoAspectRatio(selectedVideo.aspectRatio)
                                viewModel.setVideoDuration(selectedVideo.duration)
                                viewModel.setVideoStyle(selectedVideo.style)
                                viewModel.setVideoCameraMovement(selectedVideo.cameraMovement)
                                if (selectedVideo.sourceImageUri != null) {
                                    viewModel.setVideoSourceImage(selectedVideo.sourceImageUri)
                                    selectedTabIndex = 1
                                } else {
                                    selectedTabIndex = 0
                                }
                                viewModel.generateVideo()
                            },
                            onSave = {
                                viewModel.downloadVideoToGallery(context, selectedVideo)
                            },
                            onRetry = if (selectedVideo.status == "FAILED") {
                                { viewModel.retryVideoJob(selectedVideo.id) }
                            } else null,
                            onShare = {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "🎬 Angalia video hii niliyotengeneza kwa NUVIA AI Video Studio:\n\n\"${selectedVideo.prompt}\"\n\nMtindo: ${selectedVideo.style} • Urefu: ${selectedVideo.duration} • Kamera: ${selectedVideo.cameraMovement}${selectedVideo.videoUrl?.let { "\n\n$it" } ?: ""}"
                                    )
                                    type = "text/plain"
                                }
                                val shareIntent = Intent.createChooser(sendIntent, "Shiriki Video ya AI")
                                context.startActivity(shareIntent)
                            }
                        )
                    }
                }

                item {
                    Text(
                        text = "GENERATED VIDEO & MOVIE VAULT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                }

                if (userVideos.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No video renders yet. Generate your first video or movie above!",
                                style = MaterialTheme.typography.bodyMedium.copy(color = NuviaTextSecondary)
                            )
                        }
                    }
                } else {
                    items(userVideos, key = { it.id }) { video ->
                        VideoCreationListItem(
                            video = video,
                            onClick = { viewModel.selectVideo(video) },
                            onRetry = if (video.status == "FAILED") {
                                { viewModel.retryVideoJob(video.id) }
                            } else null,
                            onDelete = { viewModel.deleteVideo(video.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoPlayerPreviewCard(
    video: VideoCreationEntity,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    onRegenerate: () -> Unit,
    onSave: () -> Unit,
    onRetry: (() -> Unit)? = null,
    onShare: () -> Unit
) {
    val isFailed = video.status == "FAILED"
    var isPlaying by remember { mutableStateOf(video.status == "COMPLETED") }
    var playbackProgress by remember { mutableFloatStateOf(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "video_sim")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_rotation"
    )

    // Simulate animated video playback timeline
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(100)
            playbackProgress = (playbackProgress + 0.02f) % 1.0f
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1424)),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isFailed) Color(0xFFEF4444).copy(alpha = 0.7f) else NuviaCyan.copy(alpha = 0.7f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Player Title & Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.MovieCreation,
                        contentDescription = null,
                        tint = if (isFailed) Color(0xFFEF4444) else NuviaCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFailed) "Job Failed: ${video.style}" else "Results Preview: ${video.style} ${video.quality}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isFailed) Color(0xFFFCA5A5) else NuviaCyan
                        )
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isFailed) Color(0xFF3F1219) else Color(0xFF0D2818)
                    ) {
                        Text(
                            text = "● ${video.status}",
                            color = if (isFailed) Color(0xFFEF4444) else Color(0xFF10B981),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = NuviaTextMuted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Animated Simulated Cinematic Canvas Player
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF05070D))
                    .clickable { isPlaying = !isPlaying },
                contentAlignment = Alignment.Center
            ) {
                if (!video.sourceImageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = video.sourceImageUri,
                        contentDescription = "Character Video Frame",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.35f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.65f)
                                    )
                                )
                            )
                    )
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (isPlaying) {
                        rotate(rotation) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(NuviaCyan.copy(alpha = if (video.sourceImageUri.isNullOrBlank()) 0.45f else 0.20f), Color.Transparent),
                                    center = Offset(size.width * 0.4f, size.height * 0.4f),
                                    radius = size.width * 0.65f
                                )
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(NuviaPurple.copy(alpha = if (video.sourceImageUri.isNullOrBlank()) 0.40f else 0.20f), Color.Transparent),
                                    center = Offset(size.width * 0.7f, size.height * 0.6f),
                                    radius = size.width * 0.55f
                                )
                            )
                        }
                    }
                }

                // Overlay Controls & Badges
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.75f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "${video.duration} • ${video.aspectRatio}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(NuviaCyan.copy(alpha = 0.85f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = video.cameraMovement,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color(0xFF07090E),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }

                    // Play / Pause center indicator
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.5.dp, NuviaCyan.copy(alpha = 0.9f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Toggle playback",
                            tint = NuviaCyan,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Column {
                        // Live Progress Timeline
                        LinearProgressIndicator(
                            progress = { playbackProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(1.5.dp)),
                            color = NuviaCyan,
                            trackColor = Color.White.copy(alpha = 0.2f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = video.prompt,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 11.5.sp
                                ),
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            val totalSec = video.duration.filter { it.isDigit() }.toIntOrNull() ?: 5
                            val curSec = (playbackProgress * totalSec).toInt()
                            Text(
                                text = "0:0$curSec / 0:0$totalSec",
                                color = NuviaCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Buttons: Retry / Regenerate, Save, Share, Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Retry / Regenerate Button
                Button(
                    onClick = onRetry ?: onRegenerate,
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFailed) Color(0xFF3F1219) else Color(0xFF1E2846)
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isFailed) Color(0xFFEF4444).copy(alpha = 0.7f) else NuviaCyan.copy(alpha = 0.5f)
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = if (isFailed) Color(0xFFFCA5A5) else NuviaCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isFailed) "Retry" else "Regenerate",
                        color = if (isFailed) Color(0xFFFCA5A5) else NuviaCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Save / Download Button (only active when completed URL exists)
                Button(
                    onClick = onSave,
                    enabled = !isFailed && !video.videoUrl.isNullOrBlank(),
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF102820)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Save", color = Color(0xFF10B981), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Share Button
                Button(
                    onClick = onShare,
                    enabled = !isFailed && !video.videoUrl.isNullOrBlank(),
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF201636)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NuviaPurple.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = NuviaPurple, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Share", color = NuviaPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Delete Button
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF261214))
                        .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun VideoCreationListItem(
    video: VideoCreationEntity,
    onClick: () -> Unit,
    onRetry: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    val isFailed = video.status == "FAILED"
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1526)),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isFailed) Color(0xFFEF4444).copy(alpha = 0.55f) else NuviaCardBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(listOf(NuviaCyan.copy(alpha = 0.2f), NuviaPurple.copy(alpha = 0.2f)))
                    )
                    .border(
                        1.dp,
                        if (isFailed) Color(0xFFEF4444).copy(alpha = 0.6f) else NuviaCyan.copy(alpha = 0.4f),
                        RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Videocam,
                    contentDescription = null,
                    tint = if (isFailed) Color(0xFFEF4444) else NuviaCyan,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.prompt,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = NuviaTextPrimary
                    ),
                    maxLines = 1
                )
                Text(
                    text = if (isFailed) "FAILED • Tap Retry (no credits charged)" else "${video.style} • ${video.duration} • ${video.quality}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (isFailed) Color(0xFFFCA5A5) else NuviaTextSecondary,
                        fontSize = 11.5.sp
                    )
                )
            }

            if (isFailed && onRetry != null) {
                IconButton(onClick = onRetry, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Retry Video Job",
                        tint = NuviaCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

data class SamplePersonAvatar(
    val name: String,
    val role: String,
    val imageUrl: String,
    val emoji: String
)

val SAMPLE_PERSON_AVATARS = listOf(
    SamplePersonAvatar("Bongo Star", "Muimbaji wa Bongo", "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=500", "🇹🇿"),
    SamplePersonAvatar("Malkia", "Malkia wa Kiafrika", "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=500", "👑"),
    SamplePersonAvatar("Bosi Kijana", "Afisa Mtendaji / CEO", "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=500", "💼"),
    SamplePersonAvatar("Mpiganaji", "Kung Fu Master", "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=500", "🥋"),
    SamplePersonAvatar("Mzee Busara", "Mzee wa Kijiji", "https://images.unsplash.com/photo-1472099645785-5658abf4ff4e?w=500", "🧙‍♂️"),
    SamplePersonAvatar("Mwanamitindo", "Mwanamke wa Pwani", "https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?w=500", "✨")
)
