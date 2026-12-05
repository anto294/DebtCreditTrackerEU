package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context

/** Salva le impostazioni di tema in SharedPreferences. */
class PreferenzeTema(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("impostazioni", Context.MODE_PRIVATE)

    fun leggi(): ImpostazioniTema {
        val modalita = prefs.getString(CHIAVE_MODALITA, null)
            ?.let { nome -> ModalitaTema.entries.firstOrNull { it.name == nome } }
            ?: ModalitaTema.SISTEMA
        val palette = prefs.getString(CHIAVE_PALETTE, null)
            ?.let { nome -> PaletteColore.entries.firstOrNull { it.name == nome } }
            ?: PaletteColore.VERDE
        return ImpostazioniTema(modalita, palette)
    }

    fun salva(impostazioni: ImpostazioniTema) {
        prefs.edit()
            .putString(CHIAVE_MODALITA, impostazioni.modalita.name)
            .putString(CHIAVE_PALETTE, impostazioni.palette.name)
            .apply()
    }

    private companion object {
        const val CHIAVE_MODALITA = "modalita"
        const val CHIAVE_PALETTE = "palette"
    }
}
