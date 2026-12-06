package com.drsprojects.monitoraggiocreditidebiti.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Automatic migrations keep the user's data, from every old version to the current one. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    private val database = "migration-test"

    private fun insertPositionInVersion1() {
        helper.createDatabase(database, 1).apply {
            execSQL(
                "INSERT INTO positions (id, type, name, counterparty, principal, annualRate, termMonths, " +
                    "startDate, notes) VALUES (1, 'DEBT', 'Car loan', 'Bank', 9000.0, 4.5, 36, 20000, '')",
            )
            execSQL(
                "INSERT INTO payments (positionId, installmentNumber, paidOn, amount) VALUES (1, 1, 20030, 270.0)",
            )
            close()
        }
    }

    private fun count(db: androidx.sqlite.db.SupportSQLiteDatabase, table: String): Int =
        db.query("SELECT COUNT(*) FROM $table").use {
            it.moveToFirst()
            it.getInt(0)
        }

    @Test
    fun version1KeepsPositionsAndPaymentsAndGainsNewTables() {
        insertPositionInVersion1()
        val db = helper.runMigrationsAndValidate(database, 3, true)
        assertEquals(1, count(db, "positions"))
        assertEquals(1, count(db, "payments"))
        assertEquals(0, count(db, "incomes"))
        assertEquals(0, count(db, "attachments"))
        db.close()
    }

    @Test
    fun version2KeepsIncomesAndGainsAttachments() {
        helper.createDatabase(database, 2).apply {
            execSQL("INSERT INTO incomes (id, name, monthlyAmount) VALUES (1, 'Salary', 1800.0)")
            close()
        }
        val db = helper.runMigrationsAndValidate(database, 3, true)
        assertEquals(1, count(db, "incomes"))
        assertEquals(0, count(db, "attachments"))
        db.close()
    }
}
