package com.drsprojects.monitoraggiocreditidebiti.sicurezza

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object Blocco {

    /** Tempo fuori dall'app senza richiedere di nuovo lo sblocco (es. scelta di un file). */
    const val GRAZIA_MS = 30_000L

    fun deveBloccare(attivo: Boolean, uscitaMs: Long?, oraMs: Long): Boolean =
        attivo && uscitaMs != null && oraMs - uscitaMs > GRAZIA_MS
}

class PreferenzeBlocco(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("sicurezza", Context.MODE_PRIVATE)

    var attivo: Boolean
        get() = prefs.getBoolean("blocco", false)
        set(valore) {
            prefs.edit().putBoolean("blocco", valore).apply()
        }
}

/** Autenticazione con impronta, volto o blocco schermo del dispositivo. */
object Autenticazione {

    private const val METODI = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    fun disponibile(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(METODI) == BiometricManager.BIOMETRIC_SUCCESS

    fun richiedi(activity: FragmentActivity, titolo: String, onSuccesso: () -> Unit) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccesso()
                }
            },
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(titolo)
                .setAllowedAuthenticators(METODI)
                .build(),
        )
    }
}
