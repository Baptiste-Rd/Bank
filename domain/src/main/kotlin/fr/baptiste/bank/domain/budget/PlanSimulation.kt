package fr.baptiste.bank.domain.budget

import fr.baptiste.bank.domain.model.Envelope
import fr.baptiste.bank.domain.model.EnvelopeType
import fr.baptiste.bank.domain.money.Money
import fr.baptiste.bank.domain.money.sumOfMoney
import java.time.YearMonth

/*
 * Dépense habituelle du quotidien : la référence du simulateur d'enveloppes (EnvelopeTrial.kt). La
 * moyenne des mois renseignés choisis (les douze derniers mois terminés au plus ; un mois
 * exceptionnel s'exclut).
 */

/** Dépense du quotidien d'un mois : ce qui est rangé dans les enveloppes du quotidien. */
data class MonthDailySpending(val month: YearMonth, val spent: Money)

/**
 * Dépense du quotidien des [count] derniers mois terminés et renseignés avant [current]
 * (du plus récent au plus ancien). [envelopes] : toutes, archivées comprises.
 */
fun dailySpendingHistory(
    envelopes: List<Envelope>,
    spendings: List<Spending>,
    current: YearMonth,
    trackingStart: YearMonth?,
    count: Int = 12,
    excluded: Set<YearMonth> = emptySet(),
): List<MonthDailySpending> {
    val dailyIds = envelopes.filter { it.type == EnvelopeType.DAILY }.map { it.id }.toSet()
    return (1..count)
        .map { current.minusMonths(it.toLong()) }
        .filter { (trackingStart == null || !it.isBefore(trackingStart)) && it !in excluded }
        .map { month ->
            MonthDailySpending(
                month,
                spendings.filter { it.envelopeId in dailyIds && YearMonth.from(it.date) == month }.sumOfMoney { it.amount },
            )
        }
}

/** Moyenne des mois retenus, ou null s'il n'y en a aucun. */
fun List<MonthDailySpending>.average(): Money? =
    if (isEmpty()) null else sumOfMoney { it.spent }.divideFloor(size.toLong())
