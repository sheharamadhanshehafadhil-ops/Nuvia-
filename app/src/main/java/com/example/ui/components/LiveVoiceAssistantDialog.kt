package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaGold
import com.example.ui.theme.NuviaPurple
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary

@Composable
fun LiveVoiceAssistantDialog(
    isListening: Boolean,
    isSpeaking: Boolean,
    transcript: String,
    lastAiReply: String?,
    languageName: String,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onDismiss: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "voice_wave")
    val pulse1 by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse1"
    )
    val pulse2 by infiniteTransition.animateFloat(
        initialValue = 1.1f,
        targetValue = 1.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse2"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF0050812))
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1224)),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(listOf(NuviaCyan.copy(alpha = 0.6f), NuviaPurple.copy(alpha = 0.6f)))
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isListening || isSpeaking) Color(0xFF10B981) else NuviaCyan)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "NUVIA LIVE VOICE MODE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaCyan,
                                    letterSpacing = 1.sp
                                )
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF161E33))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = NuviaTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    // Animated Glowing Voice Sphere
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(170.dp)
                    ) {
                        if (isListening || isSpeaking) {
                            // Outer Halo Pulse 2
                            Box(
                                modifier = Modifier
                                    .size(160.dp)
                                    .scale(pulse2)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                (if (isSpeaking) NuviaPurple else NuviaCyan).copy(alpha = 0.2f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )

                            // Outer Halo Pulse 1
                            Box(
                                modifier = Modifier
                                    .size(125.dp)
                                    .scale(pulse1)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                (if (isSpeaking) NuviaPurple else NuviaCyan).copy(alpha = 0.35f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }

                        // Core Glowing Button
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        if (isSpeaking)
                                            listOf(NuviaPurple, NuviaGold)
                                        else
                                            listOf(NuviaCyan, NuviaPurple)
                                    )
                                )
                                .clickable {
                                    if (isListening) onStopListening()
                                    else if (isSpeaking) onStopSpeaking()
                                    else onStartListening()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    isSpeaking -> Icons.AutoMirrored.Filled.VolumeUp
                                    isListening -> Icons.Default.Mic
                                    else -> Icons.Default.Mic
                                },
                                contentDescription = "Voice Action",
                                tint = Color(0xFF07090E),
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Status Indicator
                    Text(
                        text = when {
                            isSpeaking -> "NUVIA AI inazungumza..."
                            isListening -> "Inakusikiliza... Ongea sasa"
                            else -> "Gusa tufe hapo juu ili kuanza kuongea"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextPrimary
                        )
                    )

                    Text(
                        text = "Lugha: $languageName (Kiswahili & 50+ Languages)",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = NuviaTextSecondary,
                            fontSize = 12.sp
                        ),
                        modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
                    )

                    // Transcript / Response Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF12182D))
                            .border(1.dp, Color(0xFF1E2842), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        val displayText = when {
                            transcript.isNotBlank() -> "\"$transcript\""
                            !lastAiReply.isNullOrBlank() -> lastAiReply
                            else -> "Mazungumzo yako ya sauti yataonekana hapa..."
                        }

                        Text(
                            text = displayText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = if (transcript.isNotBlank() || !lastAiReply.isNullOrBlank()) NuviaTextPrimary else NuviaTextMuted,
                                lineHeight = 18.sp,
                                fontSize = 12.5.sp
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Control Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isListening) {
                            Button(
                                onClick = onStopListening,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("live_voice_stop_listen"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48))
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Acha Kusikiliza", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        } else {
                            Button(
                                onClick = onStartListening,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("live_voice_start_listen"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NuviaCyan)
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = null, tint = Color(0xFF07090E), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ongea Tena", color = Color(0xFF07090E), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        if (isSpeaking) {
                            Button(
                                onClick = onStopSpeaking,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F293D))
                            ) {
                                Text("Nyamazisha", color = NuviaTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
