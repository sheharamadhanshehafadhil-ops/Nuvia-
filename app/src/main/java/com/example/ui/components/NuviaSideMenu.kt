package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.UserEntity
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaSurface
import com.example.ui.theme.NuviaSurfaceVariant
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import com.example.ui.theme.NuviaViolet
import com.example.ui.theme.NuviaVioletGlow
import com.example.ui.theme.NuviaVioletSoft
import com.example.viewmodel.AppNavTab

private data class DrawerHistoryGroup(
    val label: String,
    val items: List<ConversationEntity>
)

@Composable
fun NuviaSideMenu(
    currentTab: AppNavTab,
    user: UserEntity?,
    conversations: List<ConversationEntity>,
    activeConversationId: String?,
    onNewChatClick: () -> Unit,
    onAiStudioClick: () -> Unit = {},
    onHistoryClick: () -> Unit,
    onSavedProjectsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }

    val filteredConversations = remember(conversations, searchQuery) {
        if (searchQuery.isBlank()) conversations
        else conversations.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.preview.contains(searchQuery, ignoreCase = true)
        }
    }

    val groupedConversations = remember(filteredConversations) {
        groupForDrawer(filteredConversations)
    }

    ModalDrawerSheet(
        modifier = modifier.width(308.dp),
        drawerContainerColor = Color(0xFF0F1016),
        drawerContentColor = NuviaTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Drawer Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NuviaLogoSymbol(size = 30.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "NUVIA AI",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextPrimary,
                            letterSpacing = 0.8.sp
                        )
                    )
                }

                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Menu",
                        tint = NuviaTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search Conversations Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search conversations...",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = NuviaTextMuted,
                            fontSize = 13.sp
                        )
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search conversations",
                        tint = NuviaTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = NuviaTextMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NuviaViolet.copy(alpha = 0.6f),
                    unfocusedBorderColor = NuviaCardBorder,
                    focusedContainerColor = NuviaSurface,
                    unfocusedContainerColor = NuviaSurface,
                    focusedTextColor = NuviaTextPrimary,
                    unfocusedTextColor = NuviaTextPrimary,
                    cursorColor = NuviaVioletGlow
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(searchFocusRequester)
                    .testTag("drawer_search_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Side Menu Navigation Items
            DrawerMenuItem(
                icon = Icons.Default.AddComment,
                label = "New Chat",
                isSelected = currentTab == AppNavTab.HOME,
                accentColor = NuviaVioletGlow,
                onClick = {
                    onNewChatClick()
                    onCloseDrawer()
                },
                testTag = "drawer_new_chat"
            )

            DrawerMenuItem(
                icon = Icons.Default.AutoAwesome,
                label = "AI Studio",
                isSelected = currentTab == AppNavTab.AI_STUDIO,
                accentColor = NuviaVioletGlow,
                onClick = {
                    onAiStudioClick()
                    onCloseDrawer()
                },
                testTag = "drawer_ai_studio"
            )

            DrawerMenuItem(
                icon = Icons.Default.History,
                label = "Chat History",
                isSelected = currentTab == AppNavTab.HISTORY,
                onClick = {
                    onHistoryClick()
                    onCloseDrawer()
                },
                testTag = "drawer_chat_history"
            )

            DrawerMenuItem(
                icon = Icons.Default.Search,
                label = "Search Conversations",
                isSelected = false,
                onClick = {
                    try {
                        searchFocusRequester.requestFocus()
                    } catch (_: Exception) {
                        onHistoryClick()
                        onCloseDrawer()
                    }
                },
                testTag = "drawer_search_conversations"
            )

            DrawerMenuItem(
                icon = Icons.Default.Bookmark,
                label = "Saved Projects",
                isSelected = currentTab == AppNavTab.SAVED_PROJECTS,
                onClick = {
                    onSavedProjectsClick()
                    onCloseDrawer()
                },
                testTag = "drawer_saved_projects"
            )

            DrawerMenuItem(
                icon = Icons.Default.Settings,
                label = "Settings",
                isSelected = currentTab == AppNavTab.SETTINGS,
                onClick = {
                    onSettingsClick()
                    onCloseDrawer()
                },
                testTag = "drawer_settings"
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = NuviaCardBorder.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(8.dp))

            // Grouped Chat History Preview inside Side Menu
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (groupedConversations.isEmpty()) {
                    item {
                        Text(
                            text = if (searchQuery.isBlank()) "No conversations yet" else "No matching conversations",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = NuviaTextMuted,
                                fontSize = 12.sp
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp)
                        )
                    }
                } else {
                    groupedConversations.forEach { group ->
                        item(key = "drawer_group_${group.label}") {
                            Text(
                                text = group.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = NuviaTextMuted,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp,
                                    letterSpacing = 0.8.sp
                                ),
                                modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 4.dp)
                            )
                        }
                        items(group.items, key = { "drawer_conv_${it.id}" }) { conv ->
                            val isActive = conv.id == activeConversationId && currentTab == AppNavTab.CHAT
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isActive) NuviaVioletSoft else Color.Transparent)
                                    .clickable {
                                        onSelectConversation(conv.id)
                                        onCloseDrawer()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                                    .testTag("drawer_conv_${conv.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (conv.isPinned) Icons.Default.PushPin else Icons.Default.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = if (isActive) NuviaVioletGlow else NuviaTextMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = conv.title.ifBlank { "Conversation" },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = if (isActive) NuviaTextPrimary else NuviaTextSecondary,
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = NuviaCardBorder.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(8.dp))

            // Footer Profile Shortcut
            Surface(
                onClick = {
                    onProfileClick()
                    onCloseDrawer()
                },
                shape = RoundedCornerShape(14.dp),
                color = NuviaSurface,
                border = BorderStroke(1.dp, NuviaCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_profile_footer")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(NuviaVioletGlow.copy(alpha = 0.35f), NuviaViolet.copy(alpha = 0.25f))
                                )
                            )
                            .border(1.dp, NuviaVioletGlow.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        val initial = user?.displayName?.trim()?.firstOrNull()?.uppercaseChar()?.toString()
                        if (!initial.isNullOrBlank() && user?.displayName != "Guest") {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = NuviaTextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Profile",
                                tint = NuviaVioletGlow,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user?.displayName ?: "Explorer",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = NuviaTextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = user?.email?.takeIf { it.isNotBlank() } ?: "Manage profile & settings",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = NuviaTextMuted,
                                fontSize = 11.sp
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

@Composable
private fun DrawerMenuItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    accentColor: Color = NuviaTextPrimary,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) NuviaVioletSoft else Color.Transparent)
            .then(
                if (isSelected) Modifier.border(1.dp, NuviaViolet.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) NuviaVioletGlow else accentColor,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = if (isSelected) Color.White else NuviaTextPrimary,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 14.sp
            )
        )
    }
}

private fun groupForDrawer(list: List<ConversationEntity>): List<DrawerHistoryGroup> {
    val pinned = list.filter { it.isPinned }
    val unpinned = list.filter { !it.isPinned }

    val now = System.currentTimeMillis()
    val oneDayMs = 24 * 60 * 60 * 1000L
    val sevenDaysMs = 7 * oneDayMs
    val thirtyDaysMs = 30 * oneDayMs

    val today = mutableListOf<ConversationEntity>()
    val yesterday = mutableListOf<ConversationEntity>()
    val prev7 = mutableListOf<ConversationEntity>()
    val prev30 = mutableListOf<ConversationEntity>()
    val older = mutableListOf<ConversationEntity>()

    for (conv in unpinned) {
        val diff = now - conv.updatedAt
        when {
            diff < oneDayMs -> today.add(conv)
            diff < 2 * oneDayMs -> yesterday.add(conv)
            diff < sevenDaysMs -> prev7.add(conv)
            diff < thirtyDaysMs -> prev30.add(conv)
            else -> older.add(conv)
        }
    }

    val result = mutableListOf<DrawerHistoryGroup>()
    if (pinned.isNotEmpty()) result.add(DrawerHistoryGroup("PINNED", pinned))
    if (today.isNotEmpty()) result.add(DrawerHistoryGroup("TODAY", today))
    if (yesterday.isNotEmpty()) result.add(DrawerHistoryGroup("YESTERDAY", yesterday))
    if (prev7.isNotEmpty()) result.add(DrawerHistoryGroup("PREVIOUS 7 DAYS", prev7))
    if (prev30.isNotEmpty()) result.add(DrawerHistoryGroup("PREVIOUS 30 DAYS", prev30))
    if (older.isNotEmpty()) result.add(DrawerHistoryGroup("OLDER", older))
    return result
}
