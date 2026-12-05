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
    fun migrazione3Su4ConservaIPagamentiComeManualiECompleti() {
        val nome = "migrazione-3-4.db"
        helper.createDatabase(nome, 3).apply {
            execSQL(
                "INSERT INTO posizioni (id, tipo, nome, controparte, capitale, tassoAnnuo, durataMesi, dataInizio, note, pagamentoAutomatico, categoria) " +
                    "VALUES (1, 'DEBITO', 'Prestito', 'Banca', 5000.0, 6.0, 60, 19000, '', 0, 'ALTRO')"
            )
            execSQL(
                "INSERT INTO pagamenti (id, posizioneId, numeroRata, dataPagamento, importo) " +
                    "VALUES (1, 1, 1, 19030, 96.66)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(nome, 4, true)

        db.query("SELECT importo, automatico, parziale, annullato FROM pagamenti").use { c ->
            assertEquals(true, c.moveToFirst())
            assertEquals(96.66, c.getDouble(0), 1e-9)
            assertEquals(0, c.getInt(1))
            assertEquals(0, c.getInt(2))
            assertEquals(0, c.getInt(3))
        }
        db.close()
    }

    @Test
    fun migrazione4Su5AggiungeIValoriPredefinitiAllePosizioni() {
        val nome = "migrazione-4-5.db"
        helper.createDatabase(nome, 4).apply {
            execSQL(
                "INSERT INTO posizioni (id, tipo, nome, controparte, capitale, tassoAnnuo, durataMesi, dataInizio, note, pagamentoAutomatico, categoria) " +
                    "VALUES (1, 'DEBITO', 'Prestito', 'Banca', 5000.0, 6.0, 60, 19000, '', 0, 'ALTRO')"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(nome, 5, true)

        db.query("SELECT dataPrimaRata, speseIniziali, speseRata, variazioni, versamenti FROM posizioni").use { c ->
            assertEquals(true, c.moveToFirst())
            assertEquals(true, c.isNull(0))
            assertEquals(0.0, c.getDouble(1), 0.0)
            assertEquals(0.0, c.getDouble(2), 0.0)
            assertEquals("", c.getString(3))
            assertEquals("", c.getString(4))
        }
        db.close()
    }

    @Test
    fun migrazione5Su6LasciaAttiveLePosizioniEsistenti() {
        val nome = "migrazione-5-6.db"
        helper.createDatabase(nome, 5).apply {
            execSQL(
                "INSERT INTO posizioni (id, tipo, nome, controparte, capitale, tassoAnnuo, durataMesi, dataInizio, note) " +
                    "VALUES (1, 'DEBITO', 'Prestito', 'Banca', 5000.0, 6.0, 60, 19000, '')"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(nome, 6, true)

        db.query("SELECT archiviata FROM posizioni").use { c ->
            assertEquals(true, c.moveToFirst())
            assertEquals(0, c.getInt(0))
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
