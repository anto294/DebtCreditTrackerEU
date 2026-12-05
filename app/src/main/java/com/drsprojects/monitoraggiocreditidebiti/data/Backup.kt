package com.drsprojects.monitoraggiocreditidebiti.data

import com.drsprojects.monitoraggiocreditidebiti.domain.Durata
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Esportazione e importazione di tutti i dati in un file JSON. */
object Backup {

    private const val VERSIONE = 1

    data class Contenuto(val posizioni: List<Posizione>, val pagamenti: List<Pagamento>)

    fun esporta(posizioni: List<Posizione>, pagamenti: List<Pagamento>): String {
        val convertitori = Convertitori()
        val radice = JSONObject().put("versione", VERSIONE)
        radice.put(
            "posizioni",
            JSONArray(
                posizioni.map { p ->
                    JSONObject()
                        .put("id", p.id)
                        .put("tipo", p.tipo.name)
                        .put("nome", p.nome)
                        .put("controparte", p.controparte)
                        .put("capitale", p.capitale)
                        .put("tassoAnnuo", p.tassoAnnuo)
                        .put("durataMesi", p.durataMesi)
                        .put("dataInizio", p.dataInizio.toString())
                        .put("note", p.note)
                        .put("pagamentoAutomatico", p.pagamentoAutomatico)
                        .put("categoria", p.categoria.name)
                        .put("dataPrimaRata", p.dataPrimaRata?.toString() ?: JSONObject.NULL)
                        .put("speseIniziali", p.speseIniziali)
                        .put("speseRata", p.speseRata)
                        .put("variazioni", convertitori.aTestoVariazioni(p.variazioni))
                        .put("versamenti", convertitori.aTestoVersamenti(p.versamenti))
                        .put("archiviata", p.archiviata)
                },
            ),
        )
        radice.put(
            "pagamenti",
            JSONArray(
                pagamenti.map { g ->
                    JSONObject()
                        .put("posizioneId", g.posizioneId)
                        .put("numeroRata", g.numeroRata)
                        .put("dataPagamento", g.dataPagamento.toString())
                        .put("importo", g.importo)
                        .put("automatico", g.automatico)
                        .put("parziale", g.parziale)
                        .put("annullato", g.annullato)
                },
            ),
        )
        return radice.toString(2)
    }

    /** @throws IllegalArgumentException se il file non è un backup valido. */
    fun importa(testo: String): Contenuto = try {
        val radice = JSONObject(testo)
        require(radice.getInt("versione") == VERSIONE) { "Versione del backup non supportata" }
        val convertitori = Convertitori()
        val posizioni = radice.getJSONArray("posizioni").oggetti().map { o ->
            Posizione(
                id = o.getLong("id"),
                tipo = TipoPosizione.valueOf(o.getString("tipo")),
                nome = o.getString("nome"),
                controparte = o.getString("controparte"),
                capitale = o.getDouble("capitale"),
                tassoAnnuo = o.getDouble("tassoAnnuo"),
                durataMesi = o.getInt("durataMesi"),
                dataInizio = LocalDate.parse(o.getString("dataInizio")),
                note = o.optString("note"),
                pagamentoAutomatico = o.optBoolean("pagamentoAutomatico"),
                categoria = CategoriaPosizione.valueOf(o.optString("categoria", "ALTRO")),
                dataPrimaRata = if (o.isNull("dataPrimaRata")) null else LocalDate.parse(o.getString("dataPrimaRata")),
                speseIniziali = o.optDouble("speseIniziali", 0.0),
                speseRata = o.optDouble("speseRata", 0.0),
                variazioni = convertitori.daTestoVariazioni(o.optString("variazioni")),
                versamenti = convertitori.daTestoVersamenti(o.optString("versamenti")),
                archiviata = o.optBoolean("archiviata"),
            )
        }
        posizioni.forEach {
            require(it.id > 0 && it.capitale > 0 && it.capitale.isFinite() && it.durataMesi in 1..Durata.MASSIMO_MESI) {
                "Posizione non valida: ${it.nome}"
            }
        }
        val identificativi = posizioni.map { it.id }.toSet()
        require(identificativi.size == posizioni.size) { "Posizioni duplicate" }
        val pagamenti = radice.getJSONArray("pagamenti").oggetti().map { o ->
            Pagamento(
                posizioneId = o.getLong("posizioneId"),
                numeroRata = o.getInt("numeroRata"),
                dataPagamento = LocalDate.parse(o.getString("dataPagamento")),
                importo = o.getDouble("importo"),
                automatico = o.optBoolean("automatico"),
                parziale = o.optBoolean("parziale"),
                annullato = o.optBoolean("annullato"),
            )
        }
        require(pagamenti.all { it.posizioneId in identificativi && it.numeroRata >= 1 }) { "Pagamenti non validi" }
        Contenuto(posizioni, pagamenti)
    } catch (e: IllegalArgumentException) {
        throw e
    } catch (e: Exception) {
        throw IllegalArgumentException("Il file non è un backup valido", e)
    }

    private fun JSONArray.oggetti(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
}
