package fr.baptiste.bank.ui.glass

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.baptiste.bank.R
import fr.baptiste.bank.ui.components.RowDivider
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Briques de mise en page communes aux quatre onglets de l'interface verre.
 * Règles (docs/refonte-ux.md) : titres de un à trois mots, mot informatif d'abord ; un en-tête
 * de section peut porter un lien vers l'écran détaillé ; les lignes d'une carte sont séparées
 * par un filet fin, décalé après la pastille.
 */

/**
 * État de défilement de l'écran affiché, fourni par l'écran principal : il sait ainsi quand le
 * grand titre est passé sous la barre du haut et affiche alors le titre compact (comme iOS).
 */
val LocalTabListState = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.foundation.lazy.LazyListState?> { null }

@Composable
internal fun rememberTabListState(): androidx.compose.foundation.lazy.LazyListState =
    LocalTabListState.current ?: androidx.compose.foundation.lazy.rememberLazyListState()

/** Le contenu défile sous la barre d'état et sous la barre d'onglets flottante, comme sur iOS. */
@Composable
internal fun glassContentPadding(): PaddingValues {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return PaddingValues(start = 16.dp, end = 16.dp, top = top + 76.dp, bottom = bottom + 112.dp)
}

private val monthTitle = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRANCE)

/** « Octobre 2026 ». */
internal fun LocalDate.monthTitle(): String = format(monthTitle).replaceFirstChar { it.titlecase(Locale.FRANCE) }

/** Titre d'écran, qui défile avec le contenu. La place à droite est celle des boutons flottants. */
internal fun LazyListScope.largeTitle(title: String, subtitle: String? = null) {
    // Le titre de l'onglet est dans la barre du haut (lot 3) ; rien à ajouter dans la liste.
}

/**
 * En-tête de section : une pastille facultative, un titre court, puis à droite soit une valeur
 * ([trailing]), soit un lien vers l'écran détaillé ([action], avec chevron).
 */
internal fun LazyListScope.sectionHeader(
    key: String,
    title: String,
    trailing: String? = null,
    dot: Color? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    item(key = key) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (dot != null) Box(Modifier.padding(end = 8.dp).size(8.dp).clip(CircleShape).background(dot))
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (trailing != null) {
                Text(trailing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (action != null && onAction != null) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onAction, role = Role.Button)
                        .padding(start = 10.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(action, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Icon(
                        painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** Une carte de verre qui empile des lignes, séparées par un filet décalé de [inset]. */
@Composable
internal fun <T> GlassRowsCard(items: List<T>, inset: Dp = 48.dp, row: @Composable (T) -> Unit) {
    GlassCard(contentPadding = 16.dp, verticalPadding = 4.dp) {
        items.forEachIndexed { index, item ->
            if (index > 0) RowDivider(inset)
            row(item)
        }
    }
}

/** Ligne qui ouvre un écran : chevron à droite. */
@Composable
internal fun Chevron() {
    Icon(
        painterResource(R.drawable.ic_chevron_right),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
    )
}

/** Ligne de légende : pastille de couleur, libellé, valeur ; un détail facultatif dessous. */
@Composable
internal fun LegendRow(color: Color, label: String, value: String, detail: String? = null, detailColor: Color? = null) {
    // Une seule annonce pour la ligne, dans l'ordre du sens : le libellé, le montant, puis le détail.
    val spoken = listOfNotNull(label, value, detail).joinToString(", ")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp).clearAndSetSemantics { contentDescription = spoken },
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = detailColor ?: MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

/**
 * Sélecteur de période : ‹ libellé ›. La flèche suivante disparaît sur la période en cours (on ne
 * consulte pas l'avenir) ; un mois passé se signale par la mention « terminé ».
 */
@Composable
internal fun PeriodSwitcher(
    label: String,
    canPrevious: Boolean,
    canNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    note: String? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        PeriodArrow(R.drawable.ic_chevron_left, "Période précédente", canPrevious, onPrevious)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            if (note != null) {
                Text(note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        PeriodArrow(R.drawable.ic_chevron_right, "Période suivante", canNext, onNext)
    }
}

@Composable
private fun PeriodArrow(icon: Int, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .then(if (enabled) Modifier.clickable(onClick = onClick, role = Role.Button) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (enabled) {
            Icon(painterResource(icon), contentDescription = description, tint = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/**
 * Bascule entre deux ou trois vues (« Mois | Année ») : une capsule claire, l'option choisie en
 * pastille plus claire. Chaque option fait 40 dp de haut.
 */
/** Fond et choix des contrôles segmentés (mois, vues, recherche). */
internal val SegmentTrack = Color(0xFF0E1A3C)
internal val SegmentSelected = Color.White.copy(alpha = 0.14f)

@Composable
internal fun SegmentedToggle(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    fr.baptiste.bank.ui.components.CappedFontScale {
    // Le contrôle segmenté du prototype, le même pour les mois, les vues et la recherche :
    // fond opaque, coins de 14 dp, choix en blanc à 14 %.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
            .background(SegmentTrack)
            .padding(3.dp),
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(11.dp))
                    .then(if (isSelected) Modifier.background(SegmentSelected) else Modifier)
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    }
}

/** Date de la première opération : dit si un mois est incomplet (option « compter dans les moyennes »). */
internal val LocalFirstOperationDate = androidx.compose.runtime.staticCompositionLocalOf<java.time.LocalDate?> { null }

/**
 * Mois avant le début du suivi : rien n'y a été enregistré, donc ni bilan ni épargne à montrer
 * (un mois vide passerait pour un mois « tout épargné »). On peut l'inclure au suivi.
 */
@Composable
internal fun NotTrackedCard(month: java.time.YearMonth, start: java.time.YearMonth, onTrack: () -> Unit) {
    val monthName = month.month.getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, Locale.FRANCE)
    GlassCard(contentPadding = 16.dp) {
        Text("Mois non renseigné", style = MaterialTheme.typography.titleMedium)
        Text(
            "Suivi commencé en ${start.month.getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, Locale.FRANCE)} " +
                "${start.year} : ce mois ne compte nulle part.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        androidx.compose.material3.TextButton(onClick = onTrack, modifier = Modifier.padding(top = 4.dp)) {
            Text("Commencer le suivi en $monthName")
        }
    }
}
