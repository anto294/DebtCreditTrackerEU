package com.drsprojects.monitoraggiocreditidebiti.notifiche

import android.content.Context

data class ImpostazioniNotifiche(val attive: Boolean = false, val preavviso: Int = 3) {
    companion object {
        val SCELTE_PREAVVISO = listOf(1, 3, 7)
    }
}

class PreferenzeNotifiche(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("notifiche", Context.MODE_PRIVATE)

    fun leggi() = ImpostazioniNotifiche(
        attive = prefs.getBoolean("attive", false),
        preavviso = prefs.getInt("preavviso", 3),
    )

    fun salva(impostazioni: ImpostazioniNotifiche) {
        prefs.edit()
            .putBoolean("attive", impostazioni.attive)
            .putInt("preavviso", impostazioni.preavviso)
            .apply()
    }

    /** Chiavi degli avvisi già mostrati. */
    fun mostrati(): Set<String> = prefs.getStringSet("mostrati", emptySet()).orEmpty().toSet()

    fun segnaMostrati(chiavi: Set<String>) {
        prefs.edit().putStringSet("mostrati", chiavi).apply()
    }
}
