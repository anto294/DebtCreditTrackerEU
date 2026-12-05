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
interface MonitoraggioDao {

    @Query("SELECT * FROM posizioni ORDER BY dataInizio DESC")
    fun osservaPosizioni(): Flow<List<Posizione>>

    @Query("SELECT * FROM posizioni WHERE id = :id")
    fun osservaPosizione(id: Long): Flow<Posizione?>

    @Query("SELECT * FROM pagamenti")
    fun osservaPagamenti(): Flow<List<Pagamento>>

    @Query("SELECT * FROM posizioni")
    suspend fun posizioniOnce(): List<Posizione>

    @Query("SELECT * FROM posizioni WHERE id = :id")
    suspend fun posizioneOnce(id: Long): Posizione?

    @Query("SELECT * FROM pagamenti WHERE posizioneId = :posizioneId")
    suspend fun pagamentiDi(posizioneId: Long): List<Pagamento>

    @Query("SELECT * FROM pagamenti")
    suspend fun pagamentiOnce(): List<Pagamento>

    @Upsert
    suspend fun salva(posizione: Posizione): Long

    @Delete
    suspend fun elimina(posizione: Posizione)

    @Query("DELETE FROM pagamenti WHERE posizioneId = :posizioneId")
    suspend fun cancellaPagamenti(posizioneId: Long)

    @Query("DELETE FROM pagamenti")
    suspend fun cancellaTuttiPagamenti()

    @Query("DELETE FROM posizioni")
    suspend fun cancellaPosizioni()

    /** Sostituisce tutti i dati in un'unica transazione (ripristino di un backup). */
    @Transaction
    suspend fun sostituisci(posizioni: List<Posizione>, pagamenti: List<Pagamento>) {
        cancellaTuttiPagamenti()
        cancellaPosizioni()
        posizioni.forEach { salva(it) }
        pagamenti.forEach { registraPagamento(it) }
    }

    /** Inserisce o sostituisce il pagamento della rata (una sola registrazione per rata). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun registraPagamento(pagamento: Pagamento)

    @Query("DELETE FROM pagamenti WHERE posizioneId = :posizioneId AND numeroRata = :numeroRata")
    suspend fun eliminaPagamento(posizioneId: Long, numeroRata: Int)
}

@Database(
    entities = [Posizione::class, Pagamento::class],
    version = 6,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
    ],
)
@TypeConverters(Convertitori::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dao(): MonitoraggioDao

    companion object {
        @Volatile
        private var istanza: AppDatabase? = null

        fun ottieni(context: Context): AppDatabase =
            istanza ?: synchronized(this) {
                istanza ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "monitoraggio.db",
                ).build().also { istanza = it }
            }
    }
}
