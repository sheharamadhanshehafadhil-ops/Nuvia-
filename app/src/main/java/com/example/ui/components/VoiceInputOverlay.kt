package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaPurple
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import com.example.util.MultilingualManager
import com.example.util.SupportedLanguage

@Composable
fun VoiceInputOverlay(
    isListening: Boolean,
    transcript: String = "",
    rmsLevel: Float = 0f,
    selectedLanguage: SupportedLanguage = MultilingualManager.AUTO_DETECT,
    onLanguageChange: (SupportedLanguage) -> Unit = {},
    onStopListening: () -> Unit,
    onSendTranscript: (String) -> Unit = {}
) {
    if (!isListening) return

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val dynamicScale = (pulseScale + (rmsLevel * 0.4f)).coerceIn(0.9f, 1.7f)

    Dialog(onDismissRequest = onStopListening) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0C101C)),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                Brush.horizontalGradient(listOf(NuviaCyan, NuviaPurple))
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Header
                Text(
                    text = "NUVIA Speech-to-Text",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = NuviaTextPrimary
                    )
                )

                Text(
                    text = "Ongea kwa Kiswahili au Kiingereza",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = NuviaCyan,
                        fontSize = 12.sp
                    ),
                    modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                )

                // Quick Language Selector Tabs (Swahili & English)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF141B2D))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val swahiliLang = MultilingualManager.LANGUAGES.firstOrNull { it.code == "sw" } ?: MultilingualManager.AUTO_DETECT
                    val englishLang = MultilingualManager.LANGUAGES.firstOrNull { it.code == "en" } ?: MultilingualManager.AUTO_DETECT
                    val autoLang = MultilingualManager.AUTO_DETECT

                    LanguagePill(
                        text = "🇹🇿 Kiswahili",
                        isSelected = selectedLanguage.code == "sw",
                        onClick = { onLanguageChange(swahiliLang) }
                    )
                    LanguagePill(
                        text = "🇺🇸 English",
                        isSelected = selectedLanguage.code == "en",
                        onClick = { onLanguageChange(englishLang) }
                    )
                    LanguagePill(
                        text = "🌐 Auto",
                        isSelected = selectedLanguage.code == "auto",
                        onClick = { onLanguageChange(autoLang) }
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Pulsing Mic Sphere
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(130.dp)
                ) {
                    // Outer Halo
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .scale(dynamicScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(NuviaCyan.copy(alpha = 0.35f), Color.Transparent)
                                )
                            )
                    )

                    // Inner mic circle
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(NuviaCyan, NuviaPurple)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Listening",
                            tint = Color(0xFF07090E),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Live Transcript Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(85.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF12182B))
                        .border(1.dp, Color(0xFF1E2840), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (transcript.isNotBlank()) "\"$transcript\"" else "Inakusikiliza... sema sasa hivi...",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (transcript.isNotBlank()) NuviaTextPrimary else NuviaTextMuted,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onStopListening,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("voice_stop_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F293D))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "Done",
                            tint = NuviaCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Maliza",
                            color = NuviaTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }

                    if (transcript.isNotBlank()) {
                        Button(
                            onClick = {
                                onStopListening()
                                onSendTranscript(transcript)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("voice_send_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NuviaCyan)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Tuma",
                                tint = Color(0xFF07090E),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tuma Papo Hapo",
                                color = Color(0xFF07090E),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguagePill(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) NuviaCyan.copy(alpha = 0.2f) else Color.Transparent)
            .border(
                1.dp,
                if (isSelected) NuviaCyan else Color.Transparent,
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) NuviaCyan else NuviaTextSecondary,
                fontSize = 11.sp
            )
        )
    }
}
