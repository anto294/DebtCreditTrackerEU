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
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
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

    private val mutuo = Position(
        id = 1,
        type = PositionType.DEBT,
        name = "Mutuo casa",
        counterparty = "Banca",
        principal = 12_000.0,
        annualRate = 0.0,
        termMonths = 12,
        startDate = LocalDate.of(2025, 1, 1),
    )

    private val auto = mutuo.copy(id = 2, name = "Auto nuova", counterparty = "Finanziaria")

    private fun mostraLista(onOpen: (Long) -> Unit = {}, onSettings: () -> Unit = {}) {
        rule.setContent {
            ListScreen(
                type = PositionType.DEBT,
                positions = listOf(mutuo, auto),
                payments = emptyList(),
                today = LocalDate.of(2025, 1, 15),
                onOpen = onOpen,
                onNew = {},
                onTypeChange = {},
                onSettings = onSettings,
                onOverview = {},
                onArchive = {},
            )
        }
    }

    @Test
    fun laRicercaFiltraLeposizioni() {
        mostraLista()
        rule.onNodeWithTag("search").performTextInput("auto")
        rule.onNodeWithText("Auto nuova").assertExists()
        rule.onNodeWithText("Mutuo casa").assertDoesNotExist()
    }

    @Test
    fun dallArchivioSiRipristinaESiEliminaConConferma() {
        var ripristinata = 0L
        var eliminata = 0L
        rule.setContent {
            ArchiveScreen(
                positions = listOf(mutuo.copy(archived = true), auto),
                payments = emptyList(),
                today = LocalDate.of(2025, 1, 15),
                onOpen = {},
                onRestore = { ripristinata = it.id },
                onDelete = { eliminata = it.id },
                onBack = {},
            )
        }
        rule.onNodeWithText("Auto nuova").assertDoesNotExist()
        rule.onNodeWithTag("restore-1").performClick()
        assertEquals(1L, ripristinata)

        rule.onNodeWithTag("delete-1").performClick()
        assertEquals(0L, eliminata) // serve la conferma
        rule.onNodeWithTag("confirm-delete").performClick()
        assertEquals(1L, eliminata)
    }

    @Test
    fun toccandoUnaPosizioneSiApreIlDettaglio() {
        var aperta = 0L
        mostraLista(onOpen = { aperta = it })
        rule.onNodeWithText("Auto nuova").performClick()
        assertEquals(2L, aperta)
    }

    @Test
    fun ilFormAbilitaSalvaSoloConICampiObbligatori() {
        var salvata: Position? = null
        rule.setContent {
            FormContent(
                type = PositionType.DEBT,
                existing = null,
                onSave = { salvata = it },
                onBack = {},
            )
        }
        rule.onNodeWithTag("salva").performScrollTo().assertIsNotEnabled()

        rule.onNodeWithTag("nome").performScrollTo().performTextInput("Prestito")
        rule.onNodeWithTag("capitale").performScrollTo().performTextInput("1.500")
        rule.onNodeWithTag("tan").performScrollTo().performTextInput("3,5")
        rule.onNodeWithTag("durata").performScrollTo().performTextInput("2")
        rule.onNodeWithTag("salva").performScrollTo().assertIsEnabled().performClick()

        assertEquals(1500.0, salvata!!.principal, 1e-9)
        assertEquals(24, salvata!!.termMonths)
    }
}
