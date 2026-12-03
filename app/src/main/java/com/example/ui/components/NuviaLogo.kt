package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaPurple
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary

@Composable
fun NuviaLogoSymbol(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size / 3.5f))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF131B2E), Color(0xFF1E1033))
                )
            )
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(NuviaCyan.copy(alpha = 0.6f), NuviaPurple.copy(alpha = 0.6f))),
                RoundedCornerShape(size / 3.5f)
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_nuvia_logo),
            contentDescription = "Nuvia AI Symbol",
            modifier = Modifier.size(size * 0.85f),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun NuviaLogoHeader(
    modifier: Modifier = Modifier,
    showTagline: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NuviaLogoSymbol(size = 38.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "NUVIA",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = NuviaTextPrimary
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(NuviaCyan.copy(alpha = 0.2f), NuviaPurple.copy(alpha = 0.2f))
                            )
                        )
                        .border(
                            0.75.dp,
                            NuviaCyan.copy(alpha = 0.5f),
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                ) {
                    Text(
                        text = "AI",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaCyan,
                            letterSpacing = 0.5.sp
                        )
                    )
                }
            }
            if (showTagline) {
                Text(
                    text = "Intelligence. Simplified.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = NuviaTextMuted,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.5.sp
                    )
                )
            }
        }
    }
}
