package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.drsprojects.monitoraggiocreditidebiti.data.Pagamento
import com.drsprojects.monitoraggiocreditidebiti.domain.Rata
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class RegistraPagamentoDialogTest {

    @get:Rule
    val rule = createComposeRule()

    private val rata = Rata(
        numero = 3,
        scadenza = LocalDate.of(2025, 4, 1),
        importo = 421.5,
        quotaCapitale = 400.0,
        quotaInteressi = 21.5,
        residuoDopo = 9_600.0,
    )

    @Test
    fun precompilaImportoERegistraConValoriScelti() {
        var importoConfermato: Double? = null
        var dataConfermata: LocalDate? = null

        rule.setContent {
            RegistraPagamentoDialog(
                rata = rata,
                pagamento = null,
                onConferma = { i, d -> importoConfermato = i; dataConfermata = d },
                onRimuovi = {},
                onChiudi = {},
            )
        }

        rule.onNodeWithTag("importo").assertIsDisplayed()
        rule.onNodeWithTag("importo").performTextReplacement("300,50")
        rule.onNodeWithTag("data").performTextReplacement("15/3/2025")
        rule.onNodeWithTag("conferma").assertIsEnabled().performClick()

        assertEquals(300.5, importoConfermato!!, 1e-9)
        assertEquals(LocalDate.of(2025, 3, 15), dataConfermata)
    }

    @Test
    fun confermaDisabilitataConDataNonValida() {
        rule.setContent {
            RegistraPagamentoDialog(
                rata = rata,
                pagamento = null,
                onConferma = { _, _ -> },
                onRimuovi = {},
                onChiudi = {},
            )
        }

        rule.onNodeWithTag("data").performTextReplacement("31/31/2025")
        rule.onNodeWithTag("conferma").assertIsNotEnabled()
    }

    @Test
    fun confermaDisabilitataConImportoNonValido() {
        rule.setContent {
            RegistraPagamentoDialog(
                rata = rata,
                pagamento = null,
                onConferma = { _, _ -> },
                onRimuovi = {},
                onChiudi = {},
            )
        }

        rule.onNodeWithTag("importo").performTextReplacement("abc")
        rule.onNodeWithTag("conferma").assertIsNotEnabled()
    }

    @Test
    fun rataGiaPagataMostraRimuoviEPrecompilaConIValoriEsistenti() {
        var rimosso = false
        val esistente = Pagamento(
            posizioneId = 1,
            numeroRata = 3,
            dataPagamento = LocalDate.of(2025, 4, 2),
            importo = 410.0,
        )

        rule.setContent {
            RegistraPagamentoDialog(
                rata = rata,
                pagamento = esistente,
                onConferma = { _, _ -> },
                onRimuovi = { rimosso = true },
                onChiudi = {},
            )
        }

        rule.onNodeWithText("Rimuovi pagamento").performClick()
        assertEquals(true, rimosso)
        rule.onNodeWithTag("importo").assertTextContains("410")
        rule.onNodeWithTag("data").assertTextContains("02/04/2025")
    }
}
