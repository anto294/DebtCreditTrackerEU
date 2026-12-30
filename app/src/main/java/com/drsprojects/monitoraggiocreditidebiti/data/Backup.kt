package com.drsprojects.monitoraggiocreditidebiti.data

import com.drsprojects.monitoraggiocreditidebiti.domain.Term
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.LocalDate
import java.util.Currency

/** JSON export and import for app data backup. */
object Backup {

    private const val VERSION = 1
    const val MAX_PERIOD_COUNT = 999

    /** Currency of backups made before the currency could be chosen. */
    const val DEFAULT_CURRENCY = "EUR"

    /** A real backup is a few hundred KB: anything bigger is not one and must not exhaust the memory. */
    const val MAX_BYTES = 20 * 1024 * 1024

    /** Highest nominal annual rate (in percent) accepted from a file. */
    private const val MAX_RATE = 1000.0

    /** Highest amount, typed or read from a file: beyond it the sums would lose the cents and then overflow. */
    const val MAX_AMOUNT = 1_000_000_000_000.0

    /** The years the calendar of the app can show: opening it on another one would close the app. */
    private val YEARS = 1900..2100

    /** Reads a backup file, refusing the ones bigger than [maxBytes]. @throws IllegalArgumentException if too big. */
    fun read(input: InputStream, maxBytes: Int = MAX_BYTES): String {
        val output = ByteArrayOutputStream()
        val chunk = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val count = input.read(chunk)
            if (count < 0) break
            total += count
            require(total <= maxBytes) { "Backup file too large" }
            output.write(chunk, 0, count)
        }
        return output.toString(Charsets.UTF_8.name())
    }

    data class Content(
        val positions: List<Position>,
        val payments: List<Payment>,
        val incomes: List<Income> = emptyList(),
        val subscriptions: List<Subscription> = emptyList(),
        val currency: String = DEFAULT_CURRENCY,
    )

    fun export(
        positions: List<Position>,
        payments: List<Payment>,
        incomes: List<Income> = emptyList(),
        subscriptions: List<Subscription> = emptyList(),
        currency: String = DEFAULT_CURRENCY,
    ): String {
        val converters = Converters()
        val root = JSONObject().put("version", VERSION).put("currency", currency)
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
                        .put("reminderLeads", p.reminderLeads?.let { JSONArray(it) } ?: JSONObject.NULL)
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
                reminderMask = if (o.isNull("reminderLeads")) {
                    null
                } else {
                    val leads = o.getJSONArray("reminderLeads")
                    // An unknown lead time is a corrupt file, not something to drop silently.
                    require((0 until leads.length()).all { leads.getInt(it) in Position.REMINDER_LEADS }) {
                        "Invalid reminder: ${o.optString("name")}"
                    }
                    Position.maskOf((0 until leads.length()).map { leads.getInt(it) })
                },
            )
        }
        positions.forEach {
            require(it.id > 0 && it.principal > 0 && it.principal <= MAX_AMOUNT && it.termMonths in 1..Term.MAX_MONTHS) {
                "Invalid position: ${it.name}"
            }
            val dates = listOfNotNull(it.startDate, it.firstDueDate) + it.prepayments.map { prepayment -> prepayment.date }
            require(dates.all { date -> date.year in YEARS }) { "Invalid date: ${it.name}" }
            // The schedule is computed from these numbers: a NaN or an absurd value would break every screen.
            require(
                it.annualRate.inRange(0.0, MAX_RATE) &&
                    it.upfrontFees.inRange(0.0, MAX_AMOUNT) &&
                    it.installmentFee.inRange(0.0, MAX_AMOUNT) &&
                    it.rateChanges.all { change ->
                        change.fromInstallment >= 1 && change.annualRate.inRange(0.0, MAX_RATE)
                    } &&
                    it.prepayments.all { prepayment ->
                        prepayment.amount > 0 && prepayment.amount <= MAX_AMOUNT && prepayment.fromInstallment >= 1
                    },
            ) { "Invalid position: ${it.name}" }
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
        require(
            payments.all {
                it.positionId in ids && it.installmentNumber >= 1 && it.amount.inRange(0.0, Double.MAX_VALUE) &&
                    it.paidOn.year in YEARS
            },
        ) { "Invalid payments" }
        // Backups made before incomes existed have no "incomes" key.
        val incomes = root.optJSONArray("incomes")?.objects().orEmpty().map { o ->
            Income(name = o.getString("name"), monthlyAmount = o.getDouble("monthlyAmount"))
        }
        require(incomes.all { it.monthlyAmount > 0 && it.monthlyAmount <= MAX_AMOUNT }) { "Invalid incomes" }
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
        require(
            subscriptions.all {
                it.amount.inRange(0.0, MAX_AMOUNT) && it.periodCount in 1..MAX_PERIOD_COUNT && it.renewalDate.year in YEARS
            },
        ) { "Invalid subscriptions" }
        // Backups made before the currency could be chosen are in euro.
        val currency = root.optString("currency", DEFAULT_CURRENCY)
        Currency.getInstance(currency) // throws IllegalArgumentException for an unknown code
        Content(positions, payments, incomes, subscriptions, currency)
    } catch (e: IllegalArgumentException) {
        throw e
    } catch (e: Exception) {
        throw IllegalArgumentException("File is not a valid backup", e)
    }

    private fun Double.inRange(min: Double, max: Double) = isFinite() && this in min..max

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
}
