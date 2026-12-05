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

/** Cosa succede al piano dopo un versamento extra. */
enum class EffettoVersamento(val etichetta: String) {
    RIDUCI_DURATA("Riduci durata"),
    RIDUCI_RATA("Riduci rata"),
}

/** Nuovo TAN valido a partire da una certa rata (tasso variabile o misto). */
data class VariazioneTasso(val daRata: Int, val tasso: Double)

/** Versamento in conto capitale, parziale o a estinzione. */
data class VersamentoExtra(val data: LocalDate, val importo: Double, val effetto: EffettoVersamento)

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
    /** TAN iniziale in percentuale annua, es. 3.5 */
    val tassoAnnuo: Double,
    val durataMesi: Int,
    /** Data di erogazione. */
    val dataInizio: LocalDate,
    val note: String = "",
    /** Se vero, le rate scadute vengono registrate come pagate automaticamente. */
    @ColumnInfo(defaultValue = "0") val pagamentoAutomatico: Boolean = false,
    @ColumnInfo(defaultValue = "ALTRO") val categoria: CategoriaPosizione = CategoriaPosizione.ALTRO,
    /** Scadenza della prima rata; null = un mese dopo l'erogazione. */
    val dataPrimaRata: LocalDate? = null,
    /** Spese pagate all'erogazione (istruttoria, imposte), usate per il TAEG. */
    @ColumnInfo(defaultValue = "0") val speseIniziali: Double = 0.0,
    /** Spese fisse aggiunte a ogni rata (incasso, assicurazione). */
    @ColumnInfo(defaultValue = "0") val speseRata: Double = 0.0,
    @ColumnInfo(defaultValue = "") val variazioni: List<VariazioneTasso> = emptyList(),
    @ColumnInfo(defaultValue = "") val versamenti: List<VersamentoExtra> = emptyList(),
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

    // Le liste brevi sono salvate come testo: "daRata:tasso;..." e "giorno:importo:EFFETTO;...".

    @TypeConverter
    fun aTestoVariazioni(lista: List<VariazioneTasso>): String =
        lista.joinToString(";") { "${it.daRata}:${it.tasso}" }

    @TypeConverter
    fun daTestoVariazioni(testo: String): List<VariazioneTasso> =
        testo.split(';').filter { it.isNotBlank() }.map {
            val (daRata, tasso) = it.split(':')
            VariazioneTasso(daRata.toInt(), tasso.toDouble())
        }

    @TypeConverter
    fun aTestoVersamenti(lista: List<VersamentoExtra>): String =
        lista.joinToString(";") { "${it.data.toEpochDay()}:${it.importo}:${it.effetto.name}" }

    @TypeConverter
    fun daTestoVersamenti(testo: String): List<VersamentoExtra> =
        testo.split(';').filter { it.isNotBlank() }.map {
            val (giorno, importo, effetto) = it.split(':')
            VersamentoExtra(
                LocalDate.ofEpochDay(giorno.toLong()),
                importo.toDouble(),
                EffettoVersamento.valueOf(effetto),
            )
        }
}
