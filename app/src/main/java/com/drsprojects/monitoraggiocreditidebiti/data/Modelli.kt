package com.drsprojects.monitoraggiocreditidebiti.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import java.time.LocalDate

/** DEBITO = finanziamento che devo restituire, CREDITO = denaro che mi devono restituire. */
enum class TipoPosizione { DEBITO, CREDITO }

enum class CategoriaPosizione(val etichetta: String) {
    MUTUO("Mutuo"),
    PRESTITO_PERSONALE("Prestito personale"),
    ACQUISTO_RATEALE("Acquisto a rate"),
    PRESTITO_FAMILIARE("Prestito a familiari"),
    ALTRO("Altro"),
}

/**
 * Un finanziamento (debito) o un prestito concesso (credito).
 * Si memorizzano solo i dati di input: rata, piano e residuo si calcolano in [com.drsprojects.monitoraggiocreditidebiti.domain.Ammortamento].
 */
@Entity(tableName = "posizioni")
data class Posizione(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tipo: TipoPosizione,
    val nome: String,
    val controparte: String,
    val capitale: Double,
    /** TAN in percentuale annua, es. 3.5 */
    val tassoAnnuo: Double,
    val durataMesi: Int,
    /** Data di erogazione: la prima rata scade un mese dopo. */
    val dataInizio: LocalDate,
    val note: String = "",
    /** Se vero, le rate scadute vengono registrate come pagate automaticamente. */
    @ColumnInfo(defaultValue = "0") val pagamentoAutomatico: Boolean = false,
    @ColumnInfo(defaultValue = "ALTRO") val categoria: CategoriaPosizione = CategoriaPosizione.ALTRO,
)

/** Stato registrato di una rata: pagata (debito) o incassata (credito), parziale o annullata. */
@Entity(
    tableName = "pagamenti",
    foreignKeys = [
        ForeignKey(
            entity = Posizione::class,
            parentColumns = ["id"],
            childColumns = ["posizioneId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["posizioneId", "numeroRata"], unique = true)],
)
data class Pagamento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val posizioneId: Long,
    val numeroRata: Int,
    val dataPagamento: LocalDate,
    val importo: Double,
    /** Registrato dall'app alla scadenza, non dall'utente. */
    @ColumnInfo(defaultValue = "0") val automatico: Boolean = false,
    /** Importo inferiore alla rata: la rata resta aperta. */
    @ColumnInfo(defaultValue = "0") val parziale: Boolean = false,
    /** L'utente ha segnato la rata come non pagata: la registrazione automatica la rispetta. */
    @ColumnInfo(defaultValue = "0") val annullato: Boolean = false,
)

class Convertitori {
    @TypeConverter
    fun daEpochDay(valore: Long?): LocalDate? = valore?.let { LocalDate.ofEpochDay(it) }

    @TypeConverter
    fun aEpochDay(data: LocalDate?): Long? = data?.toEpochDay()
}
