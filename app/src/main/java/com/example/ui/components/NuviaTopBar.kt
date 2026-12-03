package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.UserEntity
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaSurface
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaViolet
import com.example.ui.theme.NuviaVioletGlow

@Composable
fun NuviaTopBar(
    user: UserEntity?,
    onMenuClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleOverride: String? = null,
    onLogoClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(NuviaBackground.copy(alpha = 0.96f))
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Left: Menu Icon
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .testTag("topbar_menu_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Open Menu",
                    tint = NuviaTextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Top Center: NUVIA AI Logo & Name
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .then(
                        if (onLogoClick != null) Modifier.clickable { onLogoClick() } else Modifier
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("topbar_brand_center")
            ) {
                NuviaLogoSymbol(size = 28.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = titleOverride ?: "NUVIA AI",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = NuviaTextPrimary,
                        fontSize = 16.sp,
                        letterSpacing = 0.8.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Top Right: Profile Avatar
            val initial = user?.displayName?.trim()?.firstOrNull()?.uppercaseChar()?.toString()
            Surface(
                onClick = onProfileClick,
                shape = CircleShape,
                color = NuviaSurface,
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(NuviaVioletGlow.copy(alpha = 0.65f), NuviaViolet.copy(alpha = 0.35f))
                    )
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .testTag("topbar_profile_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .background(
                            Brush.radialGradient(
                                listOf(NuviaViolet.copy(alpha = 0.22f), Color.Transparent)
                            )
                        )
                ) {
                    if (!initial.isNullOrBlank() && user?.displayName != "Guest") {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = NuviaVioletGlow,
                                fontSize = 15.sp
                            )
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Profile",
                            tint = NuviaVioletGlow,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
