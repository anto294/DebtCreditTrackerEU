package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.annotation.StringRes
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.Category
import com.drsprojects.monitoraggiocreditidebiti.data.PrepaymentEffect
import com.drsprojects.monitoraggiocreditidebiti.domain.PositionOrder
import com.drsprojects.monitoraggiocreditidebiti.domain.TermUnit

/** "Mortgage · Bank": only the parts that are there, as the counterparty is optional. */
fun joinParts(vararg parts: String): String = parts.filter { it.isNotBlank() }.joinToString(" · ")

/** Translated labels of the enums: translation happens only in the UI layer. */

val Category.labelRes: Int
    @StringRes get() = when (this) {
        Category.MORTGAGE -> R.string.cat_mortgage
        Category.CAR -> R.string.cat_car
        Category.PERSONAL_LOAN -> R.string.cat_personal_loan
        Category.SALARY_BACKED_LOAN -> R.string.cat_salary_backed_loan
        Category.CREDIT_CARD -> R.string.cat_credit_card
        Category.INSTALLMENT_PURCHASE -> R.string.cat_hire_purchase
        Category.FURNITURE -> R.string.cat_furniture
        Category.ELECTRONICS -> R.string.cat_electronics
        Category.TRAVEL -> R.string.cat_travel
        Category.FAMILY_LOAN -> R.string.cat_family_loan
        Category.EDUCATION -> R.string.cat_education
        Category.HEALTH -> R.string.cat_health
        Category.HOME_IMPROVEMENT -> R.string.cat_home_improvement
        Category.BUSINESS -> R.string.cat_business
        Category.TAXES -> R.string.cat_taxes
        Category.FRIEND_LOAN -> R.string.cat_friend_loan
        Category.INSTALLMENT_SALE -> R.string.cat_installment_sale
        Category.RENT -> R.string.cat_rent
        Category.ADVANCED_EXPENSES -> R.string.cat_advanced_expenses
        Category.OTHER -> R.string.cat_other
    }

val PrepaymentEffect.labelRes: Int
    @StringRes get() = when (this) {
        PrepaymentEffect.REDUCE_TERM -> R.string.shorter_term
        PrepaymentEffect.REDUCE_PAYMENT -> R.string.lower_payment
    }

val TermUnit.labelRes: Int
    @StringRes get() = when (this) {
        TermUnit.MONTHS -> R.string.months
        TermUnit.YEARS -> R.string.years
    }

val PositionOrder.labelRes: Int
    @StringRes get() = when (this) {
        PositionOrder.NEXT_DUE -> R.string.sort_next_due
        PositionOrder.BALANCE -> R.string.sort_balance
        PositionOrder.NAME -> R.string.sort_name
    }

val ThemeMode.labelRes: Int
    @StringRes get() = when (this) {
        ThemeMode.SYSTEM -> R.string.system
        ThemeMode.LIGHT -> R.string.light
        ThemeMode.DARK -> R.string.dark
    }

val ColorPalette.labelRes: Int
    @StringRes get() = when (this) {
        ColorPalette.GREEN -> R.string.green
        ColorPalette.BLUE -> R.string.blue
        ColorPalette.PURPLE -> R.string.purple
        ColorPalette.ORANGE -> R.string.orange
        ColorPalette.DYNAMIC -> R.string.dynamic
    }
