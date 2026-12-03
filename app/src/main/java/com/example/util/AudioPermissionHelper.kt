package com.example.util

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.speech.SpeechRecognizer
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaPurple
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary

/**
 * Utility class and Composable helpers for checking and requesting
 * RECORD_AUDIO permissions in preparation for Voice-to-Text (STT) functionality.
 */
object AudioPermissionHelper {

    const val RECORD_AUDIO_PERMISSION = Manifest.permission.RECORD_AUDIO

    /**
     * Checks whether the application currently has RECORD_AUDIO permission.
     */
    fun hasRecordAudioPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            RECORD_AUDIO_PERMISSION
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Checks whether speech recognition services are available on the device.
     */
    fun isSpeechRecognitionAvailable(context: Context): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    /**
     * Checks if the app should show UI with rationale before requesting permission.
     */
    fun shouldShowRationale(activity: Activity): Boolean {
        return ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            RECORD_AUDIO_PERMISSION
        )
    }

    /**
     * Opens system application settings screen so user can manually enable microphone permission.
     */
    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /**
     * Check-and-execute logic helper:
     * - If already granted, runs [onGranted] immediately.
     * - If not granted, requests permission via [launcher].
     */
    fun checkAndRequest(
        context: Context,
        launcher: ManagedActivityResultLauncher<String, Boolean>,
        onGranted: () -> Unit,
        onPermissionNeeded: (() -> Unit)? = null
    ) {
        if (hasRecordAudioPermission(context)) {
            onGranted()
        } else {
            onPermissionNeeded?.invoke()
            launcher.launch(RECORD_AUDIO_PERMISSION)
        }
    }
}

/**
 * State holder for Audio Permission request flow in Jetpack Compose.
 */
class AudioPermissionState(
    val hasPermission: Boolean,
    val isSpeechAvailable: Boolean,
    val requestPermission: () -> Unit,
    val openSettings: () -> Unit
)

/**
 * Remembers and provisions an [AudioPermissionState] with activity result launcher
 * and callbacks for permission granted / denied / rationale.
 */
@Composable
fun rememberAudioPermissionState(
    onPermissionGranted: () -> Unit = {},
    onPermissionDenied: () -> Unit = {}
): AudioPermissionState {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(AudioPermissionHelper.hasRecordAudioPermission(context))
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
        if (isGranted) {
            onPermissionGranted()
        } else {
            onPermissionDenied()
        }
    }

    val isSpeechAvailable = remember(context) {
        AudioPermissionHelper.isSpeechRecognitionAvailable(context)
    }

    return remember(hasPermission, isSpeechAvailable) {
        AudioPermissionState(
            hasPermission = hasPermission,
            isSpeechAvailable = isSpeechAvailable,
            requestPermission = {
                if (AudioPermissionHelper.hasRecordAudioPermission(context)) {
                    hasPermission = true
                    onPermissionGranted()
                } else {
                    launcher.launch(AudioPermissionHelper.RECORD_AUDIO_PERMISSION)
                }
            },
            openSettings = {
                AudioPermissionHelper.openAppSettings(context)
            }
        )
    }
}

/**
 * Warm, peaceful permission rationale dialog in NUVIA theme.
 * Explains clearly why microphone access is needed and assures privacy.
 */
@Composable
fun AudioPermissionRationaleDialog(
    onDismiss: () -> Unit,
    onConfirmRequest: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    isPermanentlyDenied: Boolean = false
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0C101E)),
            border = BorderStroke(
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
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(NuviaCyan.copy(alpha = 0.2f), NuviaPurple.copy(alpha = 0.2f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPermanentlyDenied) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = null,
                        tint = NuviaCyan,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Microphone Access for Voice",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = NuviaTextPrimary
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (isPermanentlyDenied) {
                        "Microphone permission is currently disabled. Please enable it in App Settings to speak to NUVIA AI."
                    } else {
                        "NUVIA AI uses your microphone to transcribe your voice into text in real-time. Your voice is processed privately and securely."
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = NuviaTextSecondary,
                        lineHeight = 20.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Privacy assurance pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0F172A).copy(alpha = 0.7f))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Private & secure on-device speech input",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = NuviaTextMuted,
                            fontSize = 11.5.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel", color = NuviaTextSecondary)
                    }

                    Button(
                        onClick = {
                            if (isPermanentlyDenied && onOpenSettings != null) {
                                onOpenSettings()
                            } else {
                                onConfirmRequest()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NuviaCyan)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isPermanentlyDenied) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = Color(0xFF07090E),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Settings", color = Color(0xFF07090E), fontWeight = FontWeight.Bold)
                            } else {
                                Text("Allow", color = Color(0xFF07090E), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
