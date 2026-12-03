package com.example.ui.screens.history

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.ConversationEntity
import com.example.ui.components.ExportSessionDialog
import com.example.ui.components.NuviaTopBar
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.activity.compose.BackHandler

private data class HistoryGroup(
    val title: String,
    val items: List<ConversationEntity>
)

@Composable
fun HistoryScreen(
    viewModel: MainViewModel,
    onOpenMenu: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.setNavTab(AppNavTab.HOME)
    }
    val currentUser by viewModel.currentUser.collectAsState()
    val conversations by viewModel.conversationList.collectAsState()
    val searchQuery by viewModel.historySearchQuery.collectAsState()
    val exportData by viewModel.exportSessionState.collectAsState()

    var renameDialogTarget by remember { mutableStateOf<ConversationEntity?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var deleteDialogTarget by remember { mutableStateOf<ConversationEntity?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    val filteredList = remember(conversations, searchQuery) {
        if (searchQuery.isBlank()) conversations
        else conversations.filter {
            it.title.contains(searchQuery, ignoreCase = true) || it.preview.contains(searchQuery, ignoreCase = true)
        }
    }

    val groupedConversations = remember(filteredList) {
        groupConversationsByTime(filteredList)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NuviaBackground)
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            NuviaTopBar(
                user = currentUser,
                onMenuClick = onOpenMenu,
                onProfileClick = { viewModel.setNavTab(AppNavTab.PROFILE) },
                titleOverride = "Chat History",
                onLogoClick = { viewModel.setNavTab(AppNavTab.HOME) }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Subtitle + Clear History Action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Resume, search, manage & export conversations",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = NuviaTextSecondary
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    if (conversations.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearAllDialog = true },
                            modifier = Modifier.testTag("clear_all_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear All History",
                                tint = Color(0xFFF87171),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setHistorySearchQuery(it) },
                    placeholder = {
                        Text(
                            "Search conversations & topics...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = NuviaTextMuted)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = NuviaVioletGlow,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input"),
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

                if (filteredList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.ChatBubbleOutline,
                                contentDescription = "No chats",
                                tint = NuviaTextMuted,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (searchQuery.isBlank()) "No conversation history yet." else "No matching chats found.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = NuviaTextSecondary)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 84.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        groupedConversations.forEach { group ->
                            if (group.items.isNotEmpty()) {
                                item(key = "header_${group.title}") {
                                    Text(
                                        text = group.title,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = NuviaVioletGlow,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp
                                        ),
                                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp, start = 4.dp)
                                    )
                                }
                                items(group.items, key = { it.id }) { conv ->
                                    ConversationHistoryCard(
                                        conversation = conv,
                                        onClick = { viewModel.selectConversation(conv.id) },
                                        onExport = { viewModel.openExportSession(conv) },
                                        onTogglePin = { viewModel.togglePinConversation(conv.id) },
                                        onRename = {
                                            renameDialogTarget = conv
                                            renameInput = conv.title
                                        },
                                        onDelete = { deleteDialogTarget = conv }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating New Chat Button
        FloatingActionButton(
            onClick = { viewModel.createNewChat(navigateToHome = true) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("history_fab_new_chat"),
            containerColor = NuviaVioletGlow,
            contentColor = Color(0xFF0C0D12),
            shape = CircleShape
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = "New Chat")
        }

        // Export Session Dialog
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

        // Rename Dialog
        if (renameDialogTarget != null) {
            AlertDialog(
                onDismissRequest = { renameDialogTarget = null },
                title = { Text("Rename Conversation", color = NuviaTextPrimary) },
                text = {
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NuviaTextPrimary,
                            unfocusedTextColor = NuviaTextPrimary,
                            focusedBorderColor = NuviaVioletGlow,
                            unfocusedBorderColor = NuviaCardBorder
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            renameDialogTarget?.let {
                                viewModel.renameConversation(it.id, renameInput)
                            }
                            renameDialogTarget = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NuviaVioletGlow)
                    ) {
                        Text("Save", color = Color(0xFF0C0D12))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { renameDialogTarget = null }) {
                        Text("Cancel", color = NuviaTextSecondary)
                    }
                },
                containerColor = NuviaSurface
            )
        }

        // Delete Dialog
        if (deleteDialogTarget != null) {
            AlertDialog(
                onDismissRequest = { deleteDialogTarget = null },
                title = { Text("Delete Conversation?", color = NuviaTextPrimary) },
                text = {
                    Text(
                        "Are you sure you want to delete \"${deleteDialogTarget?.title}\"? This action cannot be undone.",
                        color = NuviaTextSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            deleteDialogTarget?.let {
                                viewModel.deleteConversation(it.id)
                            }
                            deleteDialogTarget = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                    ) {
                        Text("Delete", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deleteDialogTarget = null }) {
                        Text("Cancel", color = NuviaTextSecondary)
                    }
                },
                containerColor = NuviaSurface
            )
        }

        // Clear All History Dialog
        if (showClearAllDialog) {
            AlertDialog(
                onDismissRequest = { showClearAllDialog = false },
                title = { Text("Clear All Chat History?", color = NuviaTextPrimary) },
                text = {
                    Text(
                        "This will permanently delete all your previous AI chat sessions and messages. Are you sure?",
                        color = NuviaTextSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.clearAllChatHistory()
                            showClearAllDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                    ) {
                        Text("Clear All", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearAllDialog = false }) {
                        Text("Cancel", color = NuviaTextSecondary)
                    }
                },
                containerColor = NuviaSurface
            )
        }
    }
}

private fun groupConversationsByTime(list: List<ConversationEntity>): List<HistoryGroup> {
    val pinned = list.filter { it.isPinned }
    val unpinned = list.filter { !it.isPinned }

    val now = System.currentTimeMillis()
    val oneDayMs = 24 * 60 * 60 * 1000L
    val sevenDaysMs = 7 * oneDayMs
    val thirtyDaysMs = 30 * oneDayMs

    val todayList = mutableListOf<ConversationEntity>()
    val yesterdayList = mutableListOf<ConversationEntity>()
    val prev7DaysList = mutableListOf<ConversationEntity>()
    val prev30DaysList = mutableListOf<ConversationEntity>()
    val olderList = mutableListOf<ConversationEntity>()

    for (conv in unpinned) {
        val diff = now - conv.updatedAt
        when {
            diff < oneDayMs -> todayList.add(conv)
            diff < 2 * oneDayMs -> yesterdayList.add(conv)
            diff < sevenDaysMs -> prev7DaysList.add(conv)
            diff < thirtyDaysMs -> prev30DaysList.add(conv)
            else -> olderList.add(conv)
        }
    }

    val result = mutableListOf<HistoryGroup>()
    if (pinned.isNotEmpty()) {
        result.add(HistoryGroup("📌 PINNED CHATS", pinned))
    }
    if (todayList.isNotEmpty()) {
        result.add(HistoryGroup("TODAY", todayList))
    }
    if (yesterdayList.isNotEmpty()) {
        result.add(HistoryGroup("YESTERDAY", yesterdayList))
    }
    if (prev7DaysList.isNotEmpty()) {
        result.add(HistoryGroup("PREVIOUS 7 DAYS", prev7DaysList))
    }
    if (prev30DaysList.isNotEmpty()) {
        result.add(HistoryGroup("PREVIOUS 30 DAYS", prev30DaysList))
    }
    if (olderList.isNotEmpty()) {
        result.add(HistoryGroup("OLDER CONVERSATIONS", olderList))
    }

    return result
}

@Composable
private fun ConversationHistoryCard(
    conversation: ConversationEntity,
    onClick: () -> Unit,
    onExport: () -> Unit,
    onTogglePin: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val dateStr = remember(conversation.updatedAt) {
        val sdf = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
        sdf.format(Date(conversation.updatedAt))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("history_item_${conversation.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
        border = BorderStroke(
            1.dp,
            if (conversation.isPinned) NuviaVioletGlow.copy(alpha = 0.5f) else NuviaCardBorder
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
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(NuviaVioletGlow.copy(alpha = 0.16f), NuviaViolet.copy(alpha = 0.16f))
                        )
                    )
                    .border(1.dp, NuviaVioletGlow.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (conversation.isPinned) Icons.Default.PushPin else Icons.Default.ChatBubbleOutline,
                    contentDescription = null,
                    tint = NuviaVioletGlow,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = conversation.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = NuviaTextPrimary
                        ),
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = NuviaTextMuted,
                            fontSize = 10.5.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = conversation.preview.ifBlank { "Tap to resume conversation" },
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = NuviaTextSecondary,
                        fontSize = 12.sp
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("menu_button_${conversation.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Options",
                        tint = NuviaTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.background(NuviaSurface)
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (conversation.isPinned) "Unpin Chat" else "Pin Chat",
                                color = NuviaTextPrimary,
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (conversation.isPinned) Icons.Outlined.PushPin else Icons.Default.PushPin,
                                contentDescription = null,
                                tint = NuviaVioletGlow,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onTogglePin()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Rename", color = NuviaTextPrimary, fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = NuviaTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Export & Share", color = NuviaTextPrimary, fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = NuviaVioletGlow,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onExport()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = Color(0xFFF87171), fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = Color(0xFFF87171),
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}
