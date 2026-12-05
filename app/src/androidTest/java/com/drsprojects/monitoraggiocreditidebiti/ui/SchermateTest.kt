package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.drsprojects.monitoraggiocreditidebiti.data.Posizione
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Test delle schermate senza database: ricevono i dati come parametri. */
@RunWith(AndroidJUnit4::class)
class SchermateTest {

    @get:Rule
    val rule = createComposeRule()

    private val mutuo = Posizione(
        id = 1,
        tipo = TipoPosizione.DEBITO,
        nome = "Mutuo casa",
        controparte = "Banca",
        capitale = 12_000.0,
        tassoAnnuo = 0.0,
        durataMesi = 12,
        dataInizio = LocalDate.of(2025, 1, 1),
    )

    private val auto = mutuo.copy(id = 2, nome = "Auto nuova", controparte = "Finanziaria")

    private fun mostraLista(onApri: (Long) -> Unit = {}, onImpostazioni: () -> Unit = {}) {
        rule.setContent {
            ListaScreen(
                tipo = TipoPosizione.DEBITO,
                posizioni = listOf(mutuo, auto),
                pagamenti = emptyList(),
                oggi = LocalDate.of(2025, 1, 15),
                onApri = onApri,
                onNuova = {},
                onCambiaTipo = {},
                onImpostazioni = onImpostazioni,
                onPanoramica = {},
                onArchivio = {},
            )
        }
    }

    @Test
    fun laRicercaFiltraLeposizioni() {
        mostraLista()
        rule.onNodeWithTag("cerca").performTextInput("auto")
        rule.onNodeWithText("Auto nuova").assertExists()
        rule.onNodeWithText("Mutuo casa").assertDoesNotExist()
    }

    @Test
    fun dallArchivioSiRipristinaESiEliminaConConferma() {
        var ripristinata = 0L
        var eliminata = 0L
        rule.setContent {
            ArchivioScreen(
                posizioni = listOf(mutuo.copy(archiviata = true), auto),
                pagamenti = emptyList(),
                oggi = LocalDate.of(2025, 1, 15),
                onApri = {},
                onRipristina = { ripristinata = it.id },
                onElimina = { eliminata = it.id },
                onIndietro = {},
            )
        }
        rule.onNodeWithText("Auto nuova").assertDoesNotExist()
        rule.onNodeWithTag("ripristina-1").performClick()
        assertEquals(1L, ripristinata)

        rule.onNodeWithTag("elimina-1").performClick()
        assertEquals(0L, eliminata) // serve la conferma
        rule.onNodeWithTag("conferma-elimina").performClick()
        assertEquals(1L, eliminata)
    }

    @Test
    fun toccandoUnaPosizioneSiApreIlDettaglio() {
        var aperta = 0L
        mostraLista(onApri = { aperta = it })
        rule.onNodeWithText("Auto nuova").performClick()
        assertEquals(2L, aperta)
    }

    @Test
    fun ilFormAbilitaSalvaSoloConICampiObbligatori() {
        var salvata: Posizione? = null
        rule.setContent {
            FormContenuto(
                tipo = TipoPosizione.DEBITO,
                esistente = null,
                onSalva = { salvata = it },
                onIndietro = {},
            )
        }
        rule.onNodeWithTag("salva").performScrollTo().assertIsNotEnabled()

        rule.onNodeWithTag("nome").performScrollTo().performTextInput("Prestito")
        rule.onNodeWithTag("capitale").performScrollTo().performTextInput("1.500")
        rule.onNodeWithTag("tan").performScrollTo().performTextInput("3,5")
        rule.onNodeWithTag("durata").performScrollTo().performTextInput("2")
        rule.onNodeWithTag("salva").performScrollTo().assertIsEnabled().performClick()

        assertEquals(1500.0, salvata!!.capitale, 1e-9)
        assertEquals(24, salvata!!.durataMesi)
    }
}
