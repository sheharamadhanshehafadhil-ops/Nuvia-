package com.example.ui.screens.profile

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.AppOwnerSecurity
import com.example.ui.components.LanguageSelectorDialog
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaError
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
fun ProfileScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.setNavTab(AppNavTab.HOME)
    }

    val context = LocalContext.current
    val user by viewModel.currentUser.collectAsState()
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()
    val autoSpeak by viewModel.autoSpeakResponses.collectAsState()
    val soundEnabled by viewModel.soundEnabled.collectAsState()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var editNameInput by remember { mutableStateOf(user?.displayName ?: "") }
    var showLanguagePicker by remember { mutableStateOf(false) }

    val isAuthorizedOwner = AppOwnerSecurity.isAuthorizedOwner(user?.email) || user?.isAdmin == true
    val initial = user?.displayName?.trim()?.firstOrNull()?.uppercaseChar()?.toString()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NuviaBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Minimal Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.setNavTab(AppNavTab.HOME) },
                modifier = Modifier.testTag("profile_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = NuviaTextPrimary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Profile",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = NuviaTextPrimary,
                    fontSize = 20.sp
                )
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. User Avatar & Account Information
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = NuviaSurface,
                    border = BorderStroke(1.dp, NuviaCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(NuviaVioletGlow.copy(alpha = 0.35f), NuviaViolet.copy(alpha = 0.2f))
                                    )
                                )
                                .border(1.5.dp, NuviaVioletGlow.copy(alpha = 0.65f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!initial.isNullOrBlank() && user?.displayName != "Guest") {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "User Avatar",
                                    tint = NuviaVioletGlow,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = user?.displayName ?: "Explorer",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = NuviaTextPrimary
                                    )
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = {
                                        editNameInput = user?.displayName ?: ""
                                        showEditProfileDialog = true
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Name",
                                        tint = NuviaVioletGlow,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            Text(
                                text = if (isAuthorizedOwner) AppOwnerSecurity.maskPrivateEmail(user?.email)
                                else (user?.email?.takeIf { it.isNotBlank() } ?: "guest@nuvia.ai"),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = NuviaTextSecondary,
                                    fontSize = 12.5.sp
                                )
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NuviaViolet.copy(alpha = 0.14f),
                                border = BorderStroke(0.75.dp, NuviaViolet.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = if (isAuthorizedOwner) "Verified Owner"
                                    else if (user?.isPremium == true) "NUVIA Pro"
                                    else "Free Plan • Video Studio Available",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = NuviaVioletGlow,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Language Settings
            item {
                ProfileSectionLabel("LANGUAGE SETTINGS")
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NuviaSurface,
                    border = BorderStroke(1.dp, NuviaCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ProfileNavRow(
                        icon = Icons.Default.Language,
                        title = "Assistant Language",
                        subtitle = "${selectedLanguage.flagEmoji} ${selectedLanguage.name} (${selectedLanguage.nativeName})",
                        onClick = { showLanguagePicker = true },
                        testTag = "profile_language_row"
                    )
                }
            }

            // 3. App Preferences
            item {
                ProfileSectionLabel("APP PREFERENCES")
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NuviaSurface,
                    border = BorderStroke(1.dp, NuviaCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        ProfileToggleRow(
                            icon = Icons.Default.RecordVoiceOver,
                            title = "Auto-Speak Responses",
                            subtitle = "Read AI replies aloud automatically",
                            checked = autoSpeak,
                            onCheckedChange = { viewModel.setAutoSpeakResponses(it) }
                        )
                        HorizontalDivider(color = NuviaCardBorder.copy(alpha = 0.6f))
                        ProfileToggleRow(
                            icon = Icons.Default.VolumeUp,
                            title = "Ambient Sound Effects",
                            subtitle = "Gentle chime when opening NUVIA",
                            checked = soundEnabled,
                            onCheckedChange = { viewModel.toggleSoundEnabled() }
                        )
                        HorizontalDivider(color = NuviaCardBorder.copy(alpha = 0.6f))
                        ProfileNavRow(
                            icon = Icons.Default.Memory,
                            title = "AI Memory",
                            subtitle = "Manage remembered preferences and notes",
                            onClick = { viewModel.openMemoryScreen() }
                        )
                        HorizontalDivider(color = NuviaCardBorder.copy(alpha = 0.6f))
                        ProfileNavRow(
                            icon = Icons.Default.Settings,
                            title = "All App Settings",
                            subtitle = "Voice speed, pitch & API configuration",
                            onClick = { viewModel.setNavTab(AppNavTab.SETTINGS) }
                        )
                    }
                }
            }

            // 4. Account Settings
            item {
                ProfileSectionLabel("ACCOUNT SETTINGS")
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NuviaSurface,
                    border = BorderStroke(1.dp, NuviaCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        ProfileNavRow(
                            icon = Icons.Default.Email,
                            title = "Switch or Link Account",
                            subtitle = "Sign in with a different email address",
                            onClick = { viewModel.openEmailAuthDialog() },
                            testTag = "profile_switch_account"
                        )
                        HorizontalDivider(color = NuviaCardBorder.copy(alpha = 0.6f))
                        ProfileNavRow(
                            icon = Icons.Default.MovieCreation,
                            title = "Video Studio",
                            subtitle = "Open Text-to-Video & Image-to-Video workspace",
                            onClick = { viewModel.setNavTab(AppNavTab.VIDEO_STUDIO) }
                        )
                        HorizontalDivider(color = NuviaCardBorder.copy(alpha = 0.6f))
                        ProfileNavRow(
                            icon = Icons.Default.Star,
                            title = "Video Studio Plan & Credits",
                            subtitle = if (user?.isPremium == true) "Active Video Studio Subscription" else "Normal Chat & Images are Free • Upgrade for Video Studio",
                            iconTint = NuviaGold,
                            onClick = { viewModel.openUpgradeScreen() }
                        )
                        if (isAuthorizedOwner) {
                            HorizontalDivider(color = NuviaCardBorder.copy(alpha = 0.6f))
                            ProfileNavRow(
                                icon = Icons.Default.AdminPanelSettings,
                                title = "Owner Dashboard",
                                subtitle = "Manage analytics, pricing & payouts",
                                iconTint = Color(0xFFF43F5E),
                                onClick = { viewModel.openAdminScreen() }
                            )
                        }
                    }
                }
            }

            // 5. Sign Out
            item {
                Surface(
                    onClick = { viewModel.logout(context) },
                    shape = RoundedCornerShape(16.dp),
                    color = NuviaError.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, NuviaError.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_sign_out_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign Out",
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sign Out",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFF87171)
                            )
                        )
                    }
                }
            }
        }
    }

    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = NuviaSurface,
            title = { Text("Update Display Name", color = NuviaTextPrimary) },
            text = {
                OutlinedTextField(
                    value = editNameInput,
                    onValueChange = { editNameInput = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NuviaVioletGlow,
                        unfocusedBorderColor = NuviaCardBorder,
                        focusedTextColor = NuviaTextPrimary,
                        unfocusedTextColor = NuviaTextPrimary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateProfile(editNameInput.trim(), user?.avatarUrl)
                        showEditProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NuviaViolet)
                ) {
                    Text("Save", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = NuviaTextSecondary)
                }
            }
        )
    }

    if (showLanguagePicker) {
        LanguageSelectorDialog(
            currentLanguageCode = selectedLanguage.code,
            onLanguageSelected = { lang -> viewModel.selectLanguage(lang) },
            onDismiss = { showLanguagePicker = false }
        )
    }
}

@Composable
private fun ProfileSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            color = NuviaTextMuted,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            fontSize = 11.sp
        ),
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun ProfileNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color = NuviaVioletGlow,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = NuviaTextPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.5.sp
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = NuviaTextSecondary,
                    fontSize = 12.sp
                )
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = NuviaTextMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ProfileToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = NuviaVioletGlow,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = NuviaTextPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.5.sp
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = NuviaTextSecondary,
                    fontSize = 12.sp
                )
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NuviaViolet
            )
        )
    }
}
