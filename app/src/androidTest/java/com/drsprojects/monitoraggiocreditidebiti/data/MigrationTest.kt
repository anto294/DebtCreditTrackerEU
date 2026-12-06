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

    private companion object {
        const val NAME = "migration-test"
    }
}
