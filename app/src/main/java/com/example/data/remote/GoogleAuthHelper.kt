package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaTextPrimary
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "GoogleAuthHelper"

object GoogleAuthHelper {

    fun findActivity(context: Context): Activity? {
        var current = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

    /**
     * Explicit interactive Google Sign-In flow via Jetpack Credential Manager.
     */
    suspend fun signInWithGoogleExplicit(
        activityContext: Context,
        serverClientId: String = activityContext.getString(R.string.default_web_client_id)
    ): Result<FirebaseUser> {
        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(serverClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val result = credentialManager.getCredential(activityContext, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                    ?: return Result.failure(IllegalStateException("Google authentication succeeded but no Firebase user was returned."))
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("Unsupported credential type received from Credential Manager."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Result.failure(Exception("Google sign-in was cancelled."))
        } catch (e: NoCredentialException) {
            Result.failure(Exception("No Google account available on this device."))
        } catch (e: Exception) {
            Log.e(TAG, "Google sign-in failed", e)
            Result.failure(e)
        }
    }

    /**
     * Silent auto sign-in for previously authorized accounts.
     */
    suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
        Firebase.auth.currentUser?.let { return it }
        val activity = findActivity(context) ?: return null
        return try {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(activity.getString(R.string.default_web_client_id))
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                Firebase.auth.signInWithCredential(firebaseCredential).await().user
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Silent Google auto sign-in skipped: ${e.message}")
            null
        }
    }

    /**
     * Signs out from Firebase Auth and clears Credential Manager state inside NonCancellable.
     */
    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                Firebase.auth.signOut()
            } catch (e: Exception) {
                Log.w(TAG, "Firebase signOut error: ${e.message}")
            }
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "CredentialManager clearCredentialState skipped: ${e.message}")
            }
        }
    }
}

@Composable
fun GoogleSignInButton(
    onSuccess: (email: String, displayName: String, photoUrl: String?, uid: String) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Continue with Google"
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = {
            if (isLoading) return@OutlinedButton
            val activity = GoogleAuthHelper.findActivity(context)
            if (activity == null) {
                onError("Unable to open Google Sign-In dialog from current context.")
                return@OutlinedButton
            }
            isLoading = true
            scope.launch {
                val res = GoogleAuthHelper.signInWithGoogleExplicit(activity)
                isLoading = false
                res.onSuccess { fbUser ->
                    val email = fbUser.email?.trim().orEmpty()
                    if (email.isBlank()) {
                        onError("Google account has no verified email address.")
                    } else {
                        onSuccess(
                            email,
                            fbUser.displayName ?: email.substringBefore("@"),
                            fbUser.photoUrl?.toString(),
                            fbUser.uid
                        )
                    }
                }.onFailure { err ->
                    onError(err.localizedMessage ?: "Google sign-in failed.")
                }
            }
        },
        enabled = !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("google_sign_in_button"),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NuviaCardBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color(0xFF141D33),
            contentColor = NuviaTextPrimary
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = NuviaTextPrimary
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else {
            Text(
                text = "G",
                color = Color(0xFFEA4335),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = if (isLoading) "Signing in with Google..." else label,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            color = NuviaTextPrimary
        )
    }
}
