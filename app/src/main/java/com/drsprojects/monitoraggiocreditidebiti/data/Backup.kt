package com.drsprojects.monitoraggiocreditidebiti.data

import com.drsprojects.monitoraggiocreditidebiti.domain.Term
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** JSON export and import for app data backup. */
object Backup {

    private const val VERSION = 1

    data class Content(val positions: List<Position>, val payments: List<Payment>)

    fun export(positions: List<Position>, payments: List<Payment>): String {
        val converters = Converters()
        val root = JSONObject().put("version", VERSION)
        root.put(
            "positions",
            JSONArray(
                positions.map { p ->
                    JSONObject()
                        .put("id", p.id)
                        .put("type", p.type.name)
                        .put("name", p.name)
                        .put("counterparty", p.counterparty)
                        .put("principal", p.principal)
                        .put("annualRate", p.annualRate)
                        .put("termMonths", p.termMonths)
                        .put("startDate", p.startDate.toString())
                        .put("notes", p.notes)
                        .put("autoPay", p.autoPay)
                        .put("category", p.category.name)
                        .put("firstDueDate", p.firstDueDate?.toString() ?: JSONObject.NULL)
                        .put("upfrontFees", p.upfrontFees)
                        .put("installmentFee", p.installmentFee)
                        .put("rateChanges", converters.rateChangesToText(p.rateChanges))
                        .put("prepayments", converters.prepaymentsToText(p.prepayments))
                        .put("archived", p.archived)
                },
            ),
        )
        root.put(
            "payments",
            JSONArray(
                payments.map { g ->
                    JSONObject()
                        .put("positionId", g.positionId)
                        .put("installmentNumber", g.installmentNumber)
                        .put("paidOn", g.paidOn.toString())
                        .put("amount", g.amount)
                        .put("automatic", g.automatic)
                        .put("partial", g.partial)
                        .put("voided", g.voided)
                },
            ),
        )
        return root.toString(2)
    }

    /** @throws IllegalArgumentException if file is not a valid backup. */
    fun import(text: String): Content = try {
        val root = JSONObject(text)
        require(root.optInt("version", root.optInt("versione", -1)) == VERSION) { "Unsupported backup version" }
        val converters = Converters()
        val positions = root.getJSONArray(if (root.has("positions")) "positions" else "posizioni").objects().map { o ->
            Position(
                id = o.getLong("id"),
                type = positionType(o.optString("type", o.optString("tipo"))),
                name = o.optString("name", o.optString("nome")),
                counterparty = o.optString("counterparty", o.optString("controparte")),
                principal = if (o.has("principal")) o.getDouble("principal") else o.getDouble("capitale"),
                annualRate = if (o.has("annualRate")) o.getDouble("annualRate") else o.getDouble("tassoAnnuo"),
                termMonths = if (o.has("termMonths")) o.getInt("termMonths") else o.getInt("durataMesi"),
                startDate = LocalDate.parse(o.optString("startDate", o.optString("dataInizio"))),
                notes = o.optString("notes", o.optString("note")),
                autoPay = o.optBoolean("autoPay", o.optBoolean("pagamentoAutomatico")),
                category = category(o.optString("category", o.optString("categoria", "OTHER"))),
                firstDueDate = let {
                    val key = if (o.has("firstDueDate")) "firstDueDate" else "dataPrimaRata"
                    if (o.isNull(key) || !o.has(key)) null else LocalDate.parse(o.getString(key))
                },
                upfrontFees = o.optDouble("upfrontFees", o.optDouble("speseIniziali", 0.0)),
                installmentFee = o.optDouble("installmentFee", o.optDouble("speseRata", 0.0)),
                rateChanges = converters.textToRateChanges(o.optString("rateChanges", o.optString("variazioni"))),
                prepayments = converters.textToPrepayments(
                    o.optString("prepayments", o.optString("versamenti"))
                        .replace(":RIDUCI_DURATA", ":REDUCE_TERM")
                        .replace(":RIDUCI_RATA", ":REDUCE_PAYMENT"),
                ),
                archived = o.optBoolean("archived", o.optBoolean("archiviata")),
            )
        }
        positions.forEach {
            require(it.id > 0 && it.principal > 0 && it.principal.isFinite() && it.termMonths in 1..Term.MAX_MONTHS) {
                "Invalid position: ${it.name}"
            }
        }
        val ids = positions.map { it.id }.toSet()
        require(ids.size == positions.size) { "Duplicate position IDs" }
        val payments = root.getJSONArray(if (root.has("payments")) "payments" else "pagamenti").objects().map { o ->
            Payment(
                positionId = if (o.has("positionId")) o.getLong("positionId") else o.getLong("posizioneId"),
                installmentNumber = if (o.has("installmentNumber")) o.getInt("installmentNumber") else o.getInt("numeroRata"),
                paidOn = LocalDate.parse(o.optString("paidOn", o.optString("dataPagamento"))),
                amount = if (o.has("amount")) o.getDouble("amount") else o.getDouble("importo"),
                automatic = o.optBoolean("automatic", o.optBoolean("automatico")),
                partial = o.optBoolean("partial", o.optBoolean("parziale")),
                voided = o.optBoolean("voided", o.optBoolean("annullato")),
            )
        }
        require(payments.all { it.positionId in ids && it.installmentNumber >= 1 }) { "Invalid payments" }
        Content(positions, payments)
    } catch (e: IllegalArgumentException) {
        throw e
    } catch (e: Exception) {
        throw IllegalArgumentException("File is not a valid backup", e)
    }

    // Version 1 backups made before the English refactor used Italian enum names as well as keys.
    private fun positionType(name: String): PositionType = when (name) {
        "DEBITO" -> PositionType.DEBT
        "CREDITO" -> PositionType.CREDIT
        else -> PositionType.valueOf(name)
    }

    private fun category(name: String): Category = when (name) {
        "MUTUO" -> Category.MORTGAGE
        "PRESTITO_PERSONALE" -> Category.PERSONAL_LOAN
        "ACQUISTO_RATEALE" -> Category.INSTALLMENT_PURCHASE
        "PRESTITO_FAMILIARE" -> Category.FAMILY_LOAN
        "ALTRO" -> Category.OTHER
        else -> Category.valueOf(name)
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
}
