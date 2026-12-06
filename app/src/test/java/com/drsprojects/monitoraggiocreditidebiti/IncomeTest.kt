package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.Backup
import com.drsprojects.monitoraggiocreditidebiti.data.Income
import com.drsprojects.monitoraggiocreditidebiti.data.Position
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import com.drsprojects.monitoraggiocreditidebiti.domain.Analytics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class IncomeTest {

    private val today = LocalDate.of(2025, 3, 1)

    private fun debt(id: Long, principal: Double, archived: Boolean = false) = Position(
        id = id,
        type = PositionType.DEBT,
        name = "Debt $id",
        counterparty = "Bank",
        principal = principal,
        annualRate = 0.0,
        termMonths = 12,
        startDate = LocalDate.of(2025, 1, 1),
        archived = archived,
    )

    private val incomes = listOf(Income(name = "Salary", monthlyAmount = 1500.0), Income(name = "Pension", monthlyAmount = 500.0))

    @Test
    fun installmentsAreWeighedOnTheTotalIncome() {
        val load = Analytics.incomeLoad(listOf(debt(1, 1200.0), debt(2, 2400.0)), emptyList(), incomes, today)

        assertEquals(2000.0, load.monthlyIncome, 1e-9)
        assertEquals(300.0, load.monthlyInstallments, 1e-9)
        assertEquals(15.0, load.percent!!, 1e-9)
        assertEquals(10.0, load.percentOf(200.0)!!, 1e-9)
        assertEquals(listOf(2L, 1L), load.debts.map { it.first.id }) // largest installment first
    }

    @Test
    fun archivedDebtsAndCreditsDoNotCount() {
        val credit = debt(3, 6000.0).copy(type = PositionType.CREDIT)
        val load = Analytics.incomeLoad(listOf(debt(1, 1200.0, archived = true), credit), emptyList(), incomes, today)
        assertEquals(0.0, load.monthlyInstallments, 1e-9)
    }

    @Test
    fun withoutIncomeThereIsNoPercentage() {
        val load = Analytics.incomeLoad(listOf(debt(1, 1200.0)), emptyList(), emptyList(), today)
        assertNull(load.percent)
    }

    @Test
    fun backupKeepsIncomesAndAcceptsOldFilesWithoutThem() {
        val content = Backup.import(Backup.export(emptyList(), emptyList(), incomes))
        assertEquals(incomes.map { it.name to it.monthlyAmount }, content.incomes.map { it.name to it.monthlyAmount })

        val old = "{\"version\":1,\"positions\":[],\"payments\":[]}"
        assertEquals(emptyList<Income>(), Backup.import(old).incomes)

        val invalid = Backup.export(emptyList(), emptyList(), listOf(Income(name = "x", monthlyAmount = -5.0)))
        assertThrows(IllegalArgumentException::class.java) { Backup.import(invalid) }
    }
}
