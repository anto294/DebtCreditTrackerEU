package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ModalitaTema(val etichetta: String) {
    SISTEMA("Sistema"),
    CHIARO("Chiaro"),
    SCURO("Scuro");

    /** Vero se il tema da usare è quello scuro, dato lo stato del sistema. */
    fun scuro(sistemaScuro: Boolean): Boolean = when (this) {
        SISTEMA -> sistemaScuro
        CHIARO -> false
        SCURO -> true
    }
}

/**
 * Palette di colori principali. Ogni palette ha colori per il tema chiaro e scuro.
 * I valori sono Long esadecimali ARGB, es. 0xFF00675B.
 */
enum class PaletteColore(
    val etichetta: String,
    private val primaryChiaro: Long,
    private val contenitoreChiaro: Long,
    private val suContenitoreChiaro: Long,
    private val primaryScuro: Long,
    private val contenitoreScuro: Long,
    private val suContenitoreScuro: Long,
    private val suPrimaryScuro: Long,
    val dinamico: Boolean = false,
) {
    VERDE("Verde", 0xFF00675B, 0xFFA3F3E4, 0xFF00201C, 0xFF88D6C9, 0xFF005047, 0xFFA3F3E4, 0xFF003731),
    BLU("Blu", 0xFF1F5FAD, 0xFFD3E3FF, 0xFF001C3B, 0xFFA8C8FF, 0xFF00468A, 0xFFD3E3FF, 0xFF00315F),
    VIOLA("Viola", 0xFF6750A4, 0xFFEADDFF, 0xFF21005D, 0xFFD0BCFF, 0xFF4F378B, 0xFFEADDFF, 0xFF381E72),
    ARANCIO("Arancio", 0xFF9A4B00, 0xFFFFDBC7, 0xFF331200, 0xFFFFB68A, 0xFF733700, 0xFFFFDBC7, 0xFF552000),
    /** Colori di sistema (Android 12+). Sotto quella versione usa la palette Verde. */
    DINAMICO("Dinamico", 0xFF00675B, 0xFFA3F3E4, 0xFF00201C, 0xFF88D6C9, 0xFF005047, 0xFFA3F3E4, 0xFF003731, dinamico = true);

    /** Colore d'accento (terziario) usato insieme al principale, per i gradienti. */
    private fun accento(): Long = when (this) {
        VERDE -> 0xFF3B6FB6
        BLU -> 0xFF00897B
        VIOLA -> 0xFFC2185B
        ARANCIO -> 0xFF2E7D32
        DINAMICO -> 0xFF3B6FB6
    }

    /** Accento chiaro per il tema scuro, dove il testo sul gradiente è scuro. */
    private fun accentoScuro(): Long = when (this) {
        VERDE -> 0xFFA8C8FF
        BLU -> 0xFF80CBC4
        VIOLA -> 0xFFF48FB1
        ARANCIO -> 0xFFA5D6A7
        DINAMICO -> 0xFFA8C8FF
    }

    /** Colore con cui mostrare la palette nel selettore. */
    fun coloreAnteprima(): Color = Color(primaryChiaro)

    fun schema(scuro: Boolean, contesto: Context): ColorScheme =
        if (dinamico && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (scuro) dynamicDarkColorScheme(contesto) else dynamicLightColorScheme(contesto)
        } else {
            schemaFisso(scuro)
        }

    /** Schema con i colori fissi della palette (senza colori di sistema). */
    fun schemaFisso(scuro: Boolean): ColorScheme =
        if (scuro) {
            darkColorScheme(
                primary = Color(primaryScuro),
                onPrimary = Color(suPrimaryScuro),
                primaryContainer = Color(contenitoreScuro),
                onPrimaryContainer = Color(suContenitoreScuro),
                secondaryContainer = Color(contenitoreScuro),
                onSecondaryContainer = Color(suContenitoreScuro),
                tertiary = Color(accentoScuro()),
                onTertiary = Color(0xFF101414),
                background = SfondoScuro,
                surface = SfondoScuro,
                surfaceContainer = SuperficieScuro,
            )
        } else {
            lightColorScheme(
                primary = Color(primaryChiaro),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(contenitoreChiaro),
                onPrimaryContainer = Color(suContenitoreChiaro),
                secondaryContainer = Color(contenitoreChiaro),
                onSecondaryContainer = Color(suContenitoreChiaro),
                tertiary = Color(accento()),
                onTertiary = Color(0xFFFFFFFF),
                background = SfondoChiaro,
                surface = SfondoChiaro,
                surfaceContainer = SuperficieChiara,
            )
        }
}

data class ImpostazioniTema(
    val modalita: ModalitaTema = ModalitaTema.SISTEMA,
    val palette: PaletteColore = PaletteColore.VERDE,
)

private val SfondoChiaro = Color(0xFFF8FAF9)
private val SuperficieChiara = Color(0xFFE9EFED)
private val SfondoScuro = Color(0xFF101414)
private val SuperficieScuro = Color(0xFF1C2422)

/** Angoli arrotondati su tutti i componenti: campi, card, pannelli. */
private val Forme = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** Tema unico dell'app: colori dalle impostazioni, stesse forme ovunque. */
@Composable
fun MonitoraggioTheme(impostazioni: ImpostazioniTema, content: @Composable () -> Unit) {
    val scuro = impostazioni.modalita.scuro(isSystemInDarkTheme())
    MaterialTheme(
        colorScheme = impostazioni.palette.schema(scuro, LocalContext.current),
        shapes = Forme,
        content = content,
    )
}
