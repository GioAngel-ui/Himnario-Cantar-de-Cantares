package com.example.ui.admin

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed class AdminSignInResult {
    data class Success(val user: FirebaseUser) : AdminSignInResult()
    data class Cancelled(val reason: String? = null) : AdminSignInResult()
    data class Error(val message: String) : AdminSignInResult()
}

object AdminAuthHelper {
    private const val TAG = "AdminAuth"

    suspend fun signInWithGoogle(context: Context): AdminSignInResult {
        val activity = context.findActivity()
            ?: return AdminSignInResult.Error("No se encontró una actividad activa para iniciar sesión.")

        return try {
            val webClientId = context.getString(R.string.default_web_client_id)
            val option = GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()

            val credentialManager = CredentialManager.create(activity)
            val response = credentialManager.getCredential(activity, request)
            val credential = response.credential

            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleToken = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleToken.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
                val user = authResult.user
                    ?: return AdminSignInResult.Error("No se pudo obtener la sesión de Firebase.")
                AdminSignInResult.Success(user)
            } else {
                signInWithGoogleWeb(activity)
            }
        } catch (e: GetCredentialCancellationException) {
            val detail = e.errorMessage?.toString().orEmpty().ifBlank { e.message.orEmpty() }
            Log.w(TAG, "Google Sign-In cancelled or rejected by Play Services: $detail", e)
            val looksLikePlayServicesOrConfigError = detail.contains("developer", ignoreCase = true) ||
                detail.contains("reauth", ignoreCase = true) ||
                detail.contains("[16]", ignoreCase = true) ||
                detail.contains("[10]", ignoreCase = true) ||
                detail.contains("configuration", ignoreCase = true) ||
                detail.contains("unreachable", ignoreCase = true)
            if (looksLikePlayServicesOrConfigError) {
                // Respaldo automático con Google OAuth seguro de Firebase vía Chrome Custom Tabs
                signInWithGoogleWeb(activity)
            } else {
                AdminSignInResult.Cancelled(detail.ifBlank { null })
            }
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No CredentialManager Google credentials available, falling back to Firebase web OAuth", e)
            signInWithGoogleWeb(activity)
        } catch (e: GetCredentialException) {
            Log.w(TAG, "GetCredentialException (${e.type}), falling back to Firebase web OAuth", e)
            signInWithGoogleWeb(activity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Google Sign-In failed", e)
            AdminSignInResult.Error(
                e.localizedMessage ?: "No se pudo completar el inicio de sesión con Google."
            )
        }
    }

    /**
     * Inicio de sesión oficial de Firebase Auth con Google mediante navegador seguro (Chrome Custom Tabs).
     * Funciona sin depender del caché de Google Play Services ni del error [16] Account reauth failed.
     */
    suspend fun signInWithGoogleWeb(context: Context): AdminSignInResult {
        val activity = context.findActivity()
            ?: return AdminSignInResult.Error("No se encontró una actividad activa para iniciar sesión.")

        return try {
            val pending = Firebase.auth.pendingAuthResult
            val authResult = if (pending != null) {
                pending.await()
            } else {
                val provider = OAuthProvider.newBuilder("google.com")
                    .addCustomParameter("prompt", "select_account")
                    .build()
                Firebase.auth.startActivityForSignInWithProvider(activity, provider).await()
            }
            val user = authResult.user
                ?: return AdminSignInResult.Error("No se pudo obtener la sesión de Firebase.")
            AdminSignInResult.Success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val detail = e.localizedMessage.orEmpty()
            Log.w(TAG, "Firebase web Google Sign-In failed: $detail", e)
            if (detail.contains("canceled", ignoreCase = true) ||
                detail.contains("cancelled", ignoreCase = true) ||
                detail.contains("cancel", ignoreCase = true)
            ) {
                AdminSignInResult.Cancelled(detail)
            } else {
                AdminSignInResult.Error(
                    detail.ifBlank { "No se pudo completar el inicio de sesión con Google." }
                )
            }
        }
    }

    suspend fun recoverPendingWebSignIn(): FirebaseUser? {
        return try {
            Firebase.auth.pendingAuthResult?.await()?.user
        } catch (_: Exception) {
            null
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
            runCatching { Firebase.auth.signOut() }
        }
    }
}
