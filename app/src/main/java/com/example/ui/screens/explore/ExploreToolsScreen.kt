package com.example.ui.screens.explore

import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.getDisplayNameFromUri
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBg
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaPurple
import com.example.ui.theme.NuviaSurface
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import com.example.ui.theme.NuviaViolet
import com.example.ui.theme.NuviaVioletGlow
import com.example.viewmodel.AppNavTab
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.StudioSubTab

data class AiToolItem(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val icon: ImageVector,
    val accentColor: Color,
    val action: (MainViewModel, () -> Unit, () -> Unit) -> Unit
)

@Composable
fun ExploreToolsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.setNavTab(AppNavTab.HOME)
    }

    val context = LocalContext.current
    val searchQuery by viewModel.exploreToolsQuery.collectAsState()

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val name = getDisplayNameFromUri(context, it) ?: "Uploaded_File.pdf"
            viewModel.setAttachment("document", it.toString(), name)
            viewModel.setNavTab(AppNavTab.CHAT)
        }
    }

    val imageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            val name = getDisplayNameFromUri(context, it) ?: "Photo_Input.jpg"
            viewModel.setAttachment("image", it.toString(), name)
            viewModel.setNavTab(AppNavTab.CHAT)
        }
    }

    val allTools = remember {
        listOf(
            // CREATE
            AiToolItem(
                id = "img_gen",
                title = "AI Image Generation",
                description = "Generate photorealistic, anime, 3D & studio images for free",
                category = "CREATE",
                icon = Icons.Default.Image,
                accentColor = NuviaCyan,
                action = { vm, _, _ ->
                    vm.openAiStudio(StudioSubTab.CREATE_IMAGE)
                }
            ),
            AiToolItem(
                id = "video_studio",
                title = "AI Video Studio",
                description = "Text-to-Video & Image-to-Video cinematic generation engine",
                category = "CREATE",
                icon = Icons.Default.MovieCreation,
                accentColor = NuviaPurple,
                action = { vm, _, _ -> vm.setNavTab(AppNavTab.VIDEO_STUDIO) }
            ),
            AiToolItem(
                id = "photo_editor",
                title = "AI Photo Editor",
                description = "Edit images, transform styles, or remove & replace backgrounds",
                category = "CREATE",
                icon = Icons.Default.AutoAwesome,
                accentColor = Color(0xFFEC4899),
                action = { vm, _, _ ->
                    vm.openAiStudio(StudioSubTab.EDIT_IMAGE)
                }
            ),

            // PRODUCTIVITY
            AiToolItem(
                id = "doc_studio",
                title = "AI Document Studio",
                description = "Draft, summarize, and format professional documents and PDFs",
                category = "PRODUCTIVITY",
                icon = Icons.Default.Description,
                accentColor = Color(0xFF38BDF8),
                action = { vm, _, _ ->
                    vm.setNavTab(AppNavTab.CHAT)
                    vm.sendMessage("Niandikie document rasmi ya muundo wa mradi mpya wa biashara")
                }
            ),
            AiToolItem(
                id = "presentation_maker",
                title = "AI Presentation Maker",
                description = "Generate slide deck outlines, executive summaries, and pitch decks",
                category = "PRODUCTIVITY",
                icon = Icons.Default.Slideshow,
                accentColor = Color(0xFFF59E0B),
                action = { vm, _, _ ->
                    vm.setNavTab(AppNavTab.CHAT)
                    vm.sendMessage("Niandikie slide-by-slide presentation outline ya Business Pitch Deck")
                }
            ),
            AiToolItem(
                id = "business_assistant",
                title = "AI Business Assistant",
                description = "Market analysis, financial projections, and business plans",
                category = "PRODUCTIVITY",
                icon = Icons.Default.BusinessCenter,
                accentColor = Color(0xFF10B981),
                action = { vm, _, _ ->
                    vm.setNavTab(AppNavTab.CHAT)
                    vm.sendMessage("Nipe business plan kamili ya kuanzisha duka la kisasa la nguo")
                }
            ),

            // DEVELOPMENT
            AiToolItem(
                id = "app_builder",
                title = "AI App Builder",
                description = "Generate Kotlin, Jetpack Compose, and Android system architecture",
                category = "DEVELOPMENT",
                icon = Icons.Default.Code,
                accentColor = Color(0xFF6366F1),
                action = { vm, _, _ ->
                    vm.setNavTab(AppNavTab.CHAT)
                    vm.sendMessage("Niandikie kodi kamili ya Jetpack Compose Kotlin ya screen ya e-commerce app")
                }
            ),
            AiToolItem(
                id = "website_builder",
                title = "AI Website Builder",
                description = "HTML/CSS, React, and frontend web development code generation",
                category = "DEVELOPMENT",
                icon = Icons.Default.Web,
                accentColor = Color(0xFF8B5CF6),
                action = { vm, _, _ ->
                    vm.setNavTab(AppNavTab.CHAT)
                    vm.sendMessage("Niandikie HTML5 & Tailwind CSS landing page ya kisasa")
                }
            ),

            // LEARNING
            AiToolItem(
                id = "ai_tutor",
                title = "AI Tutor",
                description = "Interactive learning, exam prep, and step-by-step problem solving",
                category = "LEARNING",
                icon = Icons.Default.School,
                accentColor = Color(0xFF06B6D4),
                action = { vm, _, _ ->
                    vm.setNavTab(AppNavTab.CHAT)
                    vm.sendMessage("Mwalimu, nielimishe kuhusu misingi ya Sayansi ya Kompyuta na Algorithm")
                }
            ),
            AiToolItem(
                id = "file_analysis",
                title = "File Analysis",
                description = "Upload PDFs, DOCX, XLSX, and images for instant Q&A and extraction",
                category = "LEARNING",
                icon = Icons.Default.Folder,
                accentColor = Color(0xFF3B82F6),
                action = { _, launchFile, _ -> launchFile() }
            ),

            // COMMUNICATION
            AiToolItem(
                id = "voice_chat",
                title = "Voice Chat",
                description = "Two-way speech conversations with real-time audio animation",
                category = "COMMUNICATION",
                icon = Icons.Default.Mic,
                accentColor = Color(0xFF10B981),
                action = { vm, _, _ -> vm.openLiveVoice() }
            ),
            AiToolItem(
                id = "translation",
                title = "Translation Workspace",
                description = "Flawless natural translation across 70+ global languages",
                category = "COMMUNICATION",
                icon = Icons.Default.Language,
                accentColor = Color(0xFFF43F5E),
                action = { vm, _, _ ->
                    vm.setNavTab(AppNavTab.CHAT)
                    vm.sendMessage("Nitafsirie kifungu hiki kwa lugha zifuatazo: Kiswahili, Kiingereza, na Kifaransa:")
                }
            ),
            AiToolItem(
                id = "web_search",
                title = "Web Search & Research",
                description = "Real-time online information research, facts, and verified synthesis",
                category = "COMMUNICATION",
                icon = Icons.Default.Search,
                accentColor = NuviaCyan,
                action = { vm, _, _ ->
                    vm.setNavTab(AppNavTab.CHAT)
                    vm.sendMessage("Fanya utafiti wa sasa hivi na unipe taarifa za kisasa za kijiografia na kiuchumi")
                }
            ),

            // PERSONALIZATION
            AiToolItem(
                id = "ai_memory",
                title = "AI Memory",
                description = "Review and manage long-term personal AI memory insights",
                category = "PERSONALIZATION",
                icon = Icons.Default.Psychology,
                accentColor = NuviaPurple,
                action = { vm, _, _ -> vm.openMemoryScreen() }
            ),
            AiToolItem(
                id = "custom_instructions",
                title = "Custom Instructions",
                description = "Customize response style, speed mode, language & formatting rules",
                category = "PERSONALIZATION",
                icon = Icons.Default.Tune,
                accentColor = Color(0xFFEAB308),
                action = { vm, _, _ -> vm.openCustomInstructionsDialog() }
            )
        )
    }

    val filteredTools = remember(searchQuery, allTools) {
        if (searchQuery.isBlank()) allTools
        else allTools.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
            it.description.contains(searchQuery, ignoreCase = true) ||
            it.category.contains(searchQuery, ignoreCase = true)
        }
    }

    val categories = remember(filteredTools) {
        filteredTools.map { it.category }.distinct()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NuviaBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.setNavTab(AppNavTab.HOME) },
                    modifier = Modifier.testTag("explore_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = NuviaCyan
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column {
                    Text(
                        text = "Explore AI Tools",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextPrimary
                        )
                    )
                    Text(
                        text = "Discover specialized engines & creative workspaces",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = NuviaTextSecondary,
                            fontSize = 11.5.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setExploreToolsQuery(it) },
                placeholder = {
                    Text(
                        text = "Search AI tools & features...",
                        style = MaterialTheme.typography.bodyMedium.copy(color = NuviaTextMuted, fontSize = 13.5.sp)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = NuviaCyan,
                        modifier = Modifier.size(20.dp)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_search_input"),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NuviaViolet.copy(alpha = 0.65f),
                    unfocusedBorderColor = NuviaCardBorder,
                    focusedContainerColor = NuviaSurface,
                    unfocusedContainerColor = NuviaSurface,
                    focusedTextColor = NuviaTextPrimary,
                    unfocusedTextColor = NuviaTextPrimary
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (filteredTools.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No tools match \"$searchQuery\"",
                        style = MaterialTheme.typography.bodyMedium.copy(color = NuviaTextSecondary)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    categories.forEach { cat ->
                        val toolsInCat = filteredTools.filter { it.category == cat }
                        item(key = "category_$cat") {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = NuviaCyan,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 1.sp
                                ),
                                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                            )
                        }

                        items(toolsInCat, key = { it.id }) { tool ->
                            ExploreToolCard(
                                tool = tool,
                                onClick = {
                                    tool.action(
                                        viewModel,
                                        { fileLauncher.launch("*/*") },
                                        { imageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreToolCard(
    tool: AiToolItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("explore_tool_${tool.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
        border = BorderStroke(1.dp, NuviaCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(tool.accentColor.copy(alpha = 0.15f))
                    .border(1.dp, tool.accentColor.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = tool.title,
                    tint = tool.accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = NuviaTextPrimary,
                        fontSize = 13.5.sp
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tool.description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = NuviaTextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open Tool",
                tint = NuviaVioletGlow.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
