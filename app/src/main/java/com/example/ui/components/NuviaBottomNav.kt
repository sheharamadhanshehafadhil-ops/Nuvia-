package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaPurple
import com.example.ui.theme.NuviaTextMuted
import com.example.viewmodel.AppNavTab

@Composable
fun NuviaBottomNav(
    selectedTab: AppNavTab,
    onTabSelected: (AppNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(NuviaBackground.copy(alpha = 0.96f))
            .border(
                width = 0.75.dp,
                color = NuviaCardBorder.copy(alpha = 0.8f),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            )
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTabItem(
                tab = AppNavTab.HOME,
                label = "Home",
                icon = Icons.Default.Home,
                isSelected = selectedTab == AppNavTab.HOME,
                onClick = { onTabSelected(AppNavTab.HOME) }
            )

            NavTabItem(
                tab = AppNavTab.CHAT,
                label = "Chat",
                icon = Icons.Default.ChatBubbleOutline,
                isSelected = selectedTab == AppNavTab.CHAT,
                onClick = { onTabSelected(AppNavTab.CHAT) }
            )

            NavTabItem(
                tab = AppNavTab.HISTORY,
                label = "History",
                icon = Icons.Default.History,
                isSelected = selectedTab == AppNavTab.HISTORY,
                onClick = { onTabSelected(AppNavTab.HISTORY) }
            )

            NavTabItem(
                tab = AppNavTab.PROFILE,
                label = "Profile",
                icon = Icons.Default.PersonOutline,
                isSelected = selectedTab == AppNavTab.PROFILE || selectedTab == AppNavTab.SETTINGS,
                onClick = { onTabSelected(AppNavTab.PROFILE) }
            )
        }
    }
}

@Composable
private fun NavTabItem(
    tab: AppNavTab,
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val iconColor by animateColorAsState(
        targetValue = if (isSelected) NuviaCyan else NuviaTextMuted,
        animationSpec = tween(200),
        label = "nav_icon_color"
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected) NuviaCyan else NuviaTextMuted,
        animationSpec = tween(200),
        label = "nav_text_color"
    )

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("nav_tab_${tab.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val bgModifier = if (isSelected) {
            Modifier.background(
                Brush.linearGradient(
                    listOf(NuviaCyan.copy(alpha = 0.18f), NuviaPurple.copy(alpha = 0.18f))
                )
            )
        } else {
            Modifier.background(Color.Transparent)
        }

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .then(bgModifier)
                .border(
                    width = if (isSelected) 0.75.dp else 0.dp,
                    color = if (isSelected) NuviaCyan.copy(alpha = 0.4f) else Color.Transparent,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = textColor
            ),
            maxLines = 1
        )
    }
}
