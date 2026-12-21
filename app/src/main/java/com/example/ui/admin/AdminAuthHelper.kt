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
                AdminSignInResult.Error("Tipo de credencial de Google no compatible.")
            }
        } catch (e: GetCredentialCancellationException) {
            val detail = e.errorMessage?.toString().orEmpty().ifBlank { e.message.orEmpty() }
            Log.w(TAG, "Google Sign-In cancelled or dismissed: $detail", e)
            val looksLikeConfigError = detail.contains("developer", ignoreCase = true) ||
                detail.contains("reauth", ignoreCase = true) ||
                detail.contains("[16]", ignoreCase = true) ||
                detail.contains("[10]", ignoreCase = true) ||
                detail.contains("configuration", ignoreCase = true)
            if (looksLikeConfigError) {
                AdminSignInResult.Error(
                    "Google rechazó la firma de esta app ($detail). Registra la huella SHA-1 y SHA-256 de tu keystore de Android Studio / Play Console en Firebase Console."
                )
            } else {
                AdminSignInResult.Cancelled(detail.ifBlank { null })
            }
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credentials available: ${e.errorMessage}", e)
            AdminSignInResult.Error(
                "No se encontraron credenciales de Google disponibles. Verifica tu cuenta Google en el dispositivo y que la huella SHA-1 de esta compilación esté registrada en Firebase."
            )
        } catch (e: GetCredentialException) {
            val detail = e.errorMessage?.toString().orEmpty().ifBlank { e.localizedMessage.orEmpty() }
            Log.e(TAG, "Google Sign-In GetCredentialException (${e.type}): $detail", e)
            AdminSignInResult.Error(
                buildString {
                    append("No se pudo iniciar sesión con Google")
                    if (detail.isNotBlank()) append(" ($detail)")
                    append(". Si compilaste en Android Studio, registra tu huella SHA-1 y SHA-256 en Firebase Console.")
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Google Sign-In failed", e)
            AdminSignInResult.Error(
                e.localizedMessage ?: "No se pudo completar el inicio de sesión con Google."
            )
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
