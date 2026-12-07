package com.drsprojects.monitoraggiocreditidebiti.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test
    fun migrationFrom1To2KeepsExistingDataAndAddsSubscriptions() {
        helper.createDatabase(NAME, 1).apply {
            execSQL("INSERT INTO incomes (id, name, monthlyAmount) VALUES (1, 'Salary', 2000.0)")
            close()
        }

        val db = helper.runMigrationsAndValidate(NAME, 2, true, MIGRATION_1_2)

        db.query("SELECT name FROM incomes").use {
            assertEquals(1, it.count)
            it.moveToFirst()
            assertEquals("Salary", it.getString(0))
        }
        db.execSQL(
            "INSERT INTO subscriptions (name, amount, periodCount, periodUnit, renewalDate, notes) " +
                "VALUES ('Netflix', 12.99, 1, 'MONTH', 20000, '')",
        )
        db.query("SELECT COUNT(*) FROM subscriptions").use {
            it.moveToFirst()
            assertEquals(1, it.getInt(0))
        }
    }

    @Test
    fun migrationFrom2To3AddsTheReminderOfEachPositionWithoutTouchingTheData() {
        helper.createDatabase(NAME, 2).apply {
            execSQL(
                "INSERT INTO positions (id, type, name, counterparty, principal, annualRate, termMonths, " +
                    "startDate, notes, autoPay, category, upfrontFees, installmentFee, rateChanges, prepayments, archived) " +
                    "VALUES (1, 'DEBT', 'Car', 'Bank', 1000.0, 3.0, 12, 20000, '', 0, 'CAR', 0, 0, '', '', 0)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(NAME, 3, true, MIGRATION_2_3)

        db.query("SELECT name, reminderDays FROM positions").use {
            assertEquals(1, it.count)
            it.moveToFirst()
            assertEquals("Car", it.getString(0))
            // Existing loans follow the setting of the app.
            assertEquals(true, it.isNull(1))
        }
    }

    private companion object {
        const val NAME = "migration-test"
    }
}
