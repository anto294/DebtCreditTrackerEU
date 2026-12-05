package com.drsprojects.monitoraggiocreditidebiti.data

import android.content.Context
import androidx.room.AutoMigration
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
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {

    @Query("SELECT * FROM positions ORDER BY startDate DESC")
    fun observePositions(): Flow<List<Position>>

    @Query("SELECT * FROM positions WHERE id = :id")
    fun observePosition(id: Long): Flow<Position?>

    @Query("SELECT * FROM payments")
    fun observePayments(): Flow<List<Payment>>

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

    /** Replace all data in a single transaction (restore backup). */
    @Transaction
    suspend fun replaceData(positions: List<Position>, payments: List<Payment>) {
        clearAllPayments()
        clearPositions()
        positions.forEach { save(it) }
        payments.forEach { recordPayment(it) }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordPayment(payment: Payment)

    @Query("DELETE FROM payments WHERE positionId = :positionId AND installmentNumber = :installmentNumber")
    suspend fun deletePayment(positionId: Long, installmentNumber: Int)
}

@Database(
    entities = [Position::class, Payment::class],
    version = 7,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7, spec = EnglishNamesMigration::class),
    ],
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
                    "monitoraggio.db",
                ).build().also { instance = it }
            }
    }
}
