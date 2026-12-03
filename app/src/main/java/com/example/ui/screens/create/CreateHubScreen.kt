package com.example.ui.screens.create

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaPurple
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import com.example.viewmodel.AppNavTab
import com.example.viewmodel.MainViewModel

@Composable
fun CreateHubScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    // Image launcher
    val imageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            viewModel.setAttachment(type = "image", uri = it.toString(), name = "Vision_Input.jpg")
            viewModel.setNavTab(AppNavTab.CHAT)
        }
    }

    // Doc launcher
    val docLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            viewModel.setAttachment(type = "document", uri = it.toString(), name = "Document_Input.pdf")
            viewModel.setNavTab(AppNavTab.CHAT)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(NuviaBackground)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "NUVIA Creation Studio",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = NuviaTextPrimary
                )
            )
            Text(
                text = "Generate cinematic AI videos, multimodal vision analysis & documents",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = NuviaTextSecondary
                ),
                modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
            )
        }

        // Hero AI Video Studio Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { viewModel.setNavTab(AppNavTab.VIDEO_STUDIO) }
                    .testTag("create_hub_video_studio_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF11182B)),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(listOf(NuviaCyan.copy(alpha = 0.8f), NuviaPurple.copy(alpha = 0.8f)))
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(listOf(NuviaCyan, NuviaPurple))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MovieCreation,
                                contentDescription = "Video Studio",
                                tint = Color(0xFF07090E),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = "AI Video Studio",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextPrimary
                                )
                            )
                            Text(
                                text = "Text-to-Video & Image-to-Video Engine",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = NuviaCyan,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Turn text descriptions and static photos into stunning animated cinematic clips with customizable aspect ratio, motion speed, and styles.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = NuviaTextSecondary,
                            lineHeight = 18.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1E283F))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Open",
                            tint = NuviaCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Launch Video Studio →",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = NuviaCyan,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        // Pricing Transparency Info
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF10192A)),
                border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCyan.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(NuviaCyan.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = NuviaCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Maandishi & Picha: Automatic & Bure",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = NuviaCyan,
                                fontSize = 13.sp
                            )
                        )
                        Text(
                            text = "Matangazo ya picha, hadithi na mazungumzo yanaendeshwa ki-automatic na ChatGPT/AI. Utengenezaji wa Video za 4K pekee ndio huduma ya kulipia.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = NuviaTextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        )
                    }
                }
            }
        }

        // Section Title
        item {
            Text(
                text = "MULTIMODAL CREATION ENGINES",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = NuviaTextMuted,
                    letterSpacing = 1.sp
                ),
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        // AI Ad & Commercial Poster Creator
        item {
            CreationEngineCard(
                icon = Icons.Default.Campaign,
                title = "Matangazo ya Picha & Biashara",
                subtitle = "Tengeneza mabango ya biashara, captions za mauzo na matangazo ya bidhaa ki-automatic",
                accentColor = Color(0xFFFF9800),
                badge = "Automatic AI",
                onClick = {
                    viewModel.showQuickTools(com.example.ui.components.QuickToolType.AD_POSTER_CREATOR)
                }
            )
        }

        // AI Movie Studio
        item {
            CreationEngineCard(
                icon = Icons.Default.Theaters,
                title = "🎬 AI Movie Studio",
                subtitle = "Screenplay, wahusika na utunzi wa scene 3-7 kwa lugha 70+ duniani",
                accentColor = Color(0xFFE040FB),
                badge = "Multi-Scene",
                onClick = {
                    viewModel.setNavTab(AppNavTab.VIDEO_STUDIO)
                }
            )
        }

        // Image to Video Option
        item {
            CreationEngineCard(
                icon = Icons.Default.SlowMotionVideo,
                title = "Image to Video (Premium)",
                subtitle = "Animate still pictures with dynamic camera movements & 4K render",
                accentColor = NuviaCyan,
                badge = "Premium Video",
                onClick = {
                    viewModel.setNavTab(AppNavTab.VIDEO_STUDIO)
                }
            )
        }

        // Vision Analysis Option
        item {
            CreationEngineCard(
                icon = Icons.Default.Image,
                title = "Vision Intelligence",
                subtitle = "Deep visual recognition, scene inspection & OCR",
                accentColor = NuviaPurple,
                badge = "Multimodal",
                onClick = { imageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            )
        }

        // Document Extraction Option
        item {
            CreationEngineCard(
                icon = Icons.Default.Description,
                title = "Document Intelligence",
                subtitle = "Summarize PDFs, study guides, technical documentation",
                accentColor = Color(0xFF38BDF8),
                badge = "Fast Q&A",
                onClick = { docLauncher.launch("*/*") }
            )
        }
    }
}

@Composable
private fun CreationEngineCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    badge: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1526)),
        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.15f))
                    .border(1.dp, accentColor.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = NuviaTextPrimary
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accentColor.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = NuviaTextSecondary,
                        fontSize = 11.5.sp
                    ),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}
