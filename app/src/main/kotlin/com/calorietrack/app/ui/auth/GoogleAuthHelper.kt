package com.calorietrack.app.ui.auth

import android.accounts.AccountManager
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.calorietrack.app.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.launch

/**
 * Launches real Android Google authentication:
 * 1. Uses Google Credential Manager (ID Token flow) when google_web_client_id is configured.
 * 2. Uses Android's native Google Account Chooser (AccountManager) out-of-the-box on any Android
 *    device with Google accounts (no Cloud Console SHA-1 required), including native "Add account".
 * 3. Falls back cleanly to manual Google email entry only if the device lacks Google services.
 */
@Composable
fun rememberGoogleSignInLauncher(
    onSuccess: (email: String, displayName: String) -> Unit,
    onCancel: () -> Unit,
    onError: (String) -> Unit,
    onFallbackNeeded: () -> Unit
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val systemAccountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val email = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            if (!email.isNullOrBlank()) {
                onSuccess(email.trim(), "")
            } else {
                onFallbackNeeded()
            }
        } else {
            onCancel()
        }
    }

    fun launchSystemGoogleAccountPicker() {
        try {
            val intent = AccountManager.newChooseAccountIntent(
                null,
                null,
                arrayOf("com.google"),
                "Choose a Google account to continue to NutriTrack",
                null,
                null,
                null
            )
            systemAccountPickerLauncher.launch(intent)
        } catch (e: Exception) {
            onFallbackNeeded()
        }
    }

    return remember(context, credentialManager) {
        {
            val webClientId = try {
                context.getString(R.string.google_web_client_id).trim()
            } catch (_: Exception) {
                ""
            }

            val activity = context.findActivity()
            if (webClientId.isNotBlank() && activity != null) {
                scope.launch {
                    try {
                        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
                        val request = GetCredentialRequest.Builder()
                            .addCredentialOption(signInWithGoogleOption)
                            .build()

                        val response = credentialManager.getCredential(
                            request = request,
                            context = activity
                        )

                        val credential = response.credential
                        if (credential is CustomCredential &&
                            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                        ) {
                            try {
                                val googleIdCredential = GoogleIdTokenCredential.createFrom(credential.data)
                                onSuccess(
                                    googleIdCredential.id,
                                    googleIdCredential.displayName ?: ""
                                )
                            } catch (e: GoogleIdTokenParsingException) {
                                onError("Invalid Google credential response.")
                            }
                        } else {
                            launchSystemGoogleAccountPicker()
                        }
                    } catch (_: GetCredentialCancellationException) {
                        onCancel()
                    } catch (_: GetCredentialException) {
                        // Fall back to Android's native Google Account Chooser
                        launchSystemGoogleAccountPicker()
                    } catch (_: Exception) {
                        launchSystemGoogleAccountPicker()
                    }
                }
            } else {
                launchSystemGoogleAccountPicker()
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
