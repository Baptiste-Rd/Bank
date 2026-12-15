package fr.baptiste.bank.domain.budget

import fr.baptiste.bank.domain.model.Envelope
import fr.baptiste.bank.domain.model.EnvelopeType
import fr.baptiste.bank.domain.money.Money
import fr.baptiste.bank.domain.money.sumOfMoney
import java.time.LocalDate
import java.time.YearMonth

/*
 * Le simulateur d'enveloppes (« Essayer un plan », lot S1, décision D12). Le mois est recalculé par
 * les fonctions mêmes de l'app (dashboardAt) sur une copie des données où les montants essayés
 * remplacent les vrais : ce que montre le panneau est ce que montrerait l'app une fois appliqué.
 * Les montants sont ceux que les calculs voient : un parent y est ramené à sa part propre.
 */

/**
 * Un essai : de nouveaux montants (part propre, dans le rythme de l'enveloppe, telle que le panneau la montre) et des enveloppes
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
    /** Dépense habituelle au quotidien, sans l'essai ; null sans historique. */
    val usual: Money? = null,
    /** Montants à enregistrer (totaux, parents compris) des enveloppes changées. */
    val totals: Map<Long, Money> = emptyMap(),
    /** La part du jour et le « rattrapé demain » d'Aujourd'hui, comme sur le Résumé (D3). */
    val allowance: Money = Money.ZERO,
    val caughtUpTomorrow: Money? = null,
) {
    /** Ce qui manque par mois pour atteindre l'épargne voulue (positif), ou null. */
    val gap: Money? get() = monthlySavings?.let { wanted - it }
}

/**
 * Ce qu'il faut pour essayer : les données du tableau du jour (parts propres), les enveloppes telles
 * qu'enregistrées (totaux, parents compris), les catégories de l'arbre et le début du suivi.
 */
data class TrialBase(
    val data: BudgetData,
    val raw: List<Envelope>,
    val groups: List<GroupNode>,
    val since: YearMonth?,
)

/** Les données essayées, et les montants à enregistrer (totaux) pour les enveloppes changées. */
data class TriedData(val data: BudgetData, val totals: Map<Long, Money>, val added: List<Envelope>)

/** Identifiant de calcul des enveloppes ajoutées : négatif, jamais en base. */
private fun addedId(index: Int): Long = -1L - index

/** Le nouveau montant d'une enveloppe, comme l'enregistre l'app : la période en cours le reçoit, report gardé. */
private fun Envelope.withAmount(amount: Money, today: LocalDate): Envelope {
    val current = currentPeriodWithAmount(today, amount)
    return copy(amount = amount, periods = if (current == null) periods else periods.map { if (it.key == current.key) current else it })
}

/**
 * L'essai appliqué aux enveloppes enregistrées, par la règle même de l'app : un enfant change son
 * montant ; un parent reçoit sa part propre plus ce que ses enfants couvrent (`childrenAmounts`),
 * des plus profonds aux plus hauts ; la couverture de la période en cours est recalculée comme le
 * fait l'enregistrement ; puis les calculs voient les parts propres (`withOwnAmounts`).
 */
fun TrialBase.tried(trial: EnvelopeTrial, today: LocalDate): TriedData {
    val month = YearMonth.from(today)
    val ids = raw.map { it.id }.toSet()
    val parentOf = raw.associate { it.id to it.parentId?.takeIf { parent -> parent in ids } }
    val parents = parentOf.values.filterNotNull().toSet()
    fun depth(id: Long): Int {
        var level = 0
        var current = parentOf[id]
        while (current != null && level < raw.size) { level++; current = parentOf[current] }
        return level
    }
    var work = raw
    fun replace(id: Long, change: (Envelope) -> Envelope) { work = work.map { if (it.id == id) change(it) else it } }
    trial.amounts.filterKeys { it in ids && it !in parents }.forEach { (id, amount) -> replace(id) { it.withAmount(amount, today) } }
    trial.amounts.filterKeys { it in parents }.keys.sortedByDescending(::depth).forEach { id ->
        val covered = childrenAmounts(work, groups, month, since)[id] ?: Money.ZERO
        replace(id) { it.withAmount(trial.amounts.getValue(id) + covered, today) }
    }
    val added = trial.added.mapIndexed { index, envelope ->
        envelope.copy(id = addedId(index), start = envelope.start ?: today.withDayOfMonth(1))
    }
    // Comme l'enregistrement : la période en cours de chaque enveloppe porte ce que ses enfants couvrent.
    val children = childrenAmounts(work, groups, month, since)
    work = work.map { envelope ->
        if (envelope.archived) return@map envelope
        val current = envelope.periods.firstOrNull { today in it.start..it.endInclusive } ?: return@map envelope
        val target = children[envelope.id] ?: Money.ZERO
        if (current.covered == target) envelope else envelope.copy(periods = envelope.periods.map { if (it.key == current.key) it.copy(covered = target) else it })
    }
    val own = (work + added).withOwnAmounts(groups, month, since).filter { !it.archived || it.retiredOn != null }
    val allocations = data.allocations + work.flatMap { envelope ->
        envelope.periods.map { (envelope.id to it.key) to (it.amount - it.covered).let { left -> if (left.isNegative) Money.ZERO else left } }
    }
    val changed = trial.amounts.keys.filter { it in ids }
    return TriedData(
        data = data.copy(envelopes = own, allocations = allocations),
        totals = changed.associateWith { id -> work.first { it.id == id }.amount },
        added = trial.added,
    )
}

/**
 * Le mois de [today] si l'essai était appliqué. [usual] : dépense habituelle du quotidien par mois
 * (moyenne des mois terminés retenus), null sans historique.
 */
fun simulateTrial(base: TrialBase, today: LocalDate, trial: EnvelopeTrial, usual: Money?): TrialResult {
    val before = dashboardAt(base.data, today)
    val tried = base.tried(trial, today)
    val after = dashboardAt(tried.data, today)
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
        usual = usual,
        monthlySavings = expected?.let { wanted + after.dailyBudget - it },
        ownAmounts = tried.data.envelopes.associate { it.id to it.amount },
        totals = tried.totals,
        allowance = after.dailyAllowance.allowance,
        caughtUpTomorrow = after.dailyAllowance.caughtUpTomorrow,
    )
}
