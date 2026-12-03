package com.example.ui.components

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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaPurple
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary

@Composable
fun AttachmentOptionsDialog(
    onDismiss: () -> Unit,
    onPickImage: () -> Unit,
    onPickDocument: () -> Unit,
    onUseVoice: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1424)),
            border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Attach & Analyze",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextPrimary
                        )
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = NuviaTextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AttachmentOptionItem(
                    icon = Icons.Default.Image,
                    title = "Photo / Image Analysis",
                    description = "Analyze objects, read text, explain diagrams with Vision AI",
                    accentColor = NuviaCyan,
                    onClick = {
                        onDismiss()
                        onPickImage()
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                AttachmentOptionItem(
                    icon = Icons.Default.Description,
                    title = "PDF / Document Intelligence",
                    description = "Extract summaries, study notes, or Q&A from documents",
                    accentColor = NuviaPurple,
                    onClick = {
                        onDismiss()
                        onPickDocument()
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                AttachmentOptionItem(
                    icon = Icons.Default.Mic,
                    title = "Voice Speech-to-Text",
                    description = "Dictate prompts in English or Swahili",
                    accentColor = Color(0xFF10B981),
                    onClick = {
                        onDismiss()
                        onUseVoice()
                    }
                )
            }
        }
    }
}

@Composable
private fun AttachmentOptionItem(
    icon: ImageVector,
    title: String,
    description: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF151C30))
            .border(1.dp, NuviaCardBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.15f))
                .border(1.dp, accentColor.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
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
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = NuviaTextSecondary,
                    fontSize = 11.sp
                )
            )
        }
    }
}
