package com.jimmyjim.ironsync.ui.components

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.jimmyjim.ironsync.BuildConfig
import com.jimmyjim.ironsync.ui.viewmodel.MainViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Triggers native Google Credential Manager sign-in when configured, falling back
 * to Supabase browser OAuth if no native credential is available or configured.
 */
fun launchGoogleSignIn(
    context: Context,
    scope: CoroutineScope,
    viewModel: MainViewModel
) {
    if (!viewModel.isSupabaseConfigured) {
        viewModel.setAuthError("Add SUPABASE_URL & SUPABASE_ANON_KEY to local.properties first.")
        return
    }
    if (!viewModel.isGoogleNativeConfigured) {
        viewModel.signInWithGoogleOAuth()
        return
    }
    scope.launch {
        try {
            val manager = CredentialManager.create(context)
            val option = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                .setAutoSelectEnabled(false)
                .build()
            val req = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val result = manager.getCredential(context = context, request = req)
            val googleCred = GoogleIdTokenCredential.createFrom(result.credential.data)
            viewModel.signInWithGoogleIdToken(
                googleIdToken = googleCred.idToken,
                displayNameHint = googleCred.displayName
            )
        } catch (_: GetCredentialCancellationException) {
            viewModel.setAuthError("Google Sign-In cancelled")
        } catch (_: NoCredentialException) {
            viewModel.signInWithGoogleOAuth()
        } catch (_: GetCredentialException) {
            // Fall back to browser OAuth if native Credential Manager fails (e.g. SHA-1 mismatch)
            viewModel.signInWithGoogleOAuth()
        } catch (e: Exception) {
            viewModel.setAuthError(e.message ?: "Google Sign-In failed")
        }
    }
}
