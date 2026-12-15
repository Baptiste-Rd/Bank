package fr.baptiste.bank.domain.budget

import fr.baptiste.bank.domain.model.Envelope
import fr.baptiste.bank.domain.model.EnvelopeType
import fr.baptiste.bank.domain.money.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** Le simulateur d'enveloppes (lot S1, D12) : le mois recalculé comme si le changement était appliqué. */
class EnvelopeTrialTest {

    private val today = LocalDate.of(2026, 12, 15)

    private fun envelope(id: Long, name: String, type: EnvelopeType, euros: Long, parentId: Long? = null) = Envelope(
        id = id,
        name = name,
        type = type,
        frequency = type.defaultFrequency,
        amount = Money.euros(euros),
        status = type.defaultStatus,
        start = today.minusYears(1).withDayOfYear(1),
        parentId = parentId,
    )

    private val loyer = envelope(1, "Loyer", EnvelopeType.FIXED, 700)
    private val precaution = envelope(2, "Précaution", EnvelopeType.SAVINGS, 200)
    private val courses = envelope(3, "Courses", EnvelopeType.DAILY, 400)
    private val sorties = envelope(4, "Sorties", EnvelopeType.DAILY, 50)
    private val cinema = envelope(5, "Cinéma", EnvelopeType.DAILY, 30, parentId = 4)

    private val data = BudgetData(
        envelopes = listOf(loyer, precaution, courses, sorties, cinema),
        allocations = emptyMap(),
        spendings = listOf(Spending(courses.id, today.withDayOfMonth(3), Money.euros(300))),
        transfers = emptyList(),
        inflows = emptyList(),
        salary = null,
        typedIncome = Money.euros(2000),
        trackingStart = null,
    )

    /** Dépense habituelle au quotidien : 900 € par mois. */
    private val usual = Money.euros(900)

    private fun run(trial: EnvelopeTrial) = simulateTrial(data, today, trial, usual)

    @Test
    fun `an empty trial shows the figures of the app`() {
        val board = dashboardAt(data, today)
        val result = run(EnvelopeTrial())
        assertEquals(board.dailyBudget, result.daily)
        assertEquals(board.dailyAllowance.remainingToday, result.today)
        assertEquals(board.savings.target, result.wanted)
        // 2 000 − 700 − 200 = 1 100 € pour le quotidien ; 900 € dépensés d'habitude : 200 + 200 = 400 €.
        assertEquals(Money.euros(1100), result.daily)
        assertEquals(Money.euros(400), result.monthlySavings)
    }

    @Test
    fun `saving 100 euros more takes them from the daily budget, not from nowhere`() {
        val result = run(EnvelopeTrial(amounts = mapOf(precaution.id to Money.euros(300))))
        assertEquals(Money.euros(300), result.wanted)
        assertEquals(Money.euros(1000), result.daily)
        // Ce qu'on épargne vraiment ne change pas tant que la dépense ne change pas.
        assertEquals(Money.euros(400), result.monthlySavings)
        // 400 € épargnés pour 300 € voulus : rien ne manque, 100 € de marge.
        assertEquals(Money.euros(-100), result.gap)
    }

    @Test
    fun `keeping a lower daily envelope raises the savings`() {
        val result = run(EnvelopeTrial(amounts = mapOf(courses.id to Money.euros(300))))
        assertEquals(Money.euros(1100), result.daily)
        assertEquals(Money.euros(800), result.expected)
        assertEquals(Money.euros(500), result.monthlySavings)
    }

    @Test
    fun `a new savings envelope counts like the others`() {
        val retraite = envelope(0, "Retraite", EnvelopeType.SAVINGS, 100)
        val result = run(EnvelopeTrial(added = listOf(retraite)))
        assertEquals(Money.euros(300), result.wanted)
        assertEquals(Money.euros(1000), result.daily)
    }

    @Test
    fun `a child envelope takes its new amount from its parent, as saving it would`() {
        val result = run(EnvelopeTrial(amounts = mapOf(cinema.id to Money.euros(40))))
        // Sorties garde son total (50 + 30 = 80 €) : sa part propre passe à 40 €.
        assertEquals(Money.euros(40), result.ownAmounts.getValue(sorties.id))
        // Le quotidien en enveloppes ne bouge pas : 400 + 40 + 40 = 480 €, comme avant (400 + 50 + 30).
        assertEquals(Money.euros(480), result.dailyEnvelopes)
    }

    @Test
    fun `without spending history there is no forecast`() {
        val result = simulateTrial(data, today, EnvelopeTrial(), usual = null)
        assertNull(result.monthlySavings)
        assertNull(result.gap)
    }
}
