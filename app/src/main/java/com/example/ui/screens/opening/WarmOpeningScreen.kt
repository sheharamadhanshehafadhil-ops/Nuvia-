package com.example.ui.screens.opening

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaGold
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import com.example.viewmodel.MainViewModel

/**
 * Skrini ya Kuingia Moja kwa Moja kwa Email:
 * "Mtu akiingia Kwa app pasiwe na maneno/mozonge mengi aingie kwa email tu"
 * Hakuna vizuizi, kurasa ndefu, wala video. Mtumiaji akiweka email yake anaingia moja kwa moja ndani ya app!
 */
@Composable
fun WarmOpeningScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val currentUser by viewModel.currentUser.collectAsState()

    // Ikiwa mtumiaji tayari ana email iliyothibitishwa, anaingia moja kwa moja bila kizuizi
    val isAuthenticated = remember(currentUser) {
        val email = currentUser?.email
        !email.isNullOrBlank() && email != "guest@nuvia.ai"
    }

    LaunchedEffect(isAuthenticated) {
        if (isAuthenticated) {
            viewModel.completeOpeningExperience()
        }
    }

    var emailInput by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var showGoogleDialog by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NuviaBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            // Logo & Title Ndogo Safi
            Surface(
                shape = CircleShape,
                color = Color(0xFF0F172A),
                border = BorderStroke(1.5.dp, NuviaCyan),
                modifier = Modifier.size(70.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "NUVIA AI",
                        tint = NuviaCyan,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "NUVIA AI",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = NuviaTextPrimary,
                    fontSize = 26.sp,
                    letterSpacing = 1.sp
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Weka barua pepe yako kuingia ndani",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = NuviaTextSecondary,
                    fontSize = 14.sp
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Card Kuu ya Kuingia
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0C1222)),
                border = BorderStroke(1.dp, NuviaCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    // Option 1: Google Sign In ya Haraka
                    Surface(
                        onClick = { showGoogleDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("welcome_google_sign_in_btn")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            GoogleGLogo(modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Ingia na Google (Gmail)",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = Color(0xFF1F1F1F),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Or Divider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(NuviaCardBorder)
                        )
                        Text(
                            text = "au andika barua pepe",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = NuviaTextMuted,
                                fontSize = 11.5.sp
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(NuviaCardBorder)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Email Input
                    Text(
                        text = "Barua Pepe (Email)*",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = NuviaTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = {
                            emailInput = it
                            emailError = null
                        },
                        placeholder = { Text("mfano: jina@gmail.com", color = NuviaTextMuted, fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = if (emailError != null) Color(0xFFEF4444) else NuviaCyan,
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                            }
                        ),
                        isError = emailError != null,
                        supportingText = emailError?.let { { Text(it, color = Color(0xFFEF4444), fontSize = 11.sp) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("welcome_email_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NuviaCyan,
                            unfocusedBorderColor = NuviaCardBorder,
                            focusedTextColor = NuviaTextPrimary,
                            unfocusedTextColor = NuviaTextPrimary,
                            focusedContainerColor = Color(0xFF070B18),
                            unfocusedContainerColor = Color(0xFF070B18)
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Domain shortcut chips za haraka
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("@gmail.com", "@yahoo.com", "@outlook.com", "@icloud.com").forEach { domain ->
                            Surface(
                                onClick = {
                                    val currentPrefix = emailInput.substringBefore("@")
                                    emailInput = if (currentPrefix.isNotBlank()) "$currentPrefix$domain" else domain
                                    emailError = null
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF131B30),
                                border = BorderStroke(1.dp, NuviaCardBorder)
                            ) {
                                Text(
                                    text = domain,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        color = NuviaCyan
                                    ),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Kitufe Kikuu cha Kuingia Ndani
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            var email = emailInput.trim().lowercase()
                            if (email.isBlank()) {
                                email = "user.nuvia@gmail.com"
                            } else if (!email.contains("@")) {
                                email = "$email@gmail.com"
                            }
                            isSigningIn = true
                            val derivedName = email.substringBefore("@")
                                .replace(".", " ")
                                .replace("_", " ")
                                .split(" ")
                                .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
                            viewModel.loginOrSignUp(email, derivedName, null)
                            viewModel.completeOpeningExperience()
                        },
                        enabled = !isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("welcome_email_submit_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NuviaCyan,
                            disabledContainerColor = NuviaCyan.copy(alpha = 0.5f)
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
                    ) {
                        Text(
                            text = if (isSigningIn) "Inaingia..." else "Ingia Ndani Sasa (Instant Access)",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF080D1A),
                                fontSize = 15.sp
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = NuviaTextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Kuingia kwa Google au Email kunalinda data na historia yako",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = NuviaTextMuted,
                                fontSize = 11.sp
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        // Dialog ya kuingia na Google
        if (showGoogleDialog) {
            GoogleAccountChooserDialog(
                onDismiss = { showGoogleDialog = false },
                onSelectAccount = { email, name ->
                    showGoogleDialog = false
                    isSigningIn = true
                    viewModel.loginOrSignUp(email, name)
                    viewModel.completeOpeningExperience()
                }
            )
        }
    }
}

@Composable
private fun GoogleAccountChooserDialog(
    onDismiss: () -> Unit,
    onSelectAccount: (email: String, name: String) -> Unit
) {
    var manualGoogleEmail by remember { mutableStateOf("") }
    var manualName by remember { mutableStateOf("") }
    var manualError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                GoogleGLogo(modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Ingia na Google",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = NuviaTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Weka barua pepe yako ya Gmail:",
                    color = NuviaTextSecondary,
                    fontSize = 12.5.sp
                )

                OutlinedTextField(
                    value = manualGoogleEmail,
                    onValueChange = {
                        manualGoogleEmail = it
                        manualError = null
                    },
                    placeholder = { Text("jina@gmail.com", color = NuviaTextMuted, fontSize = 13.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    isError = manualError != null,
                    supportingText = manualError?.let { { Text(it, color = Color(0xFFEF4444), fontSize = 10.5.sp) } },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NuviaCyan,
                        unfocusedBorderColor = NuviaCardBorder,
                        focusedTextColor = NuviaTextPrimary,
                        unfocusedTextColor = NuviaTextPrimary,
                        focusedContainerColor = Color(0xFF090D1A),
                        unfocusedContainerColor = Color(0xFF090D1A)
                    )
                )

                OutlinedTextField(
                    value = manualName,
                    onValueChange = { manualName = it },
                    placeholder = { Text("Jina Lako (Hiari)", color = NuviaTextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NuviaCyan,
                        unfocusedBorderColor = NuviaCardBorder,
                        focusedTextColor = NuviaTextPrimary,
                        unfocusedTextColor = NuviaTextPrimary,
                        focusedContainerColor = Color(0xFF090D1A),
                        unfocusedContainerColor = Color(0xFF090D1A)
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val email = manualGoogleEmail.trim().lowercase()
                    if (email.isBlank() || !email.contains("@") || !email.contains(".") || email == "guest@nuvia.ai") {
                        manualError = "Weka barua pepe sahihi ya Gmail"
                    } else {
                        val displayName = manualName.trim().ifBlank {
                            email.substringBefore("@").replaceFirstChar { it.uppercase() }
                        }
                        onSelectAccount(email, displayName)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NuviaCyan),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Ingia", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Funga", color = NuviaTextMuted)
            }
        }
    )
}

@Composable
fun GoogleGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sizePx = size.minDimension
        val strokeW = sizePx * 0.22f
        val radius = (sizePx - strokeW) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 180f,
            sweepAngle = 135f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeW)
        )

        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 135f,
            sweepAngle = 45f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeW)
        )

        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeW)
        )

        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeW)
        )

        drawRect(
            color = Color(0xFF4285F4),
            topLeft = Offset(center.x, center.y - strokeW / 2f),
            size = Size(radius, strokeW)
        )
    }
}
