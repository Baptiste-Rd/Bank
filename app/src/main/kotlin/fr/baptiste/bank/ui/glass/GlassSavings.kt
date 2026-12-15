@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package fr.baptiste.bank.ui.glass

import fr.baptiste.bank.ui.components.RowDivider
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.baptiste.bank.data.MonthSavings
import fr.baptiste.bank.domain.budget.Dashboard
import fr.baptiste.bank.domain.budget.HoldingLine
import fr.baptiste.bank.domain.budget.Holdings
import fr.baptiste.bank.ui.accounts.detail
import fr.baptiste.bank.ui.accounts.isStale
import fr.baptiste.bank.domain.model.AccountType
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyListScope
import fr.baptiste.bank.domain.budget.EnvelopeLine
import fr.baptiste.bank.domain.budget.spendableForTarget
import fr.baptiste.bank.domain.model.EnvelopeType
import fr.baptiste.bank.domain.money.Money
import fr.baptiste.bank.ui.components.InfoButton
import fr.baptiste.bank.ui.components.InfoLine
import fr.baptiste.bank.ui.components.InfoSheet
import fr.baptiste.bank.ui.envelopes.EnvelopeRow
import fr.baptiste.bank.ui.format.formatted
import fr.baptiste.bank.ui.format.summary
import fr.baptiste.bank.ui.format.label
import fr.baptiste.bank.ui.home.SavingsBarsChart
import fr.baptiste.bank.ui.theme.BankTheme
import fr.baptiste.bank.ui.theme.envelopeTypeColor
import java.time.format.TextStyle
import java.util.Locale

/*
 * Onglet Épargne : « combien vais-je mettre de côté ? ».
 * 1. L'épargne prévue en fin de mois, un conseil d'une ligne, et l'action « Mettre de côté ».
 * 2. Deux écarts côte à côte : à l'objectif, au mois précédent.
 * 3. Les six derniers mois.
 * 4. Ce qui est mis de côté : enveloppes d'épargne, puis achats prévus.
 * Le calcul est dans la feuille ⓘ, pas dans la carte.
 */

private fun java.time.YearMonth.name(): String = month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.FRANCE)

@Composable
fun GlassSavingsContent(
    dashboard: Dashboard?,
    history: List<MonthSavings>,
    onPutAside: (EnvelopeLine) -> Unit,
    onPlanPurchase: () -> Unit,
    onOpenEnvelope: (EnvelopeLine) -> Unit,
    onCover: (EnvelopeLine) -> Unit,
    selectedMonth: java.time.YearMonth = java.time.YearMonth.now(),
    /** Livrets et investissements ; null tant que non chargé. */
    holdings: Holdings? = null,
    onManageAccounts: () -> Unit = {},
    onOpenAccount: (HoldingLine) -> Unit = {},
    /** Objectifs d'épargne et ce qui reste à placer ; null tant que non chargé. */
    savings: fr.baptiste.bank.domain.budget.SavingsState? = null,
    onPlace: (start: Boolean) -> Unit = {},
    onNewGoal: () -> Unit = {},
    onOpenGoal: (fr.baptiste.bank.domain.model.Envelope) -> Unit = {},
    trackingStart: java.time.YearMonth? = null,
    onTrackMonth: (java.time.YearMonth) -> Unit = {},
    /** Banque : état de la connexion, pour la ligne en tête de « Mes comptes ». */
    bank: BankStatus? = null,
    /** Épargne depuis janvier (mois renseignés), ou null. */
    yearSavings: Money? = null,
    /** Essayer un plan (projet, épargne). */
    onTryPlan: () -> Unit = {},
) {
    var showInfo by remember { mutableStateOf(false) }
    // Un mois passé se consulte : ses chiffres sont définitifs, on n'y range plus rien.
    val readOnly = selectedMonth != java.time.YearMonth.now()
    val accent = envelopeTypeColor(EnvelopeType.SAVINGS)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = rememberTabListState(),
        contentPadding = glassContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        largeTitle("Épargne")

        if (trackingStart != null && selectedMonth < trackingStart) {
            item(key = "not-tracked") { NotTrackedCard(selectedMonth, trackingStart) { onTrackMonth(selectedMonth) } }
            return@LazyColumn
        }
        if (dashboard == null) {
            item { Box(Modifier.fillMaxWidth().padding(48.dp), Alignment.Center) { CircularProgressIndicator() } }
            return@LazyColumn
        }
        val outlook = dashboard.savings
        val month = java.time.YearMonth.from(dashboard.today)
        val previous = history.dropLast(1).lastOrNull()
        val savingsLines = dashboard.envelopes.filter { it.envelope.type == EnvelopeType.SAVINGS && !it.stopped }
        val planned = dashboard.envelopes.filter { it.envelope.type == EnvelopeType.PLANNED && !it.stopped }

        // 1. Le chiffre, le conseil, l'action.
        item(key = "forecast") {
            GlassCard(strong = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (outlook.isFinal) "Épargné en ${month.name()}" else "Épargne prévue fin ${month.name()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    InfoButton(onClick = { showInfo = true }, contentDescription = "Comment c'est calculé")
                }
                Text(
                    outlook.forecast.summary(),
                    style = MaterialTheme.typography.displaySmall,
                    color = if (outlook.forecast.isNegative) BankTheme.status.over else MaterialTheme.colorScheme.onSurface,
                )
                // L'écart à l'objectif, en une ligne, plutôt que deux tuiles.
                // L'écart des deux montants affichés, pour que la puce se vérifie d'un coup d'œil (I1).
                val gap = outlook.shownGapToTarget
                fr.baptiste.bank.ui.components.StatusChip(
                    "${if (gap.isNegative) "−" else "+"}${(if (gap.isNegative) -gap else gap).summary()} vs ${outlook.target.summary()} par mois",
                    if (gap.isNegative) fr.baptiste.bank.ui.components.StatusKind.WARNING else fr.baptiste.bank.ui.components.StatusKind.GAIN,
                    Modifier.padding(top = 4.dp),
                )
                // Le scénario discipliné, à côté du scénario habituel : la part du jour tenue chaque jour.
                if (!outlook.isFinal && !readOnly) {
                    Text(
                        "Si tu dépenses ${dashboard.dailyAllowance.allowance.summary()} par jour : ${outlook.atDailyAllowance.summary()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                // Les deux gestes de l'épargne, côte à côte : mettre de côté, et essayer une autre épargne
                // (« Essayer un plan », autrefois un bouton texte en bas de l'onglet, E21).
                if (!readOnly) {
                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 12.dp),
                    ) {
                        savingsLines.firstOrNull()?.let { target -> GlassPillButton("Mettre de côté", onClick = { onPutAside(target) }) }
                        GlassPillButton("Essayer un plan", onClick = onTryPlan)
                    }
                }
            }
        }

        // 2. Mes comptes : livrets et placements (le compte courant est sur le Résumé, la banque dans Réglages).
        if (!readOnly && savings != null) goalsSection(savings, holdings, onPlace, onNewGoal, onOpenGoal)
        if (!readOnly && holdings != null) holdingsSection(holdings, onManageAccounts, onOpenAccount)

        // Mois passé : ce qui a été mis de côté (le mois en cours le montre dans « Objectifs »).
        if (readOnly && savingsLines.isNotEmpty()) {
            sectionHeader("put-aside-label", "Mis de côté")
            item(key = "put-aside") {
                GlassRowsCard(savingsLines) { line -> EnvelopeRow(line, onClick = null, onCover = null, accent = accent) }
            }
        }
        val plannedColor = envelopeTypeColor(EnvelopeType.PLANNED)
        sectionHeader("planned-label", "Achats prévus", action = "Ajouter", onAction = onPlanPurchase)
        item(key = "planned") {
            if (planned.isEmpty()) {
                GlassCard(contentPadding = 16.dp) {
                    Text(
                        "Un achat à une date : son prix est mis de côté chaque mois d'ici là.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onPlanPurchase) { Text("Prévoir un achat") }
                }
            } else {
                GlassRowsCard(planned) { line ->
                    EnvelopeRow(
                        line,
                        onClick = if (readOnly) null else ({ onOpenEnvelope(line) }),
                        onCover = if (readOnly) null else ({ onCover(line) }),
                        accent = plannedColor,
                    )
                }
            }
        }
        // 5. Mois par mois, et le total depuis janvier.
        if (history.size > 1) {
            sectionHeader(
                "history-label",
                "Mois par mois",
                trailing = yearSavings?.let { "${it.summary()} depuis janvier" } ?: "objectif ${outlook.target.summary()}",
            )
            item(key = "history") {
                GlassCard(contentPadding = 16.dp) {
                    SavingsBarsChart(history, outlook.target, accent, legend = null)
                }
            }
        }

    }

    if (showInfo && dashboard != null) {
        val outlook = dashboard.savings
        InfoSheet(
            title = "Comment est calculée l'épargne prévue",
            lines = listOfNotNull(
                InfoLine("Objectif (enveloppes d'épargne)", outlook.target.formatted()),
                InfoLine("Mis de côté ce mois", outlook.transferred.signed()),
                InfoLine(
                    if (outlook.isFinal) "Reste du budget du quotidien" else "Reste prévu du quotidien",
                    outlook.dailyMargin.signed(),
                ),
                if (outlook.surpluses.isPositive) InfoLine("Restes des enveloppes closes", outlook.surpluses.signed()) else null,
                if (outlook.overruns.isPositive) InfoLine("Dépassements", "−${outlook.overruns.formatted()}") else null,
                // Déjà épargné un mois d'avant : ne compte pas une seconde fois.
                if (outlook.fromAccount.isPositive) InfoLine("Pris sur Disponible sur le compte", "−${outlook.fromAccount.formatted()}") else null,
                InfoLine("Épargne prévue", outlook.forecast.formatted()),
            ),
            note = "Le reste du quotidien suit ton rythme de dépense actuel. Ce qui reste dans une charge ou un " +
                "budget à la fin de sa période va à l'épargne (sauf un budget rare qui garde son reste) ; un dépassement y est pris. Déplacer de l'argent " +
                "vers l'épargne le met à l'abri ; le total ne monte que si tu dépenses moins.",
            onDismiss = { showInfo = false },
        )
    }
}

/** État de la banque pour la ligne de « Mes comptes ». */
data class BankStatus(
    val connected: Boolean,
    val bankName: String?,
    val lastSync: java.time.Instant?,
    val validUntil: java.time.Instant?,
    val expired: Boolean,
)

/**
 * La banque en une ligne : reliée et à jour (« CIC · à jour il y a 2 h »), à reconnecter bientôt
 * ou expirée (en ambre), ou à relier. Toucher la ligne ouvre la banque.
 */
@Composable
private fun BankStatusCard(bank: BankStatus?, onOpen: () -> Unit) {
    val now = java.time.Instant.now()
    val daysLeft = bank?.validUntil?.let { java.time.Duration.between(now, it).toDays() }
    val (title, detail, warn) = when {
        bank == null || (!bank.connected && !bank.expired) ->
            Triple("Relier ma banque", "Pour que l'app reflète ton compte, seule", false)
        bank.expired -> Triple("${bank.bankName ?: "Banque"} · à reconnecter", "L'autorisation a expiré", true)
        else -> {
            val sync = bank.lastSync?.let { ago(it, now) } ?: "pas encore synchronisée"
            Triple(
                "${bank.bankName ?: "Banque"} · $sync",
                if (daysLeft != null && daysLeft <= 14) "À reconnecter dans $daysLeft jour(s)" else "Synchronisée seule à l'ouverture",
                daysLeft != null && daysLeft <= 14,
            )
        }
    }
    GlassCard(contentPadding = 16.dp, onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium))
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (warn) BankTheme.status.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Chevron()
        }
    }
}

/** « à jour il y a 2 h », « à jour il y a 3 jours ». */
private fun ago(then: java.time.Instant, now: java.time.Instant): String {
    val minutes = java.time.Duration.between(then, now).toMinutes()
    return when {
        minutes < 60 -> "à jour"
        minutes < 24 * 60 -> "à jour il y a ${minutes / 60} h"
        else -> "à jour il y a ${minutes / (24 * 60)} jour(s)"
    }
}

/** Un conseil d'une ligne : ce qui reste à dépenser au quotidien pour tenir l'objectif (un total). */
private fun adviceFor(dashboard: Dashboard): String? {
    val room = dashboard.spendableForTarget() ?: return null
    val end = dashboard.today.lengthOfMonth()
    return when {
        !room.isPositive -> "Objectif hors d'atteinte ce mois-ci."
        dashboard.savings.gapToTarget.isNegative -> "Pour l'atteindre : ${room.summary()} de quotidien au plus d'ici le $end."
        else -> "Pour le garder : ${room.summary()} de quotidien au plus d'ici le $end."
    }
}

/** Tuile d'écart : le libellé, l'écart signé (ambre s'il est négatif), la référence. */
@Composable
private fun GapTile(label: String, delta: Money, reference: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, contentPadding = 16.dp) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            delta.signed(),
            style = MaterialTheme.typography.titleLarge,
            color = if (delta.isNegative) BankTheme.status.warning else BankTheme.status.gain,
        )
        Text(reference, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * « Sur tes comptes » : le total, puis l'avancement vers les objectifs (la précaution sur les
 * livrets, le total visé sur tous les comptes), puis les comptes groupés par disponibilité :
 * disponibles tout de suite (livrets), placés (valeur qui fluctue).
 */
private fun LazyListScope.holdingsSection(
    holdings: Holdings,
    onManage: () -> Unit,
    onOpen: (HoldingLine) -> Unit,
) {
    sectionHeader("holdings-label", "Mes comptes", action = if (holdings.lines.isEmpty()) null else "Tout voir", onAction = onManage)
    item(key = "holdings") {
        if (holdings.lines.isEmpty()) {
            GlassCard(contentPadding = 16.dp) {
                Text(
                    "Ajoute tes livrets et tes placements pour voir tout ce que tu as de côté.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onManage) { Text("Ajouter un compte") }
            }
            return@item
        }
        val available = holdings.lines.filter { it.account.type == AccountType.SAVINGS }.fold(Money.ZERO) { sum, it -> sum + (it.balance ?: Money.ZERO) }
        val invested = holdings.total - available
        GlassCard(contentPadding = 16.dp, verticalPadding = 4.dp) {
            Column(Modifier.padding(vertical = 12.dp)) {
                Text(holdings.total.summary(), style = MaterialTheme.typography.titleLarge)
                // Une seule ligne d'aide : le net estimé et ce qui a été versé ce mois.
                val parts = listOfNotNull(
                    holdings.netTotal.takeIf { holdings.estimatedTax.isPositive }?.let { "≈ ${it.summary()} net" },
                    holdings.transferredThisMonth.takeIf { it.isPositive }?.let { "+${it.summary()} ce mois" },
                )
                if (parts.isNotEmpty()) {
                    Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HoldingGroup("Disponible tout de suite", available, holdings.lines.filter { it.account.type == AccountType.SAVINGS }, onOpen)
            HoldingGroup("Placé, valeur qui fluctue", invested, holdings.lines.filter { it.account.type != AccountType.SAVINGS }, onOpen)
        }
    }
    // Évolution du total sur douze mois : seuls les mois connus (après le premier relevé) comptent.
    if (holdings.history.size > 1) {
        sectionHeader("holdings-history-label", "Comptes par mois", trailing = "fin de mois")
        item(key = "holdings-history") {
            GlassCard(contentPadding = 16.dp) {
                HoldingsLineChart(holdings.history)
            }
        }
    }
}

/**
 * Le total de côté à la fin de chaque mois connu : une ligne, un point par mois, la première et la
 * dernière valeur écrites. L'échelle part du plus bas, pour lire la pente plutôt que le niveau.
 */
@Composable
private fun HoldingsLineChart(history: List<fr.baptiste.bank.domain.budget.HoldingsMonth>) {
    val accent = envelopeTypeColor(EnvelopeType.SAVINGS)
    val guide = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val values = history.map { it.total.cents }
    val low = values.min()
    val high = values.max()
    val span = (high - low).coerceAtLeast(1L)
    Column {
        Row {
            Text(
                "${history.first().total.summary()} fin ${history.first().month.name()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(history.last().total.summary(), style = MaterialTheme.typography.labelMedium)
        }
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(96.dp).padding(vertical = 8.dp)) {
            // Un point au centre de chaque colonne : aligné sur le nom du mois en dessous.
            val slot = size.width / values.size
            fun point(index: Int) = androidx.compose.ui.geometry.Offset(
                slot * index + slot / 2,
                size.height - size.height * (values[index] - low) / span,
            )
            drawLine(guide, androidx.compose.ui.geometry.Offset(0f, size.height), androidx.compose.ui.geometry.Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
            for (index in 1 until values.size) {
                drawLine(accent, point(index - 1), point(index), strokeWidth = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            }
            values.indices.forEach { index -> drawCircle(accent, radius = 4.dp.toPx(), center = point(index)) }
        }
        Row(Modifier.fillMaxWidth()) {
            history.forEach { month ->
                Text(
                    month.month.month.getDisplayName(TextStyle.NARROW_STANDALONE, Locale.FRANCE),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * Les objectifs : ce que chacun contient, sa part du mois et ce qui manque. Au-dessus, ce qui reste
 * à faire : répartir les livrets une première fois, puis placer ce qui arrive sur les comptes.
 */
private fun LazyListScope.goalsSection(
    state: fr.baptiste.bank.domain.budget.SavingsState,
    holdings: Holdings?,
    onPlace: (Boolean) -> Unit,
    onNewGoal: () -> Unit,
    onOpenGoal: (fr.baptiste.bank.domain.model.Envelope) -> Unit,
) {
    if (!state.started && state.goals.isNotEmpty() && state.livrets.isPositive) {
        item(key = "start-split") {
            ActionCard("${state.livrets.summary()} sur tes livrets", "Range-les dans tes objectifs.") { onPlace(true) }
        }
    }
    // Ranger ce qui arrive n'a de sens qu'une fois les livrets répartis : la répartition remplace tout.
    // Sans livret connu, il n'y a rien à répartir au départ : ce qui arrive se range directement.
    if ((state.started || !state.livrets.isPositive) && state.toPlace != Money.ZERO && state.goals.isNotEmpty()) {
        item(key = "to-place") {
            val since = state.since.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM", Locale.FRANCE))
            if (state.toPlace.isPositive) {
                ActionCard("${state.toPlace.summary()} à ranger", "Versés sur tes comptes depuis le $since, pas encore dans un objectif.") { onPlace(false) }
            } else {
                ActionCard("${Money(-state.toPlace.cents).summary()} retirés", "Sortis de tes comptes depuis le $since : retire-les d'un objectif.") { onPlace(false) }
            }
        }
    }
    val accounts = holdings?.lines.orEmpty().associate { it.account.id to it.account }
    val held = state.goals.fold(Money.ZERO) { sum, it -> sum + it.held }
    // « Répartir » refait la répartition des livrets : déplacer de l'argent d'un objectif à un autre.
    sectionHeader("goals-label", "Objectifs", action = if (state.started || held != Money.ZERO) "Répartir" else null, onAction = { onPlace(true) })
    item(key = "goals") {
        GlassCard(contentPadding = 16.dp, verticalPadding = 4.dp) {
            if (state.goals.isEmpty()) {
                Text(
                    "Un objectif est une enveloppe d'épargne : un montant, une date si tu veux, et sa part chaque mois.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
            state.goals.forEachIndexed { index, line ->
                if (index > 0) RowDivider(0.dp)
                GoalRow(line, accounts[line.envelope.accountId]) { onOpenGoal(line.envelope) }
            }
        }
    }
    item(key = "new-goal") {
        Box(Modifier.fillMaxWidth(), Alignment.Center) { TextButton(onClick = onNewGoal) { Text("Nouvel objectif") } }
    }
}

/** Une chose à faire : un bouton secondaire, le + reste la seule action principale. Empilé quand le texte est grand. */
@Composable
private fun ActionCard(title: String, detail: String, onClick: () -> Unit) {
    val large = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f
    GlassCard(contentPadding = 16.dp) {
        val text: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (large) {
            text(Modifier)
            fr.baptiste.bank.ui.components.RowActionButton("Ranger", onClick = onClick, modifier = Modifier.padding(top = 8.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                text(Modifier.weight(1f))
                fr.baptiste.bank.ui.components.RowActionButton("Ranger", onClick = onClick)
            }
        }
    }
}

@Composable
private fun GoalRow(line: fr.baptiste.bank.domain.budget.SavingsGoalLine, account: fr.baptiste.bank.domain.budget.HoldingAccount?, onClick: () -> Unit) {
    val goal = line.goal
    // Comme un achat prévu : rythme, échéance et compte à gauche ; ce que contient l'objectif et le montant visé à droite.
    val by = line.envelope.goalBy?.format(java.time.format.DateTimeFormatter.ofPattern("MMM yyyy", Locale.FRANCE))
    val where = account?.let { if (it.type == AccountType.SAVINGS) it.name else "${it.name}, bloqué" }
    val meta = listOfNotNull("${line.monthly.summary()} par mois", "objectif atteint".takeIf { line.reached } ?: by, where).joinToString(" · ")
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(line.envelope.name, style = MaterialTheme.typography.bodyLarge)
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(line.held.summary(), style = MaterialTheme.typography.titleMedium)
                if (goal != null) Text("sur ${goal.summary()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (goal != null && goal.isPositive) {
            val fraction = (line.held.cents.toFloat() / goal.cents).coerceIn(0f, 1f)
            Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f))) {
                Box(Modifier.fillMaxWidth(fraction).height(6.dp).clip(RoundedCornerShape(3.dp)).background(envelopeTypeColor(EnvelopeType.SAVINGS)))
            }
        }
    }
}

@Composable
private fun HoldingGroup(title: String, subtotal: Money, lines: List<HoldingLine>, onOpen: (HoldingLine) -> Unit) {
    if (lines.isEmpty()) return
    fr.baptiste.bank.ui.components.RowDivider(0.dp)
    Row(Modifier.padding(top = 10.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(subtotal.summary(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    lines.forEach { line ->
        Row(
            modifier = Modifier.fillMaxWidth().clickable { onOpen(line) }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(line.account.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    line.detail(),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (line.isStale()) BankTheme.status.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(line.balance?.summary() ?: "–", style = MaterialTheme.typography.titleMedium)
                // Placement renseigné : ce qui resterait après impôt si tout était retiré aujourd'hui.
                line.estimate?.let { estimate ->
                    Text(
                        "≈ ${estimate.net.summary()} net",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
