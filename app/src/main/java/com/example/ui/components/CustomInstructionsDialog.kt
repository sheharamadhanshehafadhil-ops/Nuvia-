package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.remote.engine.ResponseSpeedMode
import com.example.ui.theme.NuviaCardBg
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaSurface
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import com.example.ui.theme.NuviaViolet
import com.example.ui.theme.NuviaVioletGlow

@Composable
fun CustomInstructionsDialog(
    currentInstructions: String,
    currentSpeedMode: ResponseSpeedMode,
    onSave: (String, ResponseSpeedMode) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onDismiss: () -> Unit
) {
    var draftInstructions by remember(currentInstructions) { mutableStateOf(currentInstructions) }
    var draftSpeedMode by remember(currentSpeedMode) { mutableStateOf(currentSpeedMode) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = NuviaCardBg),
            border = BorderStroke(1.dp, NuviaCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Custom Instructions",
                            tint = NuviaVioletGlow,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Custom Instructions & Speed",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = NuviaTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = NuviaTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "RESPONSE SPEED & REASONING",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = NuviaTextMuted,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResponseSpeedMode.entries.forEach { mode ->
                        val selected = draftSpeedMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { draftSpeedMode = mode }
                                .testTag("speed_mode_${mode.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) NuviaViolet.copy(alpha = 0.22f) else NuviaSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) NuviaVioletGlow else NuviaCardBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) Color.White else NuviaTextSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = draftSpeedMode.description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = NuviaTextSecondary,
                        fontSize = 11.5.sp
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "HOW SHOULD NUVIA RESPOND TO YOU?",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = NuviaTextMuted,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = draftInstructions,
                    onValueChange = { draftInstructions = it },
                    placeholder = {
                        Text(
                            text = "e.g., Be direct, prefer East African business context, show clean Kotlin examples, avoid long intros...",
                            style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextMuted)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_instructions_input"),
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NuviaVioletGlow,
                        unfocusedBorderColor = NuviaCardBorder,
                        focusedContainerColor = NuviaSurface,
                        unfocusedContainerColor = NuviaSurface,
                        focusedTextColor = NuviaTextPrimary,
                        unfocusedTextColor = NuviaTextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenLanguagePicker()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NuviaCardBorder)
                    ) {
                        Text(
                            text = "Language",
                            color = NuviaTextPrimary,
                            fontSize = 12.5.sp
                        )
                    }

                    Button(
                        onClick = {
                            onSave(draftInstructions.trim(), draftSpeedMode)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("custom_instructions_save_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NuviaVioletGlow)
                    ) {
                        Text(
                            text = "Save Preferences",
                            color = Color(0xFF0C0D12),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }
    }
}
