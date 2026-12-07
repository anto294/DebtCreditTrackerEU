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

    /** What the lock screen does with the result of [BiometricManager.canAuthenticate]. */
    enum class Availability {
        READY,

        /** No screen lock or no hardware: the user cannot authenticate, so the app must not lock them out. */
        NOT_SET_UP,

        /** A state that can pass (hardware busy, update pending): the app stays locked and the user retries. */
        TEMPORARILY_UNAVAILABLE,
    }

    fun availability(canAuthenticateResult: Int): Availability = when (canAuthenticateResult) {
        BiometricManager.BIOMETRIC_SUCCESS -> Availability.READY
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED,
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
        BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED,
        -> Availability.NOT_SET_UP
        else -> Availability.TEMPORARILY_UNAVAILABLE
    }
}

class LockPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("security", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean("app_lock", false)
        set(value) {
            prefs.edit().putBoolean("app_lock", value).apply()
        }
}

/** Authentication with fingerprint, face or the device screen lock. */
object Authentication {

    private const val METHODS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    fun status(context: Context): AppLock.Availability =
        AppLock.availability(BiometricManager.from(context).canAuthenticate(METHODS))

    fun isAvailable(context: Context): Boolean = status(context) == AppLock.Availability.READY

    /** Errors that only mean the user closed the prompt: nothing to tell. */
    internal fun isDismissal(errorCode: Int): Boolean = errorCode in setOf(
        BiometricPrompt.ERROR_USER_CANCELED,
        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
        BiometricPrompt.ERROR_CANCELED,
    )

    /** [onError] gets the message of the system for the failures that matter (e.g. too many attempts). */
    fun request(
        activity: FragmentActivity,
        title: String,
        onError: (CharSequence) -> Unit = {},
        onSuccess: () -> Unit,
    ) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (!isDismissal(errorCode)) onError(errString)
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
