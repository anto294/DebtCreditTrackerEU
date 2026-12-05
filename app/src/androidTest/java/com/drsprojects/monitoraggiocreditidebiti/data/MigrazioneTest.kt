package com.drsprojects.monitoraggiocreditidebiti.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Verifica che le migrazioni conservino i dati esistenti e impostino i valori di default. */
@RunWith(AndroidJUnit4::class)
class MigrazioneTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun migrazione1Su2ConservaLePosizioniEImpostaAutomaticoFalso() {
        val nome = "migrazione-1-2.db"
        helper.createDatabase(nome, 1).apply {
            execSQL(
                "INSERT INTO posizioni (id, tipo, nome, controparte, capitale, tassoAnnuo, durataMesi, dataInizio, note) " +
                    "VALUES (1, 'DEBITO', 'Mutuo', 'Banca', 100000.0, 3.5, 240, 19000, '')"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(nome, 2, true)

        db.query("SELECT nome, pagamentoAutomatico FROM posizioni").use { c ->
            assertEquals(true, c.moveToFirst())
            assertEquals("Mutuo", c.getString(0))
            assertEquals(0, c.getInt(1))
        }
        db.close()
    }

    @Test
    fun migrazione2Su3ImpostaCategoriaAltroSulleEsistenti() {
        val nome = "migrazione-2-3.db"
        helper.createDatabase(nome, 2).apply {
            execSQL(
                "INSERT INTO posizioni (id, tipo, nome, controparte, capitale, tassoAnnuo, durataMesi, dataInizio, note, pagamentoAutomatico) " +
                    "VALUES (1, 'DEBITO', 'Prestito', 'Banca', 5000.0, 6.0, 60, 19000, '', 0)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(nome, 3, true)

        db.query("SELECT nome, categoria FROM posizioni").use { c ->
            assertEquals(true, c.moveToFirst())
            assertEquals("Prestito", c.getString(0))
            assertEquals("ALTRO", c.getString(1))
        }
        db.close()
    }
}
