package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.GoogleSignInButton
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaGold
import com.example.ui.theme.NuviaPurple
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary

@Composable
fun EmailAuthDialog(
    isOpen: Boolean,
    currentEmail: String?,
    onDismiss: () -> Unit,
    onLogin: (email: String, name: String, code: String?) -> Unit,
    onGoogleSuccess: ((email: String, displayName: String, photoUrl: String?, firebaseUid: String) -> Unit)? = null,
    onGoogleError: ((String) -> Unit)? = null
) {
    if (!isOpen) return

    var emailInput by remember { mutableStateOf(currentEmail?.takeIf { it != "user@nuvia.ai" && it != "guest@nuvia.ai" } ?: "") }
    var nameInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    val isValidEmail = remember(emailInput) {
        val trimmed = emailInput.trim()
        trimmed.isNotEmpty() && android.util.Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0D1424),
        modifier = Modifier.fillMaxWidth(0.95f),
        shape = RoundedCornerShape(22.dp),
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(NuviaCyan.copy(alpha = 0.2f), NuviaPurple.copy(alpha = 0.2f))
                            )
                        )
                        .border(1.2.dp, NuviaCyan.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        tint = NuviaCyan,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Ingia kwa Barua Pepe (Email)",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = NuviaTextPrimary,
                        fontSize = 17.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Tumia Google au barua pepe yoyote kufungua akaunti yako",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = NuviaTextSecondary,
                        fontSize = 11.5.sp
                    ),
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onGoogleSuccess != null) {
                    GoogleSignInButton(
                        onSuccess = { email, displayName, photoUrl, uid ->
                            onGoogleSuccess(email, displayName, photoUrl, uid)
                            onDismiss()
                        },
                        onError = { err ->
                            errorMessage = err
                            onGoogleError?.invoke(err)
                        },
                        label = "Ingia moja kwa moja na Google"
                    )
                }

                // Quick Google Email Suggestion / Helper
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (emailInput.isBlank()) {
                                emailInput = "user@gmail.com"
                            }
                        },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141D33)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E2D4D))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEA4335).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "G",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFEA4335),
                                fontSize = 13.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Inasaidia Google / Gmail & Barua Pepe Zote",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = NuviaTextPrimary,
                                    fontSize = 11.sp
                                )
                            )
                            Text(
                                text = "@gmail.com, @yahoo.com, @outlook.com, nk.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = NuviaTextMuted,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }
                }

                // Email Input Field
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = {
                        emailInput = it
                        errorMessage = null
                    },
                    label = { Text("Barua Pepe (Email Address)*", fontSize = 12.sp) },
                    placeholder = { Text("mfano: jina@gmail.com", color = NuviaTextMuted, fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.AlternateEmail,
                            contentDescription = null,
                            tint = if (isValidEmail) Color(0xFF10B981) else NuviaCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (emailInput.isNotEmpty()) {
                            IconButton(
                                onClick = { emailInput = "" },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = NuviaTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    isError = errorMessage != null || (emailInput.isNotBlank() && !isValidEmail),
                    supportingText = {
                        if (errorMessage != null) {
                            Text(text = errorMessage!!, color = Color(0xFFEF4444), fontSize = 11.sp)
                        } else if (emailInput.isNotBlank() && !isValidEmail) {
                            Text(text = "Tafadhali weka muundo sahihi wa email (e.g. name@gmail.com)", color = Color(0xFFF59E0B), fontSize = 10.5.sp)
                        } else if (isValidEmail) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Barua pepe iko sahihi", color = Color(0xFF10B981), fontSize = 10.5.sp)
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = NuviaTextPrimary,
                        unfocusedTextColor = NuviaTextPrimary,
                        focusedBorderColor = NuviaCyan,
                        unfocusedBorderColor = NuviaCardBorder,
                        focusedContainerColor = Color(0xFF080D1A),
                        unfocusedContainerColor = Color(0xFF080D1A)
                    )
                )

                // Name Input Field (Optional)
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Jina Lako (Hiari / Optional)", fontSize = 12.sp) },
                    placeholder = { Text("mfano: Alex Johnson", color = NuviaTextMuted, fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = NuviaPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = NuviaTextPrimary,
                        unfocusedTextColor = NuviaTextPrimary,
                        focusedBorderColor = NuviaPurple,
                        unfocusedBorderColor = NuviaCardBorder,
                        focusedContainerColor = Color(0xFF080D1A),
                        unfocusedContainerColor = Color(0xFF080D1A)
                    )
                )

                // Privacy Badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF091424))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Akaunti na mazungumzo yako yanalindwa kwa faragha kamili.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = NuviaTextSecondary,
                            fontSize = 10.sp
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanEmail = emailInput.trim()
                    if (cleanEmail.isBlank()) {
                        errorMessage = "Tafadhali weka barua pepe yako."
                    } else if (!isValidEmail) {
                        errorMessage = "Muundo wa email si sahihi. Mfano: alex@gmail.com"
                    } else {
                        onLogin(cleanEmail, nameInput.trim(), null)
                        onDismiss()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .background(
                            Brush.horizontalGradient(listOf(NuviaCyan, NuviaPurple))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Ingia na Hifadhi Akaunti",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 13.5.sp
                        )
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Ghairi / Cancel",
                    color = NuviaTextMuted,
                    fontSize = 12.sp
                )
            }
        }
    )
}
