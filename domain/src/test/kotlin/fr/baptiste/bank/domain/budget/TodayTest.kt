package fr.baptiste.bank.domain.budget

import fr.baptiste.bank.domain.money.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** Le grand chiffre « Aujourd'hui » du Résumé (L2, décision D3). */
class TodayTest {

    // 16 jours restants le 15 novembre : 320 € à répartir donnent 20 € par jour.
    private val today = LocalDate.of(2026, 11, 15)

    private fun allowance(spentToday: Long, budget: Long = 320, date: LocalDate = today) = dailyAllowance(
        monthlyDailyBudget = Money.euros(budget),
        spentBeforeToday = Money.ZERO,
        spentToday = Money.euros(spentToday),
        today = date,
    )

    @Test
    fun `I4 today is the share of the day minus the purchases of the day`() {
        val result = allowance(spentToday = 12)
        assertEquals(Money.euros(20), result.allowance)
        assertEquals(Money.euros(8), result.remainingToday)
    }

    @Test
    fun `I4 a second purchase in the day does not change the share of the day`() {
        assertEquals(allowance(spentToday = 12).allowance, allowance(spentToday = 30).allowance)
        assertEquals(Money.euros(-10), allowance(spentToday = 30).remainingToday)
    }

    @Test
    fun `an overrun today is spread over the days left after today`() {
        // 320 − 30 = 290 € pour les 15 jours suivants : 19,33 € par jour, au centime inférieur.
        assertEquals(Money(1933), allowance(spentToday = 30).tomorrowAllowance)
    }

    @Test
    fun `on the last day of the month there is no tomorrow`() {
        assertNull(allowance(spentToday = 30, budget = 20, date = LocalDate.of(2026, 11, 30)).tomorrowAllowance)
    }
}
