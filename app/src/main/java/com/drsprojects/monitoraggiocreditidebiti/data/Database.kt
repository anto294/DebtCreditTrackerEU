package com.drsprojects.monitoraggiocreditidebiti.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Version 2 adds the subscriptions table. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `subscriptions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `amount` REAL NOT NULL, `periodCount` INTEGER NOT NULL, " +
                "`periodUnit` TEXT NOT NULL, `renewalDate` INTEGER NOT NULL, `notes` TEXT NOT NULL)",
        )
    }
}

/** Version 3 adds the reminder setting of each position (null = use the setting of the app). */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `positions` ADD COLUMN `reminderDays` INTEGER")
    }
}

@Dao
interface LedgerDao {

    @Query("SELECT * FROM positions ORDER BY startDate DESC")
    fun observePositions(): Flow<List<Position>>

    @Query("SELECT * FROM positions WHERE id = :id")
    fun observePosition(id: Long): Flow<Position?>

    /** Voided records only mark an installment as deliberately unpaid: the screens never need them. */
    @Query("SELECT * FROM payments WHERE voided = 0")
    fun observePayments(): Flow<List<Payment>>

    /** Installments of a position with any record, voided ones included. */
    @Query("SELECT installmentNumber FROM payments WHERE positionId = :positionId")
    fun observeRecordedInstallments(positionId: Long): Flow<List<Int>>

    @Query("SELECT * FROM positions")
    suspend fun positionsOnce(): List<Position>

    @Query("SELECT * FROM positions WHERE id = :id")
    suspend fun positionOnce(id: Long): Position?

    @Query("SELECT * FROM payments WHERE positionId = :positionId")
    suspend fun paymentsFor(positionId: Long): List<Payment>

    @Query("SELECT * FROM payments")
    suspend fun paymentsOnce(): List<Payment>

    @Upsert
    suspend fun save(position: Position): Long

    @Delete
    suspend fun delete(position: Position)

    @Query("DELETE FROM payments WHERE positionId = :positionId")
    suspend fun clearPayments(positionId: Long)

    @Query("DELETE FROM payments")
    suspend fun clearAllPayments()

    @Query("DELETE FROM positions")
    suspend fun clearPositions()

    @Query("SELECT * FROM incomes ORDER BY id")
    fun observeIncomes(): Flow<List<Income>>

    @Query("SELECT * FROM incomes ORDER BY id")
    suspend fun incomesOnce(): List<Income>

    @Upsert
    suspend fun saveIncome(income: Income): Long

    @Delete
    suspend fun deleteIncome(income: Income)

    @Query("DELETE FROM incomes")
    suspend fun clearIncomes()

    @Query("SELECT * FROM subscriptions ORDER BY id")
    fun observeSubscriptions(): Flow<List<Subscription>>

    @Query("SELECT * FROM subscriptions ORDER BY id")
    suspend fun subscriptionsOnce(): List<Subscription>

    @Upsert
    suspend fun saveSubscription(subscription: Subscription): Long

    @Delete
    suspend fun deleteSubscription(subscription: Subscription)

    @Query("DELETE FROM subscriptions")
    suspend fun clearSubscriptions()

    @Query("SELECT * FROM attachments WHERE positionId = :positionId ORDER BY id")
    fun observeAttachments(positionId: Long): Flow<List<Attachment>>

    @Query("SELECT * FROM attachments WHERE positionId = :positionId")
    suspend fun attachmentsFor(positionId: Long): List<Attachment>

    @Query("SELECT * FROM attachments")
    suspend fun attachmentsOnce(): List<Attachment>

    @Insert
    suspend fun saveAttachment(attachment: Attachment): Long

    @Delete
    suspend fun deleteAttachment(attachment: Attachment)

    /** Replace all data in a single transaction (restore backup). */
    @Transaction
    suspend fun replaceData(
        positions: List<Position>,
        payments: List<Payment>,
        incomes: List<Income>,
        subscriptions: List<Subscription>,
    ) {
        clearAllPayments()
        clearPositions()
        clearIncomes()
        clearSubscriptions()
        positions.forEach { save(it) }
        recordPayments(payments)
        incomes.forEach { saveIncome(it) }
        subscriptions.forEach { saveSubscription(it) }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordPayment(payment: Payment)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordPayments(payments: List<Payment>)

    /**
     * Inserts only the installments that have no record yet: a record written meanwhile by the user
     * (partial payment, voided installment) is never overwritten by an automatic one.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingPayments(payments: List<Payment>)

    @Query("DELETE FROM payments WHERE positionId = :positionId AND installmentNumber = :installmentNumber")
    suspend fun deletePayment(positionId: Long, installmentNumber: Int)
}

@Database(
    entities = [Position::class, Payment::class, Income::class, Attachment::class, Subscription::class],
    // Released at version 1: every schema change from now on needs a migration (see [MIGRATION_1_2] and [MIGRATION_2_3]).
    version = 3,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dao(): LedgerDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ledger.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
            }
    }
}
