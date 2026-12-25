package com.example.engine

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private const val AUTH_TAG = "AfrinovaAuth"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Pure helper converting Persian/Arabic digits, stripping spaces/dashes,
 * and normalizing Iranian mobile numbers (09..., 9..., 00989..., +989...)
 * into strict E.164 format (+989xxxxxxxxx). Returns null if invalid.
 */
object IranPhoneUtils {

    private val IRAN_E164_REGEX = Regex("^\\+989[0-9]{9}$")

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '\u06F0'..'\u06F9' -> sb.append((ch - '\u06F0' + '0'.code).toChar())
                in '\u0660'..'\u0669' -> sb.append((ch - '\u0660' + '0'.code).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeToE164(raw: String): String? {
        val cleaned = toEnglishDigits(raw)
            .replace(" ", "")
            .replace("-", "")
            .replace("(", "")
            .replace(")", "")
            .trim()
        if (cleaned.isEmpty()) return null

        val candidate = when {
            cleaned.startsWith("+98") -> cleaned
            cleaned.startsWith("0098") -> "+" + cleaned.drop(2)
            cleaned.startsWith("98") && cleaned.length == 12 -> "+$cleaned"
            cleaned.startsWith("09") && cleaned.length == 11 -> "+98" + cleaned.drop(1)
            cleaned.startsWith("9") && cleaned.length == 10 -> "+98$cleaned"
            else -> cleaned
        }
        return if (IRAN_E164_REGEX.matches(candidate)) candidate else null
    }
}

object AfrinovaAuthHelper {

    fun launchGoogleSignIn(
        context: Context,
        scope: CoroutineScope,
        onSuccess: () -> Unit,
        onCancelled: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val activity = context.findActivity() ?: run {
            onError(context.getString(R.string.auth_msg_config_missing))
            return
        }
        val clientId = try {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) context.getString(resId) else null
        } catch (_: Exception) {
            null
        }
        if (clientId.isNullOrBlank()) {
            onError(context.getString(R.string.auth_msg_config_missing))
            return
        }
        val credentialManager = CredentialManager.create(context)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

        scope.launch {
            try {
                val credential = credentialManager.getCredential(activity, request).credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onSuccess()
                } else {
                    onError(context.getString(R.string.auth_msg_config_missing))
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(AUTH_TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
                onCancelled()
            } catch (e: NoCredentialException) {
                Log.w(AUTH_TAG, "No Google account available on device: ${e.message}", e)
                onError(context.getString(R.string.auth_msg_config_missing))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AUTH_TAG, "Google Sign-In failed", e)
                onError(e.localizedMessage ?: context.getString(R.string.auth_msg_config_missing))
            }
        }
    }

    fun startIranPhoneVerification(
        context: Context,
        phoneE164: String,
        resendToken: PhoneAuthProvider.ForceResendingToken?,
        onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
        onAutoVerified: () -> Unit,
        onError: (message: String, isUnavailable: Boolean) -> Unit,
    ) {
        val activity = context.findActivity() ?: run {
            onError(context.getString(R.string.auth_msg_phone_unavailable), true)
            return
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                Firebase.auth.signInWithCredential(credential)
                    .addOnSuccessListener { onAutoVerified() }
                    .addOnFailureListener { e ->
                        onError(e.localizedMessage.orEmpty(), false)
                    }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.w(AUTH_TAG, "Phone verification failed: ${e.message}", e)
                val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
                val msg = e.message.orEmpty()
                val unavailable = code.contains("OPERATION_NOT_ALLOWED") ||
                    code.contains("MISSING_CLIENT_IDENTIFIER") ||
                    code.contains("APP_NOT_AUTHORIZED") ||
                    msg.contains("BILLING_NOT_ENABLED", ignoreCase = true) ||
                    msg.contains("not enabled", ignoreCase = true) ||
                    msg.contains("SMS unable to be sent", ignoreCase = true)
                onError(
                    if (unavailable) {
                        context.getString(R.string.auth_msg_phone_unavailable)
                    } else {
                        context.getString(R.string.auth_msg_error_generic, msg.ifBlank { code })
                    },
                    unavailable,
                )
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken,
            ) {
                onCodeSent(verificationId, token)
            }
        }

        val optionsBuilder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(phoneE164)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resendToken != null) {
            optionsBuilder.setForceResendingToken(resendToken)
        }
        try {
            PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "verifyPhoneNumber threw", e)
            onError(context.getString(R.string.auth_msg_phone_unavailable), true)
        }
    }

    fun verifySmsOtp(
        context: Context,
        verificationId: String,
        otpCode: String,
        scope: CoroutineScope,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val cleanCode = IranPhoneUtils.toEnglishDigits(otpCode).filter { it.isDigit() }
        if (cleanCode.length != 6) {
            onError(context.getString(R.string.auth_msg_invalid_otp))
            return
        }
        scope.launch {
            try {
                val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
                Firebase.auth.signInWithCredential(credential).await()
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "OTP verification failed: ${e.message}", e)
                onError(
                    context.getString(
                        R.string.auth_msg_error_generic,
                        e.localizedMessage ?: "OTP",
                    ),
                )
            }
        }
    }

    fun signOut(
        context: Context,
        scope: CoroutineScope,
        onComplete: () -> Unit,
    ) {
        val credentialManager = CredentialManager.create(context)
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(AUTH_TAG, "clearCredentialState failed: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onComplete()
                }
            }
        }
    }
}
