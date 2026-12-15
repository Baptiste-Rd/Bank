package fr.baptiste.bank.ui

import kotlinx.coroutines.flow.first
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import fr.baptiste.bank.BankApplication
import fr.baptiste.bank.data.BudgetRepository
import fr.baptiste.bank.data.AssistedSortChoice
import fr.baptiste.bank.data.AssistedSortResult
import fr.baptiste.bank.data.MonthSavings
import fr.baptiste.bank.data.UnsortScope
import fr.baptiste.bank.data.YearOverview
import fr.baptiste.bank.data.local.OperationRow
import fr.baptiste.bank.data.local.RuleRow
import fr.baptiste.bank.domain.bank.LabelAlias
import fr.baptiste.bank.domain.bank.SortedLabel
import fr.baptiste.bank.domain.bank.suggestEnvelope
import fr.baptiste.bank.data.local.TransferRow
import fr.baptiste.bank.domain.budget.BalanceSnapshot
import fr.baptiste.bank.domain.budget.CurrentAccountExplained
import fr.baptiste.bank.domain.budget.Dashboard
import fr.baptiste.bank.domain.budget.HoldingAccount
import fr.baptiste.bank.domain.budget.Holdings
import fr.baptiste.bank.domain.model.AccountType
import fr.baptiste.bank.domain.budget.TransferLeg
import fr.baptiste.bank.domain.model.Envelope
import fr.baptiste.bank.domain.money.Money
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import fr.baptiste.bank.domain.budget.YearSpending
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/**
 * ViewModel partagé par les trois onglets. Chaque flux est recalculé dès que la base change :
 * une dépense saisie met à jour l'accueil, la liste des enveloppes et les opérations en même temps.
 */
class BudgetViewModel(private val repository: BudgetRepository) : ViewModel() {

    init {
        // Les dépenses suivent le jour de leur opération (réparation unique des anciennes données).
        // Le passé se fige d'abord (périodes commencées enregistrées), puis chaque dépense rejoint la sienne.
        viewModelScope.launch {
            repository.ensurePeriods()
            repository.realignImputationPeriods()
        }
    }

    /** Salaires possibles lus à la banque, et le salaire confirmé (clé, finance le mois suivant). */
    val salaryCandidates: StateFlow<List<fr.baptiste.bank.domain.budget.SalaryCandidate>> = repository.salaryCandidates.asState(emptyList())
    val salary: StateFlow<Pair<String, Boolean>?> = repository.salary.asState(null)
    val monthIncome: StateFlow<fr.baptiste.bank.domain.budget.MonthIncome?> = repository.monthIncome().asState(null)

    fun confirmSalary(candidate: fr.baptiste.bank.domain.budget.SalaryCandidate?, nextMonth: Boolean) {
        viewModelScope.launch { repository.confirmSalary(candidate, nextMonth) }
    }

    suspend fun envelopeUsage(id: Long): fr.baptiste.bank.data.EnvelopeUsage = repository.envelopeUsage(id)

    fun deleteEnvelope(id: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteEnvelope(id)
            onDone()
        }
    }

    fun envelopePeriods(id: Long): Flow<List<fr.baptiste.bank.data.BudgetRepository.PeriodLine>> = repository.envelopePeriods(id)

    fun setPeriodAmount(id: Long, key: String, amount: Money) {
        viewModelScope.launch { repository.setPeriodAmount(id, key, amount) }
    }

    suspend fun suggestAmount(envelopeId: Long?, category: String?, frequency: fr.baptiste.bank.domain.period.Frequency) =
        repository.suggestAmount(envelopeId, category, frequency)

    suspend fun operationSplit(id: Long): fr.baptiste.bank.data.OperationSplit? = repository.operationSplit(id)

    fun splitOperation(id: Long, parts: List<Pair<fr.baptiste.bank.domain.model.Envelope, Money>>, onDone: (Boolean) -> Unit) {
        viewModelScope.launch { onDone(repository.splitOperation(id, parts)) }
    }

    /** Prépare l'export anonymisé pour Claude (texte JSON). */
    fun exportForClaude(onReady: (String) -> Unit) {
        viewModelScope.launch { onReady(repository.claude.export()) }
    }

    fun parseClaudePlan(reply: String): fr.baptiste.bank.domain.bank.ClaudePlan? = repository.claude.parsePlan(reply)

    suspend fun claudeContext(): fr.baptiste.bank.data.ClaudeBridge.Context = repository.claude.context()

    fun applyClaudePlan(actions: List<fr.baptiste.bank.domain.bank.PlanAction>, onDone: (Int) -> Unit) {
        viewModelScope.launch { onDone(repository.claude.apply(actions)) }
    }

    fun setSalaryNextMonth(nextMonth: Boolean) {
        viewModelScope.launch { repository.setSalaryNextMonth(nextMonth) }
    }

    private fun <T> Flow<T>.asState(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    /** null pendant le premier chargement. */
    val dashboard: StateFlow<Dashboard?> = repository.dashboard().asState(null)

    val envelopes: StateFlow<List<Envelope>> = repository.envelopes.asState(emptyList())

    /** Épargne des 6 derniers mois, le mois en cours en dernier. */
    val savingsHistory: StateFlow<List<MonthSavings>> = repository.savingsHistory().asState(emptyList())

    /*
     * Mois consulté dans les onglets Budget et Épargne. Le mois en cours se calcule à aujourd'hui ;
     * un mois passé, à son dernier jour : ses chiffres sont alors définitifs. L'accueil, lui, reste
     * toujours sur aujourd'hui.
     */
    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()

    private fun YearMonth.referenceDate(): LocalDate =
        if (this == YearMonth.now()) LocalDate.now() else atEndOfMonth()

    @OptIn(ExperimentalCoroutinesApi::class)
    val monthDashboard: StateFlow<Dashboard?> = _selectedMonth
        .flatMapLatest { repository.dashboard(it.referenceDate()) }
        .asState(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val monthSavingsHistory: StateFlow<List<MonthSavings>> = _selectedMonth
        .flatMapLatest { repository.savingsHistory(it.referenceDate()) }
        .asState(emptyList())

    /** Mois précédent ; au plus 36 mois en arrière. */
    fun previousMonth() {
        _selectedMonth.update { if (it > YearMonth.now().minusMonths(36)) it.minusMonths(1) else it }
    }

    /** Année consultée dans la vue à l'année de l'onglet Budget. */
    private val _selectedYear = MutableStateFlow(LocalDate.now().year)
    val selectedYear: StateFlow<Int> = _selectedYear.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val yearOverview: StateFlow<YearOverview?> = _selectedYear
        .flatMapLatest { repository.yearOverview(it) }
        .asState(null)

    fun previousYear() = _selectedYear.update { if (it > LocalDate.now().year - 3) it - 1 else it }

    fun nextYear() = _selectedYear.update { if (it < LocalDate.now().year) it + 1 else it }

    /** Choisit un mois (au plus le mois en cours), depuis l'histogramme de l'année. */
    fun selectMonth(month: YearMonth) {
        _selectedMonth.value = minOf(month, YearMonth.now())
    }

    /** Mois suivant, sans dépasser le mois en cours. */
    fun nextMonth() {
        _selectedMonth.update { if (it < YearMonth.now()) it.plusMonths(1) else it }
    }

    val operations: StateFlow<List<OperationRow>> = repository.recentOperations().asState(emptyList())

    fun searchOperations(query: String) = repository.searchOperations(query)

    /** Les opérations du mois choisi dans la barre des mois (liste de l'onglet Dépenses). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val monthOperations: StateFlow<List<OperationRow>> = _selectedMonth
        .flatMapLatest { repository.monthOperations(it) }
        .asState(emptyList())

    /** « Cumul du mois » du mois choisi, compté comme son total (voir cumulativeByDay). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val monthCumulative: StateFlow<Map<LocalDate, Money>> = _selectedMonth
        .flatMapLatest { repository.monthCumulative(it) }
        .asState(emptyMap())

    /** Dépenses de l'année du mois consulté (vue Mois de l'analyse). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val monthYearSpending: StateFlow<YearSpending?> = _selectedMonth
        .map { it.year }
        .distinctUntilChanged()
        .flatMapLatest { repository.spendingYear(it) }
        .asState(null)

    /** L'année d'avant le mois consulté (moyennes sur 12 mois glissants). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val monthPreviousYearSpending: StateFlow<YearSpending?> = _selectedMonth
        .map { it.year - 1 }
        .distinctUntilChanged()
        .flatMapLatest { repository.spendingYear(it) }
        .asState(null)

    /** Dépenses de l'année consultée (vue Année de l'analyse). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val yearSpending: StateFlow<YearSpending?> = _selectedYear
        .flatMapLatest { repository.spendingYear(it) }
        .asState(null)

    /** Dépense du quotidien des derniers mois terminés : la référence du simulateur. */
    val dailySpendingHistory: StateFlow<List<fr.baptiste.bank.domain.budget.MonthDailySpending>?> =
        repository.dailySpendingHistory().asState(null)

    /** Données du tableau du jour, pour le simulateur d'enveloppes. */
    val todayData: StateFlow<fr.baptiste.bank.domain.budget.BudgetData?> = repository.todayData().asState(null)

    /** Applique un essai du simulateur : un seul changement, un seul « Annuler ». */
    fun applyTrial(amounts: Map<Long, Money>, added: List<Envelope>) = perform { repository.applyTrial(amounts, added) }

    /** Dépenses qui reviennent chaque mois (abonnements, forfaits). */
    val recurringExpenses: StateFlow<List<fr.baptiste.bank.domain.budget.RecurringExpense>> =
        repository.recurringExpenses().asState(emptyList())

    /** Avis de Claude gardé avec un mois. */
    fun monthReview(month: YearMonth): Flow<String?> = repository.monthReview(month)

    fun monthOutflows(month: YearMonth): Flow<List<fr.baptiste.bank.domain.budget.Outflow>> = repository.monthOutflows(month)

    fun saveMonthReview(month: YearMonth, text: String?) = perform { repository.setMonthReview(month, text) }

    /** Rattrapage d'une provision à partir de [from]. */
    fun startFunding(envelopeId: Long, from: YearMonth) {
        viewModelScope.launch { repository.startFunding(envelopeId, from) }
    }

    /** Opérations d'une enveloppe sur un mois, pour la descente de l'analyse. */
    fun envelopeMonthOperations(envelopeId: Long, month: YearMonth): Flow<List<OperationRow>> =
        repository.envelopeMonthOperations(envelopeId, month)

    /** Opérations d'une enveloppe sur une période (fiche d'enveloppe). */
    fun envelopeOperations(envelopeId: Long, periodKey: String): Flow<List<OperationRow>> =
        repository.envelopeOperations(envelopeId, periodKey)

    /** Salaire du mois en cours : celui du tableau du jour (un seul calcul, voir BudgetData.incomeOf). */
    val monthlyIncome: StateFlow<Money?> = dashboard.map { it?.income }.asState(null)

    val transferJournal: StateFlow<List<TransferRow>> = repository.transferJournal().asState(emptyList())

    fun addTransfers(legs: List<TransferLeg>, envelopeId: Long, incoming: Boolean, reason: String?) =
        perform { repository.addTransfers(legs, envelopeId, incoming, reason) }

    fun cancelTransfer(id: Long) = perform { repository.cancelTransfer(id) }

    /** Bilan du mois précédent, rappelé sur le Résumé la première semaine (null sinon). */
    val previousMonthRecap: StateFlow<fr.baptiste.bank.data.MonthSavings?> = repository.previousMonthRecap().asState(null)

    fun dismissRecap() = perform { repository.dismissRecap() }

    /** Mois écartés des moyennes : leur bilan porte « Hors référence ». */
    val excludedMonths: StateFlow<Set<YearMonth>> = repository.excludedMonths.asState(emptySet())

    /** Les dix derniers changements, annulables un par un. */
    val journal: StateFlow<List<fr.baptiste.bank.data.JournalLine>> = repository.journal.asState(emptyList())

    /** Annule un changement de l'historique ; [onDone] reçoit son libellé (null s'il l'était déjà). */
    fun undo(entryId: Long, onDone: (String?) -> Unit = {}) {
        // Une annulation impossible (donnée disparue entre-temps) ne doit jamais fermer l'app.
        viewModelScope.launch { onDone(runCatching { repository.undo(entryId) }.getOrNull()) }
    }

    /** Annule le dernier changement (le bouton « Annuler » du message qui le confirme). */
    fun undoLast(onDone: (String?) -> Unit = {}) {
        viewModelScope.launch {
            val last = repository.journal.first().firstOrNull { !it.undone }
            onDone(last?.let { runCatching { repository.undo(it.id) }.getOrNull() })
        }
    }

    fun addReserveTransfer(envelopeId: Long, amount: Money, reason: String?) =
        perform { repository.addReserveTransfer(envelopeId, amount, reason) }

    /** Enregistre l'enveloppe ; [onSaved] reçoit son identifiant (utile juste après une création). */
    fun saveEnvelope(envelope: Envelope, takeFromGoal: Long? = null, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch { onSaved(repository.saveEnvelope(envelope, takeFromGoal)) }
    }

    fun archiveEnvelope(id: Long) = perform { repository.archiveEnvelope(id) }

    val archivedEnvelopes: StateFlow<List<Envelope>> = repository.archivedEnvelopes.asState(emptyList())

    fun restoreEnvelope(id: Long) = perform { repository.restoreEnvelope(id) }

    fun setMonthlyIncome(income: Money) = perform { repository.setMonthlyIncome(income) }

    fun addExpense(amount: Money, date: LocalDate, label: String, envelope: Envelope, wholePeriod: Boolean) =
        perform { repository.addManualExpense(amount, date, label, envelope, wholePeriod) }

    fun deleteExpense(transactionId: Long) = perform { repository.deleteManualExpense(transactionId) }

    /** Opérations de la banque qui attendent d'être rangées. */
    val unsortedCount: StateFlow<Int> = repository.unsortedCount.asState(0)

    /** Range une opération ; [onDone] reçoit le nombre d'autres opérations rangées par la nouvelle règle. */
    fun sortOperation(transactionId: Long, envelope: Envelope, ruleKeyword: String?, onDone: (Int) -> Unit) {
        viewModelScope.launch { onDone(repository.sortOperation(transactionId, envelope, ruleKeyword)) }
    }

    fun ignoreOperation(transactionId: Long) = perform { repository.ignoreOperation(transactionId) }

    /** Opérations de la banque à trier, toutes (la file « À valider »). */
    val unsortedOperations: StateFlow<List<OperationRow>> = repository.unsortedOperations.asState(emptyList())

    /** Valide des propositions (enveloppe null : hors budget) ; [onDone] reçoit le nombre rangé. */
    fun acceptProposals(choices: List<Pair<Long, Envelope?>>, onDone: (Int) -> Unit = {}) {
        viewModelScope.launch { onDone(repository.acceptProposals(choices)) }
    }

    /** Annule une validation : les opérations redeviennent à trier. */
    fun unsortOperations(ids: List<Long>) = perform { repository.unsortOperations(ids) }

    val sortedHistory: StateFlow<List<SortedLabel<Long>>> = repository.sortedHistory
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList()) // lu hors composition

    /** Enveloppe proposée pour une opération à trier, d'après les opérations déjà rangées. */
    fun suggestedEnvelopeId(operation: OperationRow, history: List<SortedLabel<Long>> = sortedHistory.value): Long? =
        suggestEnvelope(operation.bankLabel, history)

    /** Renomme une opération ; [onDone] reçoit le nombre d'autres opérations renommées par l'alias. */
    fun renameOperation(transactionId: Long, alias: String, pattern: String?, onDone: (Int) -> Unit) {
        viewModelScope.launch { onDone(repository.renameOperation(transactionId, alias, pattern)) }
    }

    /** Déclasse des opérations du mois en cours ; [onDone] reçoit leur nombre. */
    fun unsortMonth(scope: UnsortScope, onDone: (Int) -> Unit) {
        // Le mois affiché dans la barre des mois, pas toujours le mois en cours.
        viewModelScope.launch { onDone(repository.unsortMonth(_selectedMonth.value, scope)) }
    }

    /** Range les opérations à trier avec les règles ; [onDone] reçoit le nombre d'opérations rangées. */
    /** Diagnostic des dates : lu seulement quand l'écran est ouvert. */
    val dateCheck: StateFlow<fr.baptiste.bank.domain.bank.DateReport?> = repository.dateCheck.asState(null)

    fun applyDateCorrections(corrections: List<fr.baptiste.bank.domain.bank.DateCorrection>, onDone: (Int) -> Unit) {
        viewModelScope.launch { onDone(repository.applyDateCorrections(corrections)) }
    }

    fun applyRules(onDone: (Int) -> Unit) {
        viewModelScope.launch { onDone(repository.applyRules()) }
    }

    /** Réglages du verre enregistrés (texte « clé=valeur;... »), lus dès le démarrage. */
    val glassTuning: StateFlow<String?> = repository.glassTuning
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun saveGlassTuning(encoded: String?) = perform { repository.setGlassTuning(encoded) }

    /** Accueil : reste du mois (par défaut) ou reste du jour. */
    val homeShowsDay: StateFlow<Boolean> = repository.homeShowsDay.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setHomeShowsDay(day: Boolean) = perform { repository.setHomeShowsDay(day) }

    /** Applique le tri validé après la proposition de Claude. */
    fun applyAssistedSort(choices: List<AssistedSortChoice>, onDone: (AssistedSortResult) -> Unit) {
        viewModelScope.launch { onDone(repository.applyAssistedSort(choices)) }
    }

    /** Livrets et investissements : ce qui est de côté, et les virements du mois vers eux. */
    val holdings: StateFlow<Holdings?> = repository.holdings().asState(null)
    val holdingAccounts: StateFlow<List<HoldingAccount>> = repository.holdingAccounts.asState(emptyList())

    /** Début du suivi : avant, les mois sont « non renseignés ». */
    val trackingStart: StateFlow<YearMonth?> = repository.trackingStart().asState(null)
    val firstOperationDate: StateFlow<java.time.LocalDate?> = repository.firstOperationDate().asState(null)

    fun setTrackingStart(month: YearMonth?) = perform { repository.setTrackingStart(month) }

    fun setMonthCounted(month: YearMonth, counted: Boolean) = perform { repository.setMonthCounted(month, counted) }

    /** Catégories imbriquées : les catégories enregistrées et la mère de chacune. */
    val categories: StateFlow<List<fr.baptiste.bank.domain.model.CategoryNode>> = repository.categories.asState(emptyList())
    val categoryParents: StateFlow<Map<String, String>> = repository.categoryParents.asState(emptyMap())

    fun moveEnvelope(envelopeId: Long, category: String, onDone: () -> Unit = {}) {
        viewModelScope.launch { repository.moveEnvelope(envelopeId, category); onDone() }
    }

    val treeGroups: StateFlow<List<fr.baptiste.bank.domain.budget.GroupNode>> = repository.treeGroups.asState(emptyList())

    fun moveInTree(id: Long, drop: fr.baptiste.bank.domain.model.TreeDrop, onDone: (fr.baptiste.bank.domain.budget.TreeMoveResult?) -> Unit = {}) {
        viewModelScope.launch { onDone(repository.moveInTree(id, drop)) }
    }

    fun moveCategory(name: String, parent: String?, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch { onDone(repository.moveCategory(name, parent)) }
    }

    fun deleteCategory(name: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch { onDone(repository.deleteCategory(name)) }
    }

    fun renameCategory(oldName: String, newName: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch { onDone(repository.renameCategory(oldName, newName)) }
    }

    /** Compte courant décomposé (null tant qu'aucun solde n'est connu). */
    val currentAccount: StateFlow<CurrentAccountExplained?> = repository.currentAccountExplained().asState(null)
    val currentAccountBalance: StateFlow<BalanceSnapshot?> = repository.currentAccountBalance.asState(null)

    fun setCurrentAccountBalance(balance: Money) = perform { repository.setCurrentAccountBalance(balance) }

    val savingsState: StateFlow<fr.baptiste.bank.domain.budget.SavingsState?> = repository.savingsState.asState(null)

    fun placeSavings(parts: Map<Long, Money>, start: Boolean) = perform { repository.placeSavings(parts, start) }

    fun finishLump(id: Long, goalId: Long?) = perform { repository.finishLump(id, goalId) }

    /** Virements vers mes comptes, mois par mois, pour le bilan. */
    fun transfersToAccounts(month: YearMonth): Flow<Money> = repository.transfersToAccounts(month)

    fun addManualAccount(
        name: String,
        type: AccountType,
        balance: Money,
        investment: AccountInvestment = AccountInvestment(),
    ) = perform {
        val id = repository.addManualAccount(name, type, balance)
        if (type == AccountType.INVESTMENT) repository.setInvestment(id, investment.invested, investment.wrapper)
        repository.setMonthlyTarget(id, investment.monthlyTarget)
    }

    fun saveAccount(accountId: Long, name: String, type: AccountType, balance: Money?, investment: AccountInvestment = AccountInvestment()) = perform {
        repository.renameAccount(accountId, name, type)
        if (balance != null) repository.updateBalance(accountId, balance)
        repository.setInvestment(
            accountId,
            investment.invested.takeIf { type == AccountType.INVESTMENT },
            investment.wrapper.takeIf { type == AccountType.INVESTMENT },
        )
        repository.setMonthlyTarget(accountId, investment.monthlyTarget)
    }

    /** Le dépensé du mois en cours jour par jour, face au budget (courbe de l'accueil). */
    val monthPace: StateFlow<fr.baptiste.bank.domain.budget.MonthPace?> = repository.monthPace().asState(null)

    fun archiveAccount(accountId: Long) = perform { repository.archiveAccount(accountId) }

    /** Virement vers un de mes comptes ; avec [keyword], les suivants seront reconnus seuls. */
    fun markTransferToAccount(transactionId: Long, accountId: Long, keyword: String?, onDone: (Int) -> Unit = {}) {
        viewModelScope.launch { onDone(repository.markTransferToAccount(transactionId, accountId, keyword)) }
    }

    val transferRules: StateFlow<List<RuleRow>> = repository.transferRules.asState(emptyList())

    fun deleteTransferRule(id: Long) = perform { repository.deleteTransferRule(id) }

    val rules: StateFlow<List<RuleRow>> = repository.rules.asState(emptyList())
    val aliases: StateFlow<List<LabelAlias>> = repository.aliases.asState(emptyList())

    fun deleteRule(id: Long) = perform { repository.deleteRule(id) }
    fun deleteAlias(id: Long, restoreLabels: Boolean) = perform { repository.deleteAlias(id, restoreLabels) }

    private fun perform(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BankApplication).container
                BudgetViewModel(container.budgetRepository)
            }
        }
    }
}

/** Ce qu'un placement précise pour son net estimé : le montant versé et l'enveloppe fiscale. */
data class AccountInvestment(
    val invested: Money? = null,
    val wrapper: fr.baptiste.bank.domain.budget.TaxWrapper? = null,
    /** Versement prévu chaque mois vers ce compte (null : aucun). */
    val monthlyTarget: Money? = null,
)
