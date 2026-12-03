package com.example.util

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Represents the permission state for microphone / voice sessions.
 */
sealed class MicPermissionState {
    object Granted : MicPermissionState()
    object NotGranted : MicPermissionState()
    object RationaleRequired : MicPermissionState()
    object PermanentlyDenied : MicPermissionState()
}

/**
 * Utility class for managing microphone (RECORD_AUDIO) access during voice-to-text sessions.
 */
class RequestPermissionHandler(private val context: Context) {

    companion object {
        const val TAG = "RequestPermissionHandler"
        const val PERMISSION_RECORD_AUDIO = Manifest.permission.RECORD_AUDIO

        /**
         * Checks whether RECORD_AUDIO permission is currently granted.
         */
        @JvmStatic
        fun isRecordAudioGranted(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                PERMISSION_RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        }

        /**
         * Checks if speech recognition service is available on the device.
         */
        @JvmStatic
        fun isSpeechRecognitionAvailable(context: Context): Boolean {
            return SpeechRecognizer.isRecognitionAvailable(context)
        }

        /**
         * Checks if permission rationale should be displayed for RECORD_AUDIO.
         */
        @JvmStatic
        fun shouldShowRationale(activity: Activity): Boolean {
            return ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                PERMISSION_RECORD_AUDIO
            )
        }

        /**
         * Directs the user to the app system settings page to manually grant the permission.
         */
        @JvmStatic
        fun openAppSettings(context: Context) {
            try {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to open app settings: ${e.message}")
            }
        }
    }

    /**
     * Checks whether the current context has the microphone permission.
     */
    fun hasPermission(): Boolean {
        return isRecordAudioGranted(context)
    }

    /**
     * Checks whether speech recognition services are active on this device.
     */
    fun isSpeechAvailable(): Boolean {
        return isSpeechRecognitionAvailable(context)
    }

    /**
     * Evaluates the detailed permission status (Granted, RationaleRequired, NotGranted, or PermanentlyDenied).
     */
    fun evaluateStatus(activity: Activity?): MicPermissionState {
        if (hasPermission()) return MicPermissionState.Granted
        if (activity != null && shouldShowRationale(activity)) {
            return MicPermissionState.RationaleRequired
        }
        return MicPermissionState.NotGranted
    }

    /**
     * Attempts to execute a voice-to-text session action if permission is already granted;
     * otherwise triggers the permission launcher.
     */
    fun checkAndRequest(
        launcher: ManagedActivityResultLauncher<String, Boolean>,
        onGranted: () -> Unit,
        onDenied: (() -> Unit)? = null
    ) {
        if (hasPermission()) {
            onGranted()
        } else {
            onDenied?.invoke()
            launcher.launch(PERMISSION_RECORD_AUDIO)
        }
    }

    /**
     * Helper to find the host Activity from Context.
     */
    fun findActivity(): Activity? {
        var currentContext: Context? = context
        while (currentContext is ContextWrapper) {
            if (currentContext is Activity) return currentContext
            currentContext = currentContext.baseContext
        }
        return null
    }
}

/**
 * State holder for Compose Voice-to-Text session permission management.
 */
@Stable
class VoiceSessionPermissionManager(
    val hasPermission: Boolean,
    val isSpeechAvailable: Boolean,
    val permissionState: MicPermissionState,
    val showRationaleDialog: Boolean,
    val requestPermission: () -> Unit,
    val onRationaleConfirmed: () -> Unit,
    val onRationaleDismissed: () -> Unit,
    val openSettings: () -> Unit
)

/**
 * Composable remember function to create and remember a [RequestPermissionHandler]
 * and managed activity result launcher for voice-to-text sessions.
 */
@Composable
fun rememberRequestPermissionHandler(
    onPermissionGranted: () -> Unit = {},
    onPermissionDenied: () -> Unit = {}
): VoiceSessionPermissionManager {
    val context = LocalContext.current
    val handler = remember(context) { RequestPermissionHandler(context) }
    val activity = remember(context) { handler.findActivity() }

    var hasPermission by remember {
        mutableStateOf(handler.hasPermission())
    }
    var showRationaleDialog by remember { mutableStateOf(false) }
    var permissionState by remember {
        mutableStateOf(handler.evaluateStatus(activity))
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
        if (isGranted) {
            permissionState = MicPermissionState.Granted
            showRationaleDialog = false
            onPermissionGranted()
        } else {
            val shouldShow = activity?.let { RequestPermissionHandler.shouldShowRationale(it) } ?: false
            permissionState = if (!shouldShow) {
                MicPermissionState.PermanentlyDenied
            } else {
                MicPermissionState.NotGranted
            }
            onPermissionDenied()
        }
    }

    val isSpeechAvailable = remember(context) {
        handler.isSpeechAvailable()
    }

    return remember(hasPermission, isSpeechAvailable, permissionState, showRationaleDialog) {
        VoiceSessionPermissionManager(
            hasPermission = hasPermission,
            isSpeechAvailable = isSpeechAvailable,
            permissionState = permissionState,
            showRationaleDialog = showRationaleDialog,
            requestPermission = {
                if (handler.hasPermission()) {
                    hasPermission = true
                    permissionState = MicPermissionState.Granted
                    onPermissionGranted()
                } else {
                    if (activity != null && RequestPermissionHandler.shouldShowRationale(activity)) {
                        permissionState = MicPermissionState.RationaleRequired
                        showRationaleDialog = true
                    } else {
                        launcher.launch(RequestPermissionHandler.PERMISSION_RECORD_AUDIO)
                    }
                }
            },
            onRationaleConfirmed = {
                showRationaleDialog = false
                launcher.launch(RequestPermissionHandler.PERMISSION_RECORD_AUDIO)
            },
            onRationaleDismissed = {
                showRationaleDialog = false
                onPermissionDenied()
            },
            openSettings = {
                RequestPermissionHandler.openAppSettings(context)
            }
        )
    }
}
