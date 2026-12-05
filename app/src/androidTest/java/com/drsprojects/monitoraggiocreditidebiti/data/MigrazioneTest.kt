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

    @Test
    fun migration6To7PreservesPaymentsAndTranslatesStoredValues() {
        val name = "migration-6-7.db"
        helper.createDatabase(name, 6).use { db ->
            db.execSQL(
                "INSERT INTO posizioni (id, tipo, nome, controparte, capitale, tassoAnnuo, durataMesi, " +
                    "dataInizio, note, pagamentoAutomatico, categoria, dataPrimaRata, speseIniziali, " +
                    "speseRata, variazioni, versamenti, archiviata) " +
                    "VALUES (1, 'DEBITO', 'Prestito', 'Banca', 5000.0, 6.0, 60, 19000, 'original', 1, " +
                    "'PRESTITO_PERSONALE', 19030, 10.0, 2.0, '4:3.0', " +
                    "'19031:200.0:RIDUCI_DURATA;19060:100.0:RIDUCI_RATA', 1)"
            )
            db.execSQL(
                "INSERT INTO posizioni (id, tipo, nome, controparte, capitale, tassoAnnuo, durataMesi, " +
                    "dataInizio, note) VALUES (2, 'CREDITO', 'Mutuo', 'Mario', 2000.0, 0.0, 24, 19000, '')"
            )
            db.execSQL(
                "INSERT INTO pagamenti (id, posizioneId, numeroRata, dataPagamento, importo, automatico, parziale) " +
                    "VALUES (3, 1, 2, 19060, 96.66, 0, 1)"
            )
        }

        helper.runMigrationsAndValidate(name, 7, true).use { db ->
            db.query(
                "SELECT type, category, name, counterparty, principal, annualRate, termMonths, startDate, " +
                    "notes, autoPay, firstDueDate, upfrontFees, installmentFee, rateChanges, prepayments, archived " +
                    "FROM positions ORDER BY id"
            ).use { cursor ->
                assertEquals(2, cursor.count)
                assertEquals(true, cursor.moveToFirst())
                assertEquals("DEBT", cursor.getString(0))
                assertEquals("PERSONAL_LOAN", cursor.getString(1))
                assertEquals("Prestito", cursor.getString(2))
                assertEquals("Banca", cursor.getString(3))
                assertEquals(5000.0, cursor.getDouble(4), 0.0)
                assertEquals(6.0, cursor.getDouble(5), 0.0)
                assertEquals(60, cursor.getInt(6))
                assertEquals(19000L, cursor.getLong(7))
                assertEquals("original", cursor.getString(8))
                assertEquals(1, cursor.getInt(9))
                assertEquals(19030L, cursor.getLong(10))
                assertEquals(10.0, cursor.getDouble(11), 0.0)
                assertEquals(2.0, cursor.getDouble(12), 0.0)
                assertEquals("4:3.0", cursor.getString(13))
                assertEquals("19031:200.0:REDUCE_TERM;19060:100.0:REDUCE_PAYMENT", cursor.getString(14))
                assertEquals(1, cursor.getInt(15))
                assertEquals(true, cursor.moveToNext())
                assertEquals("CREDIT", cursor.getString(0))
                assertEquals("OTHER", cursor.getString(1))
            }
            db.query(
                "SELECT id, positionId, installmentNumber, paidOn, amount, automatic, partial, voided FROM payments"
            ).use { cursor ->
                assertEquals(1, cursor.count)
                assertEquals(true, cursor.moveToFirst())
                assertEquals(3L, cursor.getLong(0))
                assertEquals(1L, cursor.getLong(1))
                assertEquals(2, cursor.getInt(2))
                assertEquals(19060L, cursor.getLong(3))
                assertEquals(96.66, cursor.getDouble(4), 1e-9)
                assertEquals(0, cursor.getInt(5))
                assertEquals(1, cursor.getInt(6))
                assertEquals(0, cursor.getInt(7))
            }
        }
    }
}
