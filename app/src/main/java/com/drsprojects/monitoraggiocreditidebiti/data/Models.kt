package com.drsprojects.monitoraggiocreditidebiti.data

import androidx.annotation.Keep
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import java.time.LocalDate

/**
 * DEBT = money I have to pay back, CREDIT = money owed to me.
 *
 * Kept: it is an argument of the navigation routes, which look the class up by its name,
 * and R8 renames it in the release build (the app crashed on startup).
 */
@Keep
enum class PositionType { DEBT, CREDIT }

/** Stored by name: new values can be added without a database migration. */
enum class Category {
    MORTGAGE,
    CAR,
    PERSONAL_LOAN,
    SALARY_BACKED_LOAN,
    CREDIT_CARD,
    INSTALLMENT_PURCHASE,
    ELECTRONICS,
    FURNITURE,
    TRAVEL,
    FAMILY_LOAN,
    EDUCATION,
    HEALTH,
    HOME_IMPROVEMENT,
    BUSINESS,
    TAXES,
    FRIEND_LOAN,
    INSTALLMENT_SALE,
    RENT,
    ADVANCED_EXPENSES,
    OTHER,
    ;

    companion object {
        /** What one usually owes: loans and purchases in installments. */
        private val forDebts = listOf(
            MORTGAGE, CAR, PERSONAL_LOAN, SALARY_BACKED_LOAN, CREDIT_CARD, INSTALLMENT_PURCHASE, FURNITURE,
            ELECTRONICS, TRAVEL, FAMILY_LOAN, EDUCATION, HEALTH, HOME_IMPROVEMENT, BUSINESS, TAXES, OTHER,
        )

        /** What one is owed: few cases, and rarely the ones of debts (nobody lends a mortgage). */
        private val forCredits = listOf(
            FAMILY_LOAN, FRIEND_LOAN, BUSINESS, INSTALLMENT_SALE, RENT, ADVANCED_EXPENSES, OTHER,
        )

        /** Categories offered for a loan of this type, in the order of the picker. */
        fun offeredFor(type: PositionType): List<Category> =
            if (type == PositionType.DEBT) forDebts else forCredits
    }
}

/** What happens to the schedule after an extra repayment. */
enum class PrepaymentEffect { REDUCE_TERM, REDUCE_PAYMENT }

/** New nominal rate applying from a given installment (variable or mixed rate). */
data class RateChange(val fromInstallment: Int, val annualRate: Double)

/** Extra repayment of principal, partial or in full. */
data class Prepayment(
    val date: LocalDate,
    val amount: Double,
    val effect: PrepaymentEffect,
    /** The first installment it can change: the ones already paid that day stay as they were, even if due later. */
    val fromInstallment: Int = 1,
) {
    /** Whether it comes before the installment [number], due on [dueDate], and so changes it. */
    fun changes(number: Int, dueDate: LocalDate): Boolean = date < dueDate && fromInstallment <= number
}

/**
 * A loan taken (debt) or granted (credit).
 * Only input data is stored: installments, schedule and balance are computed by
 * [com.drsprojects.monitoraggiocreditidebiti.domain.Amortization].
 */
@Entity(tableName = "positions")
data class Position(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: PositionType,
    val name: String,
    val counterparty: String,
    val principal: Double,
    /** Initial nominal annual rate in percent, e.g. 3.5 */
    val annualRate: Double,
    val termMonths: Int,
    /** Disbursement date. */
    val startDate: LocalDate,
    val notes: String = "",
    /** If true, installments are recorded as paid when they fall due. */
    @ColumnInfo(defaultValue = "0") val autoPay: Boolean = false,
    @ColumnInfo(defaultValue = "OTHER") val category: Category = Category.OTHER,
    /** First installment due date; null = one month after disbursement. */
    val firstDueDate: LocalDate? = null,
    /** Fees paid at disbursement, used for the APRC. */
    @ColumnInfo(defaultValue = "0") val upfrontFees: Double = 0.0,
    /** Fixed fee added to every installment (collection, insurance). */
    @ColumnInfo(defaultValue = "0") val installmentFee: Double = 0.0,
    @ColumnInfo(defaultValue = "") val rateChanges: List<RateChange> = emptyList(),
    @ColumnInfo(defaultValue = "") val prepayments: List<Prepayment> = emptyList(),
    /** Set aside: hidden from the active lists and deletable only from the archive. */
    @ColumnInfo(defaultValue = "0") val archived: Boolean = false,
    /**
     * Which of [REMINDER_LEADS] notify this loan, one bit each (bit i = REMINDER_LEADS[i]);
     * null = the setting of the app, 0 = no reminders for this loan.
     * Use [reminderLeads] and [maskOf] instead of reading the bits.
     */
    @ColumnInfo(name = "reminderDays") val reminderMask: Int? = null,
) {
    /** Days before each due date at which this loan is notified; null = the setting of the app. */
    val reminderLeads: List<Int>? get() = leadsOf(reminderMask)

    /** True when the user turned the reminders of this loan off. */
    val remindersOff: Boolean get() = reminderLeads?.isEmpty() == true

    companion object {
        /** Lead times that can be chosen for a single loan. */
        val REMINDER_LEADS = listOf(1, 3, 7)

        /** The lead times of a stored value (null = the setting of the app, empty = off). */
        fun leadsOf(mask: Int?): List<Int>? = mask?.let {
            REMINDER_LEADS.filterIndexed { index, _ -> it > 0 && it and (1 shl index) != 0 }
        }

        /** The stored value for these lead times (null = the setting of the app, empty = off). */
        fun maskOf(leads: Collection<Int>?): Int? = leads?.let {
            REMINDER_LEADS.indices.sumOf { index -> if (REMINDER_LEADS[index] in it) 1 shl index else 0 }
        }
    }
}

/** Recorded state of an installment: paid (debt) or received (credit), partial or voided. */
@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = Position::class,
            parentColumns = ["id"],
            childColumns = ["positionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["positionId", "installmentNumber"], unique = true)],
)
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val positionId: Long,
    val installmentNumber: Int,
    val paidOn: LocalDate,
    val amount: Double,
    /** Recorded by the app on the due date, not by the user. */
    @ColumnInfo(defaultValue = "0") val automatic: Boolean = false,
    /** Amount lower than the installment: the installment stays open. */
    @ColumnInfo(defaultValue = "0") val partial: Boolean = false,
    /** The user marked the installment as unpaid: automatic recording respects it. */
    @ColumnInfo(defaultValue = "0") val voided: Boolean = false,
)

/** A regular monthly income of the user (salary, pension...), used to weigh installments. */
@Entity(tableName = "incomes")
data class Income(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val monthlyAmount: Double,
)

/** Unit of the billing period of a subscription. */
enum class BillingUnit { WEEK, MONTH, YEAR }

/**
 * A recurring payment (streaming, gym, insurance...). It repeats every [periodCount] [periodUnit]s
 * starting from [renewalDate]; the next renewal is computed from today, so it never needs updating.
 */
@Entity(tableName = "subscriptions")
data class Subscription(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Amount charged at every renewal. */
    val amount: Double,
    val periodCount: Int,
    val periodUnit: BillingUnit,
    /** A date on which the subscription renews (past or future): the other renewals follow from it. */
    val renewalDate: LocalDate,
    val notes: String,
)

/** A file (contract, receipt...) copied into the app's private storage and linked to a position. */
@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(
            entity = Position::class,
            parentColumns = ["id"],
            childColumns = ["positionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["positionId"])],
)
data class Attachment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val positionId: Long,
    /** Name shown to the user. */
    val name: String,
    val mimeType: String,
    /** File name inside the attachments folder of the app. */
    val fileName: String,
)

class Converters {
    @TypeConverter
    fun fromEpochDay(value: Long?): LocalDate? = value?.let { LocalDate.ofEpochDay(it) }

    @TypeConverter
    fun toEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    // Short lists are stored as text: "installment:rate;..." and "day:amount:EFFECT;...".

    @TypeConverter
    fun rateChangesToText(list: List<RateChange>): String =
        list.joinToString(";") { "${it.fromInstallment}:${it.annualRate}" }

    @TypeConverter
    fun textToRateChanges(text: String): List<RateChange> =
        text.split(';').filter { it.isNotBlank() }.map {
            val parts = it.split(':')
            RateChange(parts[0].toInt(), parts[1].toDouble())
        }

    @TypeConverter
    fun prepaymentsToText(list: List<Prepayment>): String =
        list.joinToString(";") { "${it.date.toEpochDay()}:${it.amount}:${it.effect.name}:${it.fromInstallment}" }

    @TypeConverter
    fun textToPrepayments(text: String): List<Prepayment> =
        text.split(';').filter { it.isNotBlank() }.map {
            val parts = it.split(':')
            Prepayment(
                LocalDate.ofEpochDay(parts[0].toLong()),
                parts[1].toDouble(),
                PrepaymentEffect.valueOf(parts[2]),
                // Not there in what was saved up to version 1.6.0.
                fromInstallment = parts.getOrNull(3)?.toInt() ?: 1,
            )
        }
}
