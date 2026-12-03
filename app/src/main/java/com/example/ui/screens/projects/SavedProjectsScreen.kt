package com.example.ui.screens.projects

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.NuviaTopBar
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBg
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaSurface
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import com.example.ui.theme.NuviaViolet
import com.example.ui.theme.NuviaVioletGlow
import com.example.viewmodel.AppNavTab
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.StudioSubTab

@Composable
fun SavedProjectsScreen(
    viewModel: MainViewModel,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.setNavTab(AppNavTab.HOME)
    }

    val currentUser by viewModel.currentUser.collectAsState()
    val userVideos by viewModel.userVideos.collectAsState()
    val userImages by viewModel.userImages.collectAsState()
    val conversations by viewModel.conversationList.collectAsState()
    val memories by viewModel.memories.collectAsState()

    val pinnedConversations = remember(conversations) {
        conversations.filter { it.isPinned }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NuviaBackground)
            .navigationBarsPadding()
    ) {
        NuviaTopBar(
            user = currentUser,
            onMenuClick = onOpenMenu,
            onProfileClick = { viewModel.setNavTab(AppNavTab.PROFILE) },
            titleOverride = "Saved Projects",
            onLogoClick = { viewModel.setNavTab(AppNavTab.HOME) }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "CREATIVE STUDIOS & WORKSPACES",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = NuviaTextMuted,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                )
            }

            // Image & Edit Studio Launcher (Free Multimodal Creation & Photo Editing)
            item {
                ProjectStudioCard(
                    icon = Icons.Default.AutoAwesome,
                    title = "NUVIA Image & Edit Studio",
                    subtitle = "Free AI image generation, photo editing & background studio (${userImages.size} saved)",
                    accentColor = Color(0xFF38BDF8),
                    onClick = { viewModel.openAiStudio(StudioSubTab.CREATE_IMAGE) },
                    modifier = Modifier.testTag("saved_projects_ai_studio")
                )
            }

            // Video Studio Launcher (Preserves Existing Video Studio + Credit System)
            item {
                ProjectStudioCard(
                    icon = Icons.Default.MovieCreation,
                    title = "NUVIA Video Studio",
                    subtitle = "Create & view AI cinematic videos (${userVideos.size} saved)",
                    accentColor = NuviaVioletGlow,
                    onClick = { viewModel.setNavTab(AppNavTab.VIDEO_STUDIO) },
                    modifier = Modifier.testTag("saved_projects_video_studio")
                )
            }

            // AI Tools Hub Launcher (Preserves Explore Tools)
            item {
                ProjectStudioCard(
                    icon = Icons.Default.Widgets,
                    title = "AI Specialized Tools",
                    subtitle = "Image generation, document writing, translation & coding",
                    accentColor = Color(0xFF38BDF8),
                    onClick = { viewModel.setNavTab(AppNavTab.EXPLORE) },
                    modifier = Modifier.testTag("saved_projects_explore_tools")
                )
            }

            // AI Memory Vault Launcher
            item {
                ProjectStudioCard(
                    icon = Icons.Default.Memory,
                    title = "Saved AI Memories",
                    subtitle = "${memories.size} saved preferences & context notes",
                    accentColor = Color(0xFF10B981),
                    onClick = { viewModel.openMemoryScreen() },
                    modifier = Modifier.testTag("saved_projects_memories")
                )
            }

            // Saved Video Creations Preview
            if (userVideos.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "RECENT VIDEO CREATIONS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = NuviaTextMuted,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                    )
                }

                items(userVideos.take(5), key = { it.id }) { video ->
                    Surface(
                        onClick = {
                            viewModel.selectVideo(video)
                            viewModel.setNavTab(AppNavTab.VIDEO_STUDIO)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = NuviaCardBg,
                        border = BorderStroke(1.dp, NuviaCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NuviaViolet.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = NuviaVioletGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video.prompt.ifBlank { "Video Creation" },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = NuviaTextPrimary,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${video.style} • ${video.duration} • ${video.quality}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = NuviaTextMuted,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open",
                                tint = NuviaTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Pinned Conversations
            if (pinnedConversations.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "PINNED CONVERSATIONS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = NuviaTextMuted,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                    )
                }

                items(pinnedConversations, key = { "pinned_${it.id}" }) { conv ->
                    Surface(
                        onClick = { viewModel.selectConversation(conv.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = NuviaCardBg,
                        border = BorderStroke(1.dp, NuviaCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = null,
                                tint = NuviaVioletGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = conv.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = NuviaTextPrimary,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (conv.preview.isNotBlank()) {
                                    Text(
                                        text = conv.preview,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = NuviaTextSecondary,
                                            fontSize = 12.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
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
private fun ProjectStudioCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = NuviaSurface),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(listOf(NuviaCardBorder, accentColor.copy(alpha = 0.35f)))
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = NuviaTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = NuviaTextSecondary,
                        fontSize = 12.sp
                    )
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open",
                tint = NuviaTextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
