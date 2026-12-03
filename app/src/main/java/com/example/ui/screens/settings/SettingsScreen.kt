package com.example.ui.screens.settings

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.engine.ResponseSpeedMode
import com.example.data.repository.AppOwnerSecurity
import com.example.ui.components.ApiConfigurationDialog
import com.example.ui.components.LanguageSelectorDialog
import com.example.ui.components.NuviaLogoSymbol
import com.example.ui.components.NuviaTopBar
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBg
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaGold
import com.example.ui.theme.NuviaSurfaceVariant
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import com.example.ui.theme.NuviaViolet
import com.example.ui.theme.NuviaVioletGlow
import com.example.viewmodel.AppNavTab
import com.example.viewmodel.MainViewModel
import androidx.activity.compose.BackHandler

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onOpenMenu: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.setNavTab(AppNavTab.HOME)
    }
    val currentUser by viewModel.currentUser.collectAsState()
    val isAuthorizedOwner = AppOwnerSecurity.isAuthorizedOwner(currentUser?.email) || currentUser?.isAdmin == true
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()
    val responseSpeedMode by viewModel.responseSpeedMode.collectAsState()
    val customInstructions by viewModel.customInstructions.collectAsState()
    val autoSpeak by viewModel.autoSpeakResponses.collectAsState()
    val pitch by viewModel.voicePitch.collectAsState()
    val speed by viewModel.voiceSpeed.collectAsState()
    val soundEnabled by viewModel.soundEnabled.collectAsState()
    val showApiGuide by viewModel.showApiGuideDialog.collectAsState()

    var showLanguagePicker by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NuviaBackground)
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            NuviaTopBar(
                user = currentUser,
                onMenuClick = onOpenMenu,
                onProfileClick = { viewModel.setNavTab(AppNavTab.PROFILE) },
                titleOverride = "Settings",
                onLogoClick = { viewModel.setNavTab(AppNavTab.HOME) }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = "Configure voice synthesis, multilingual AI, memory & engine setup",
                        style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                // Welcome & Peaceful Onboarding
                item {
                    SettingsSectionHeader("EXPERIENCE & SOUND")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Peaceful Ambient & Opening Sound",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = NuviaTextPrimary
                                        )
                                    )
                                    Text(
                                        text = "Play soft harmonic chime upon opening NUVIA",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = NuviaTextSecondary,
                                            fontSize = 11.5.sp
                                        )
                                    )
                                }
                                Switch(
                                    checked = soundEnabled,
                                    onCheckedChange = { viewModel.toggleSoundEnabled() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color(0xFF0C0D12),
                                        checkedTrackColor = NuviaVioletGlow
                                    )
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsClickableCard(
                        icon = Icons.Default.AutoAwesome,
                        title = "Skrini ya Kukaribisha (Welcome Screen)",
                        subtitle = "Fungua skrini ya makaribisho ya furaha, upendo na heshima",
                        accentColor = NuviaVioletGlow,
                        onClick = { viewModel.replayOpeningExperience() }
                    )
                }

                // Language Preference
                item {
                    SettingsSectionHeader("LANGUAGE & LOCALIZATION")
                    SettingsClickableCard(
                        icon = Icons.Default.Language,
                        title = "Primary Assistant Language",
                        subtitle = "${selectedLanguage.flagEmoji} ${selectedLanguage.name} (${selectedLanguage.nativeName})",
                        accentColor = NuviaVioletGlow,
                        onClick = {
                            showLanguagePicker = true
                        }
                    )
                }

                // Voice & Speech Settings
                item {
                    SettingsSectionHeader("VOICE SYNTHESIS & TTS")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto-Speak Responses",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = NuviaTextPrimary
                                        )
                                    )
                                    Text(
                                        text = "Automatically read out Nuvia's answers aloud",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = NuviaTextSecondary,
                                            fontSize = 11.5.sp
                                        )
                                    )
                                }
                                Switch(
                                    checked = autoSpeak,
                                    onCheckedChange = { viewModel.setAutoSpeakResponses(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color(0xFF0C0D12),
                                        checkedTrackColor = NuviaVioletGlow
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Voice Speed Slider
                            Text(
                                text = "Speech Rate: ${String.format("%.1fx", speed)}",
                                style = MaterialTheme.typography.labelSmall.copy(color = NuviaTextMuted)
                            )
                            Slider(
                                value = speed,
                                onValueChange = { viewModel.setVoiceSpeed(it) },
                                valueRange = 0.5f..2.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = NuviaVioletGlow,
                                    activeTrackColor = NuviaVioletGlow,
                                    inactiveTrackColor = NuviaSurfaceVariant
                                )
                            )

                            // Voice Pitch Slider
                            Text(
                                text = "Voice Pitch: ${String.format("%.1fx", pitch)}",
                                style = MaterialTheme.typography.labelSmall.copy(color = NuviaTextMuted)
                            )
                            Slider(
                                value = pitch,
                                onValueChange = { viewModel.setVoicePitch(it) },
                                valueRange = 0.5f..1.5f,
                                colors = SliderDefaults.colors(
                                    thumbColor = NuviaViolet,
                                    activeTrackColor = NuviaViolet,
                                    inactiveTrackColor = NuviaSurfaceVariant
                                )
                            )
                        }
                    }
                }

                // Intelligence & Memory
                item {
                    SettingsSectionHeader("INTELLIGENCE & BACKEND")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Response Speed & Reasoning",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = NuviaTextPrimary
                                )
                            )
                            Text(
                                text = responseSpeedMode.description,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = NuviaTextSecondary,
                                    fontSize = 11.5.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ResponseSpeedMode.entries.forEach { mode ->
                                    val selected = responseSpeedMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (selected) NuviaViolet.copy(alpha = 0.24f) else NuviaSurfaceVariant
                                            )
                                            .border(
                                                1.dp,
                                                if (selected) NuviaVioletGlow else NuviaCardBorder,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable { viewModel.setResponseSpeedMode(mode) }
                                            .padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = if (selected) Color.White else NuviaTextSecondary,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsClickableCard(
                        icon = Icons.Default.Tune,
                        title = "Custom Instructions",
                        subtitle = if (customInstructions.isBlank()) {
                            "Set tone, formatting, and personal response preferences"
                        } else {
                            customInstructions.take(64)
                        },
                        accentColor = Color(0xFFEAB308),
                        onClick = { viewModel.openCustomInstructionsDialog() }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsClickableCard(
                        icon = Icons.Default.Memory,
                        title = "AI Memory Settings",
                        subtitle = "Manage facts, preferences & learned context",
                        accentColor = NuviaVioletGlow,
                        onClick = { viewModel.openMemoryScreen() }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsClickableCard(
                        icon = Icons.Default.Key,
                        title = "AI & Video API Configuration",
                        subtitle = "Inspect Gemini & Veo API settings",
                        accentColor = NuviaViolet,
                        onClick = { viewModel.setApiGuideDialogVisible(true) }
                    )
                }

                // Subscription
                item {
                    SettingsSectionHeader(if (isAuthorizedOwner) "SUBSCRIPTION & ADMINISTRATION" else "SUBSCRIPTION")
                    SettingsClickableCard(
                        icon = Icons.Default.Star,
                        title = "Nuvia Video Studio Plan",
                        subtitle = "View video credit perks & unlock 4K video rendering",
                        accentColor = NuviaGold,
                        onClick = { viewModel.openUpgradeScreen() }
                    )
                    if (isAuthorizedOwner) {
                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsClickableCard(
                            icon = Icons.Default.AdminPanelSettings,
                            title = "Admin Portal & Health Metrics",
                            subtitle = "View server latency, token rates & security audit logs",
                            accentColor = Color(0xFFF43F5E),
                            onClick = { viewModel.openAdminScreen() }
                        )
                    }
                }

                // About Brand
                item {
                    SettingsSectionHeader("ABOUT")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            NuviaLogoSymbol(size = 48.dp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "NUVIA AI",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextPrimary
                                )
                            )
                            Text(
                                text = "Intelligence. Simplified.",
                                style = MaterialTheme.typography.labelSmall.copy(color = NuviaVioletGlow)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Version 1.0.0 • Minimal Chat Workspace",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = NuviaTextMuted,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }
            }
        }

        if (showApiGuide) {
            ApiConfigurationDialog(onDismiss = { viewModel.setApiGuideDialogVisible(false) })
        }

        if (showLanguagePicker) {
            LanguageSelectorDialog(
                currentLanguageCode = selectedLanguage.code,
                onLanguageSelected = { lang ->
                    viewModel.selectLanguage(lang)
                },
                onDismiss = { showLanguagePicker = false }
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            color = NuviaTextMuted,
            letterSpacing = 0.8.sp
        ),
        modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsClickableCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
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
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.15f))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = NuviaTextPrimary
                    )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = NuviaTextSecondary,
                        fontSize = 11.5.sp
                    )
                )
            }
        }
    }
}
