package fr.baptiste.bank.domain.budget

import fr.baptiste.bank.domain.model.Envelope
import fr.baptiste.bank.domain.model.EnvelopeType
import fr.baptiste.bank.domain.money.Money
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class PlanSimulationTest {

    private val today = LocalDate.of(2026, 10, 15)

    private fun envelope(id: Long, type: EnvelopeType, euros: Long) = Envelope(
        id = id,
        name = "E$id",
        type = type,
        frequency = type.defaultFrequency,
        amount = Money.euros(euros),
        status = type.defaultStatus,
    )

    private val courses = envelope(1, EnvelopeType.DAILY, 400)
    private val pret = envelope(2, EnvelopeType.FIXED, 400)
    private val epargne = envelope(3, EnvelopeType.SAVINGS, 300)
    // Salaire 2 400 € : quotidien 2 400 − 400 − 300 = 1 700 €.
    private val board = computeDashboard(listOf(courses, pret, epargne), emptyMap(), emptyList(), Money.euros(2400), today)

    @Test
    fun `the reference is the daily spending of finished tracked months`() {
        val spendings = listOf(
            Spending(courses.id, LocalDate.of(2026, 9, 3), Money.euros(600)),
            Spending(courses.id, LocalDate.of(2026, 8, 3), Money.euros(800)),
            Spending(pret.id, LocalDate.of(2026, 9, 5), Money.euros(400)),
            Spending(courses.id, LocalDate.of(2026, 7, 3), Money.euros(999)),
            Spending(courses.id, LocalDate.of(2026, 10, 3), Money.euros(50)),
        )
        // Suivi depuis août : juillet n'est pas renseigné ; octobre n'est pas terminé.
        val history = dailySpendingHistory(listOf(courses, pret, epargne), spendings, YearMonth.of(2026, 10), YearMonth.of(2026, 8))
        assertEquals(listOf(YearMonth.of(2026, 9), YearMonth.of(2026, 8)), history.map { it.month })
        assertEquals(Money.euros(700), history.average())
        assertEquals(null, emptyList<MonthDailySpending>().average())
    }
}
