package com.drsprojects.monitoraggiocreditidebiti.data

import com.drsprojects.monitoraggiocreditidebiti.domain.Term
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** JSON export and import for app data backup. */
object Backup {

    private const val VERSION = 1
    const val MAX_PERIOD_COUNT = 999

    data class Content(
        val positions: List<Position>,
        val payments: List<Payment>,
        val incomes: List<Income> = emptyList(),
        val subscriptions: List<Subscription> = emptyList(),
    )

    fun export(
        positions: List<Position>,
        payments: List<Payment>,
        incomes: List<Income> = emptyList(),
        subscriptions: List<Subscription> = emptyList(),
    ): String {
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
        root.put(
            "incomes",
            JSONArray(
                incomes.map {
                    JSONObject().put("name", it.name).put("monthlyAmount", it.monthlyAmount)
                },
            ),
        )
        root.put(
            "subscriptions",
            JSONArray(
                subscriptions.map {
                    JSONObject()
                        .put("name", it.name)
                        .put("amount", it.amount)
                        .put("periodCount", it.periodCount)
                        .put("periodUnit", it.periodUnit.name)
                        .put("renewalDate", it.renewalDate.toString())
                        .put("notes", it.notes)
                },
            ),
        )
        return root.toString(2)
    }

    /** @throws IllegalArgumentException if file is not a valid backup. */
    fun import(text: String): Content = try {
        val root = JSONObject(text)
        require(root.optInt("version", -1) == VERSION) { "Unsupported backup version" }
        val converters = Converters()
        val positions = root.getJSONArray("positions").objects().map { o ->
            Position(
                id = o.getLong("id"),
                type = PositionType.valueOf(o.getString("type")),
                name = o.getString("name"),
                counterparty = o.optString("counterparty"),
                principal = o.getDouble("principal"),
                annualRate = o.getDouble("annualRate"),
                termMonths = o.getInt("termMonths"),
                startDate = LocalDate.parse(o.getString("startDate")),
                notes = o.optString("notes"),
                autoPay = o.optBoolean("autoPay"),
                category = Category.valueOf(o.optString("category", "OTHER")),
                firstDueDate = if (o.isNull("firstDueDate")) {
                    null
                } else {
                    LocalDate.parse(o.getString("firstDueDate"))
                },
                upfrontFees = o.optDouble("upfrontFees", 0.0),
                installmentFee = o.optDouble("installmentFee", 0.0),
                rateChanges = converters.textToRateChanges(o.optString("rateChanges", "")),
                prepayments = converters.textToPrepayments(o.optString("prepayments", "")),
                archived = o.optBoolean("archived"),
            )
        }
        positions.forEach {
            require(it.id > 0 && it.principal > 0 && it.principal.isFinite() && it.termMonths in 1..Term.MAX_MONTHS) {
                "Invalid position: ${it.name}"
            }
        }
        val ids = positions.map { it.id }.toSet()
        require(ids.size == positions.size) { "Duplicate position IDs" }
        val payments = root.getJSONArray("payments").objects().map { o ->
            Payment(
                positionId = o.getLong("positionId"),
                installmentNumber = o.getInt("installmentNumber"),
                paidOn = LocalDate.parse(o.getString("paidOn")),
                amount = o.getDouble("amount"),
                automatic = o.optBoolean("automatic"),
                partial = o.optBoolean("partial"),
                voided = o.optBoolean("voided"),
            )
        }
        require(payments.all { it.positionId in ids && it.installmentNumber >= 1 }) { "Invalid payments" }
        // Backups made before incomes existed have no "incomes" key.
        val incomes = root.optJSONArray("incomes")?.objects().orEmpty().map { o ->
            Income(name = o.getString("name"), monthlyAmount = o.getDouble("monthlyAmount"))
        }
        require(incomes.all { it.monthlyAmount > 0 && it.monthlyAmount.isFinite() }) { "Invalid incomes" }
        // Backups made before subscriptions existed have no "subscriptions" key.
        val subscriptions = root.optJSONArray("subscriptions")?.objects().orEmpty().map { o ->
            Subscription(
                name = o.getString("name"),
                amount = o.getDouble("amount"),
                periodCount = o.getInt("periodCount"),
                periodUnit = BillingUnit.valueOf(o.getString("periodUnit")),
                renewalDate = LocalDate.parse(o.getString("renewalDate")),
                notes = o.optString("notes"),
            )
        }
        require(subscriptions.all { it.amount >= 0 && it.amount.isFinite() && it.periodCount in 1..MAX_PERIOD_COUNT }) {
            "Invalid subscriptions"
        }
        Content(positions, payments, incomes, subscriptions)
    } catch (e: IllegalArgumentException) {
        throw e
    } catch (e: Exception) {
        throw IllegalArgumentException("File is not a valid backup", e)
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
}
