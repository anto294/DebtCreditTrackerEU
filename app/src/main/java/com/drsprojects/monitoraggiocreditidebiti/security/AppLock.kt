package com.drsprojects.monitoraggiocreditidebiti.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object AppLock {

    /** Time spent outside the app without asking to unlock again (e.g. picking a file). */
    const val GRACE_MS = 30_000L

    fun shouldLock(enabled: Boolean, leftAtMs: Long?, nowMs: Long): Boolean =
        enabled && leftAtMs != null && nowMs - leftAtMs > GRACE_MS
}

class LockPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("sicurezza", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean("blocco", false)
        set(value) {
            prefs.edit().putBoolean("blocco", value).apply()
        }
}

/** Authentication with fingerprint, face or the device screen lock. */
object Authentication {

    private const val METHODS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    fun isAvailable(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(METHODS) == BiometricManager.BIOMETRIC_SUCCESS

    fun request(activity: FragmentActivity, title: String, onSuccess: () -> Unit) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
            },
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setAllowedAuthenticators(METHODS)
                .build(),
        )
    }
}
