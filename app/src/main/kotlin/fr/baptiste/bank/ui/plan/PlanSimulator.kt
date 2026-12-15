package fr.baptiste.bank.ui.plan

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.baptiste.bank.domain.budget.TrialBase
import fr.baptiste.bank.domain.budget.EnvelopeTrial
import fr.baptiste.bank.domain.budget.MonthDailySpending
import fr.baptiste.bank.domain.budget.average
import fr.baptiste.bank.domain.budget.dashboardAt
import fr.baptiste.bank.domain.budget.simulateTrial
import fr.baptiste.bank.domain.model.Envelope
import fr.baptiste.bank.domain.model.EnvelopeType
import fr.baptiste.bank.domain.money.Money
import fr.baptiste.bank.domain.money.parseMoney
import fr.baptiste.bank.ui.components.MoneyField
import fr.baptiste.bank.ui.components.toFieldText
import fr.baptiste.bank.ui.envelopes.EnvelopeFamily
import fr.baptiste.bank.ui.envelopes.family
import fr.baptiste.bank.ui.format.formatted
import fr.baptiste.bank.ui.format.label
import fr.baptiste.bank.ui.format.summary
import fr.baptiste.bank.ui.theme.BankTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/*
 * « Essayer un plan » (lot S1, décision D12) : les enveloppes par famille, chacune avec un curseur
 * et une saisie précise ; « Nouvelle enveloppe » en ajoute une à l'essai. En bas, le mois recalculé
 * par les fonctions de l'app (simulateTrial) : épargne voulue, épargne prévue par mois, budget du
 * quotidien, Aujourd'hui, et une phrase qui dit si l'on s'en sort. « Appliquer » enregistre tout en
 * un seul changement ; fermer n'enregistre rien.
 */

/** Ordre des familles dans le panneau : l'épargne d'abord (la question qu'on vient poser), puis le quotidien. */
private val FAMILY_ORDER = listOf(EnvelopeFamily.SAVINGS, EnvelopeFamily.DAILY, EnvelopeFamily.FIXED, EnvelopeFamily.PROVISIONS)

/** Les sortes d'enveloppe qu'on peut ajouter ici : un montant par mois, sans date. */
private val NEW_TYPES = listOf(EnvelopeType.SAVINGS, EnvelopeType.FIXED, EnvelopeType.DAILY)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlanSimulatorSheet(
    base: TrialBase,
    /** Dépense du quotidien des derniers mois terminés. */
    history: List<MonthDailySpending>,
    /** Reçoit les montants à enregistrer (totaux) et les enveloppes ajoutées. */
    onApply: (totals: Map<Long, Money>, added: List<Envelope>) -> Unit,
    onDismiss: () -> Unit,
    today: LocalDate = LocalDate.now(),
) {
    val board = remember(base, today) { dashboardAt(base.data, today) }
    // Une somme mise à part ne change pas ici : son montant est fixé, on y ajoute ou retire depuis sa fiche.
    val lines = remember(board) { board.envelopes.filter { !it.stopped && it.envelope.type != EnvelopeType.LUMP } }
    // Montants essayés, en texte (le champ) : la source unique ; le curseur s'y règle.
    var texts by remember { mutableStateOf(emptyMap<Long, String>()) }
    var added by remember { mutableStateOf(emptyList<Envelope>()) }
    var adding by remember { mutableStateOf(false) }
    var excluded by remember { mutableStateOf(emptySet<YearMonth>()) }

    // Les enveloppes ajoutées gardent leur saisie sous une clé négative (-1, -2...).
    val tried = added.mapIndexed { index, envelope ->
        texts[-1L - index]?.let(::parseMoney)?.takeIf { !it.isNegative }?.let { envelope.copy(amount = it) } ?: envelope
    }
    // Toute valeur touchée compte, même remise à son montant de départ : le champ dit ce que le calcul utilise.
    val amounts = texts.filterKeys { it > 0 }.mapNotNull { (id, text) ->
        parseMoney(text)?.takeIf { !it.isNegative }?.let { id to it }
    }.toMap()
    val usual = history.filter { it.month !in excluded }.average()
    val result = simulateTrial(base, today, EnvelopeTrial(amounts, tried), usual)
    val changed = result.totals.any { (id, total) -> base.raw.firstOrNull { it.id == id }?.amount != total } || added.isNotEmpty()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxHeight(0.95f).navigationBarsPadding()) {
            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "title") {
                    Column {
                        Text("Essayer un plan", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Change tes enveloppes ici pour voir l'effet sur ton mois. Rien n'est enregistré tant que tu n'appliques pas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                for (family in FAMILY_ORDER) {
                    val members = lines.filter { it.envelope.type.family == family }.map { it.envelope to it.envelope.id } +
                        added.mapIndexed { index, envelope -> envelope to (-1L - index) }.filter { it.first.type.family == family }
                    if (members.isEmpty()) continue
                    item(key = "family-${family.name}") {
                        Column(Modifier.padding(top = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(family.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            }
                            if (family == EnvelopeFamily.DAILY) {
                                val free = result.daily - result.dailyEnvelopes
                                if (free.isPositive) {
                                    Text(
                                        "Le budget du quotidien (${result.daily.summary()}) garde ${free.summary()} hors de ces enveloppes, pour le reste de tes dépenses.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    for ((envelope, key) in members) {
                        item(key = "envelope-$key") {
                            if (key < 0) {
                                TrialRow(
                                    name = envelope.name,
                                    rhythm = "par mois · pas encore enregistrée",
                                    original = null,
                                    text = texts[key] ?: envelope.amount.fieldText(),
                                    onText = { text -> texts = texts + (key to text) },
                                )
                            } else {
                                val shown = result.ownAmounts[envelope.id] ?: envelope.amount
                                TrialRow(
                                    name = envelope.name,
                                    rhythm = envelope.frequency.label,
                                    original = envelope.amount,
                                    text = texts[envelope.id] ?: shown.fieldText(),
                                    onText = { text -> texts = texts + (envelope.id to text) },
                                )
                            }
                        }
                    }
                }
                item(key = "add") {
                    if (!adding) {
                        OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                            Text("Nouvelle enveloppe")
                        }
                    } else {
                        NewEnvelopeForm(
                            onAdd = { envelope ->
                                added = added + envelope
                                adding = false
                            },
                            onCancel = { adding = false },
                        )
                    }
                }
                // La référence de l'épargne prévue : les mois qui la font (touche un mois pour l'exclure).
                if (history.isNotEmpty()) {
                    item(key = "reference") {
                        Column(Modifier.padding(top = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                usual?.let { "Ta dépense habituelle au quotidien : ${it.formatted()} par mois, sur ces mois." }
                                    ?: "Aucun mois retenu pour comparer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                history.forEach { month ->
                                    FilterChip(
                                        selected = month.month !in excluded,
                                        onClick = { excluded = if (month.month in excluded) excluded - month.month else excluded + month.month },
                                        label = { Text("${month.month.month.getDisplayName(TextStyle.SHORT_STANDALONE, Locale.FRANCE)} ${month.spent.summary()}") },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            TrialSummary(
                result = result,
                wantedBefore = board.savings.target,
                dailyBefore = board.dailyBudget,
                changed = changed,
                onReset = {
                    texts = emptyMap()
                    added = emptyList()
                },
                onApply = { onApply(result.totals, tried) },
            )
        }
    }
}

/** Le montant dans le champ : « 1200 » pour un compte rond, « 21,67 » sinon. */
private fun Money.fieldText(): String = if (cents % 100 == 0L) (cents / 100).toString() else toFieldText()

/** Une enveloppe de l'essai : le nom, son rythme, le montant de départ s'il a changé, la saisie et le curseur. */
@Composable
private fun TrialRow(name: String, rhythm: String, original: Money?, text: String, onText: (String) -> Unit) {
    val value = parseMoney(text)
    val reference = original ?: value ?: Money.ZERO
    // Le curseur va de 0 au double du montant de départ (50 € au moins), par pas de 5 €.
    val top = maxOf(reference.cents * 2, 5_000L, value?.cents ?: 0L).let { ((it + 499) / 500) * 500 }
    Column(Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                Text(rhythm, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (original != null && value != null && value != original) {
                    Text("avant ${original.summary()}", style = MaterialTheme.typography.bodySmall, color = BankTheme.status.warning)
                }
            }
            OutlinedTextField(
                value = text,
                onValueChange = onText,
                suffix = { Text("€") },
                singleLine = true,
                isError = text.isNotBlank() && value == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.width(132.dp).semantics { contentDescription = "$name, montant $rhythm" },
            )
        }
        Slider(
            value = ((value ?: reference).cents.coerceIn(0, top)).toFloat(),
            onValueChange = { cents -> onText(Money((cents.toLong() / 500) * 500).fieldText()) },
            valueRange = 0f..top.toFloat(),
            modifier = Modifier.semantics {
                contentDescription = "$name, curseur"
                stateDescription = "${(value ?: reference).summary()} $rhythm"
            },
        )
    }
}

/** Ajouter une enveloppe à l'essai : un nom, une sorte, un montant par mois. */
@Composable
private fun NewEnvelopeForm(onAdd: (Envelope) -> Unit, onCancel: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(EnvelopeType.SAVINGS) }
    var amountText by remember { mutableStateOf("") }
    val amount = parseMoney(amountText)
    Surface(shape = MaterialTheme.shapes.large, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NEW_TYPES.forEach { option ->
                    FilterChip(selected = type == option, onClick = { type = option }, label = { Text(option.family.label) })
                }
            }
            MoneyField(value = amountText, onValueChange = { amountText = it }, label = "Par mois")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onCancel) { Text("Annuler") }
                Button(
                    onClick = {
                        onAdd(
                            Envelope(
                                id = 0,
                                name = name.trim(),
                                type = type,
                                frequency = type.defaultFrequency,
                                amount = amount ?: Money.ZERO,
                                status = type.defaultStatus,
                            ),
                        )
                    },
                    enabled = name.isNotBlank() && amount != null && amount.isPositive,
                ) { Text("Ajouter à l'essai") }
            }
        }
    }
}

/** Le bas du panneau : quatre chiffres, la phrase qui dit si l'on s'en sort, Tout annuler et Appliquer. */
@Composable
private fun TrialSummary(
    result: fr.baptiste.bank.domain.budget.TrialResult,
    wantedBefore: Money,
    dailyBefore: Money,
    changed: Boolean,
    onReset: () -> Unit,
    onApply: () -> Unit,
) {
    val status = BankTheme.status
    // Au plus 40 % de l'écran : à texte agrandi, la liste reste visible et le bas défile.
    val maxHeight = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.4f).dp
    Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth().heightIn(max = maxHeight)) {
      Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        // Les chiffres et la phrase défilent si besoin ; les deux boutons restent toujours visibles.
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Figure("Épargne voulue", result.wanted.summary(), if (changed) before(result.wanted, wantedBefore) else "par mois", null, Modifier.weight(1f))
                val gap = result.gap
                Figure(
                    "Épargne au rythme habituel",
                    result.monthlySavings?.summary() ?: "—",
                    when {
                        gap == null -> "sans mois pour comparer"
                        gap.isPositive -> "par mois, manque ${gap.summary()}"
                        else -> "par mois, voulue atteinte"
                    },
                    when {
                        gap == null -> null
                        gap.isPositive -> status.over
                        else -> status.gain
                    },
                    Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Figure("Budget du quotidien", result.daily.summary(), if (changed) before(result.daily, dailyBefore) else "par mois", null, Modifier.weight(1f))
                Figure(
                    "Aujourd'hui",
                    result.today.summary(),
                    // Le même texte que sur le Résumé (D3).
                    if (result.today.isNegative) {
                        result.caughtUpTomorrow?.let { "rattrapé demain\u00A0: ${it.summary()}\u00A0par\u00A0jour" } ?: ""
                    } else {
                        "sur ${result.allowance.summary()}\u00A0par\u00A0jour"
                    },
                    if (result.today.isNegative) status.warning else null,
                    Modifier.weight(1f),
                )
            }
            val gap = result.gap
            val expected = result.expected
            val usualNow = result.usual
            val verdict = when {
                result.dailyEnvelopes > result.daily ->
                    "Tes enveloppes du quotidien (${result.dailyEnvelopes.summary()}) dépassent le budget du quotidien (${result.daily.summary()})." to status.over
                gap == null -> "Pas encore de mois terminé pour comparer à ta dépense habituelle." to null
                !gap.isPositive -> (
                    if (expected != null && usualNow != null && expected < usualNow) {
                        "Sur un mois, tu t'en sors si tu tiens tes enveloppes du quotidien."
                    } else {
                        "Sur un mois, tu t'en sors : ta dépense habituelle au quotidien tient dans le budget."
                    }
                    ) to status.gain
                else -> {
                    val perDay = gap.divideCeil(30L)
                    val already = if (changed) "" else "Avec ton budget actuel, il manque déjà ${gap.summary()} par mois. "
                    "${already}Il manque ${gap.summary()} par mois, environ ${perDay.summary()} par jour : baisse une enveloppe du quotidien ou ton épargne voulue." to status.over
                }
            }
            Text(verdict.first, style = MaterialTheme.typography.bodyMedium, color = verdict.second ?: MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onReset, enabled = changed, modifier = Modifier.weight(1f)) { Text("Tout annuler", maxLines = 1) }
            Button(onClick = onApply, enabled = changed, modifier = Modifier.weight(1f)) { Text("Appliquer", maxLines = 1) }
        }
      }
    }
}

private fun before(now: Money, then: Money): String = if (now == then) "inchangé" else "avant ${then.summary()}"

@Composable
private fun Figure(label: String, value: String, detail: String, color: androidx.compose.ui.graphics.Color?, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, color = color ?: MaterialTheme.colorScheme.onSurface)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
