package fr.baptiste.bank.domain.budget

import fr.baptiste.bank.domain.model.Envelope
import fr.baptiste.bank.domain.model.EnvelopeType
import fr.baptiste.bank.domain.money.Money
import fr.baptiste.bank.domain.money.sumOfMoney
import java.time.LocalDate

/*
 * Le simulateur d'enveloppes (« Essayer un plan », lot S1, décision D12). Le mois est recalculé par
 * les fonctions mêmes de l'app (dashboardAt) sur une copie des données où les montants essayés
 * remplacent les vrais : ce que montre le panneau est ce que montrerait l'app une fois appliqué.
 * Les montants sont ceux que les calculs voient : un parent y est ramené à sa part propre.
 */

/**
 * Un essai : de nouveaux montants (part propre, dans le rythme de l'enveloppe) et des enveloppes
 * ajoutées (identifiant 0, numérotées pour le calcul seulement).
 */
data class EnvelopeTrial(
    val amounts: Map<Long, Money> = emptyMap(),
    val added: List<Envelope> = emptyList(),
)

/**
 * Le mois de l'essai.
 *
 * @property wanted épargne voulue : la part du mois des enveloppes d'épargne.
 * @property daily budget du quotidien.
 * @property today ce qui reste à dépenser aujourd'hui (I4).
 * @property dailyEnvelopes part du mois des enveloppes du quotidien.
 * @property expected dépense attendue au quotidien par mois : l'habituelle, plus ce que l'essai
 *   change sur les enveloppes du quotidien (on suppose qu'on les tient) ; null sans historique.
 * @property monthlySavings ce qui serait vraiment épargné par mois : l'épargne voulue plus ce que
 *   le quotidien ne dépense pas d'habitude ; null sans historique.
 * @property ownAmounts montants vus par les calculs après l'essai (un parent perd ce que gagne son enfant).
 */
data class TrialResult(
    val wanted: Money,
    val daily: Money,
    val today: Money,
    val dailyEnvelopes: Money,
    val expected: Money?,
    val monthlySavings: Money?,
    val ownAmounts: Map<Long, Money>,
) {
    /** Ce qui manque par mois pour atteindre l'épargne voulue (positif), ou null. */
    val gap: Money? get() = monthlySavings?.let { wanted - it }
}

/** Identifiant de calcul des enveloppes ajoutées : négatif, jamais en base. */
private fun addedId(index: Int): Long = -1L - index

/** Les données de [today] avec l'essai appliqué, comme les enregistrerait l'app. */
fun BudgetData.tried(trial: EnvelopeTrial, today: LocalDate): BudgetData {
    val ids = envelopes.map { it.id }.toSet()
    // Un enfant qui change prend sur la part propre de son parent, dont le total ne bouge pas.
    val parentShift = mutableMapOf<Long, Money>()
    for ((id, amount) in trial.amounts) {
        val child = envelopes.firstOrNull { it.id == id } ?: continue
        val parent = child.parentId?.takeIf { it in ids && it !in trial.amounts } ?: continue
        val parentEnvelope = envelopes.first { it.id == parent }
        val shift = (amount - child.amount).convert(from = child.frequency, to = parentEnvelope.frequency)
        parentShift[parent] = (parentShift[parent] ?: Money.ZERO) + shift
    }
    fun newAmount(envelope: Envelope): Money? = trial.amounts[envelope.id]
        ?: parentShift[envelope.id]?.let { (envelope.amount - it).let { own -> if (own.isNegative) Money.ZERO else own } }
    var allocs = allocations
    val changed = envelopes.map { envelope ->
        val amount = newAmount(envelope) ?: return@map envelope
        val current = envelope.currentPeriodWithAmount(today, amount)
        if (current != null) allocs = allocs + ((envelope.id to current.key) to current.amount)
        envelope.copy(
            amount = amount,
            firstAmount = null,
            periods = envelope.periods.map { if (it.key == current?.key) current else it },
        )
    }
    val added = trial.added.mapIndexed { index, envelope ->
        envelope.copy(id = addedId(index), start = envelope.start ?: today.withDayOfMonth(1))
    }
    return copy(envelopes = changed + added, allocations = allocs)
}

/**
 * Le mois de [today] si l'essai était appliqué. [usual] : dépense habituelle du quotidien par mois
 * (moyenne des mois terminés retenus), null sans historique.
 */
fun simulateTrial(data: BudgetData, today: LocalDate, trial: EnvelopeTrial, usual: Money?): TrialResult {
    val before = dashboardAt(data, today)
    val triedData = data.tried(trial, today)
    val after = dashboardAt(triedData, today)
    fun dailyShares(board: Dashboard) = board.envelopes
        .filter { it.envelope.type == EnvelopeType.DAILY && !it.stopped }
        .sumOfMoney { it.monthlyShare }
    val dailyEnvelopes = dailyShares(after)
    val expected = usual?.let { (it + dailyEnvelopes - dailyShares(before)).let { e -> if (e.isNegative) Money.ZERO else e } }
    val wanted = after.savings.target
    return TrialResult(
        wanted = wanted,
        daily = after.dailyBudget,
        today = after.dailyAllowance.remainingToday,
        dailyEnvelopes = dailyEnvelopes,
        expected = expected,
        monthlySavings = expected?.let { wanted + after.dailyBudget - it },
        ownAmounts = triedData.envelopes.associate { it.id to it.amount },
    )
}
