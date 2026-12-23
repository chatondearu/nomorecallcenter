package fr.chatondearu.nmcc.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.network.PrefixCount
import fr.chatondearu.nmcc.network.StatsBundle
import fr.chatondearu.nmcc.store.JournalEntry
import fr.chatondearu.nmcc.store.parseJournal
import fr.chatondearu.nmcc.ui.brand.NmccIllustration
import fr.chatondearu.nmcc.ui.components.EmptyState
import fr.chatondearu.nmcc.ui.components.TABULAR_FIGURES
import fr.chatondearu.nmcc.ui.components.formatPhone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class StatsScope(val label: String) {
    DEVICE("Cet appareil"),
    ACCOUNT("Mon compte"),
    INSTANCE("Instance"),
}

/** What one scope shows. [days] exists for the device only. */
data class StatsFigures(
    val blocked7: Int,
    val blocked30: Int,
    val analysed7: Int,
    val allowed7: Int,
    val prefixes: List<PrefixCount>,
    val days: List<Pair<String, Int>> = emptyList(),
)

sealed interface StatsState {
    /** A remote scope without a session. */
    data object Disabled : StatsState
    data object Loading : StatsState
    data object Empty : StatsState
    data object Error : StatsState
    data class Data(val figures: StatsFigures) : StatsState
}

private fun StatsBundle.figures() = StatsFigures(
    blocked7 = blocked7d,
    blocked30 = blocked30d,
    // One action per event, so the calls seen are the sum of the three.
    analysed7 = screened7d + blocked7d + allowed7d,
    allowed7 = allowed7d,
    prefixes = topPrefixes.take(5),
)

/** A remote scope is built from [remote] alone: device numbers never stand under its name (AND-12). */
fun statsState(
    scope: StatsScope,
    signedIn: Boolean,
    device: StatsFigures?,
    remote: Result<StatsBundle>?,
): StatsState {
    val figures = if (scope == StatsScope.DEVICE) {
        device ?: return StatsState.Loading
    } else {
        if (!signedIn) return StatsState.Disabled
        val result = remote ?: return StatsState.Loading
        result.getOrNull()?.figures() ?: return StatsState.Error
    }
    return if (figures.blocked30 == 0) StatsState.Empty else StatsState.Data(figures)
}

private val dayLabels = listOf("lun.", "mar.", "mer.", "jeu.", "ven.", "sam.", "dim.")

/** The device figures count blocked calls only; the journal also holds allowed ones. */
fun deviceFigures(journal: List<JournalEntry>, now: Instant, zone: ZoneId): StatsFigures {
    val calls = journal.mapNotNull { entry ->
        runCatching { entry to Instant.parse(entry.at) }.getOrNull()
    }
    fun within(days: Long) = calls.filter { (_, at) -> !at.isBefore(now.minus(days, ChronoUnit.DAYS)) }
    val week = within(7)
    val month = within(30)
    val today = now.atZone(zone).toLocalDate()
    return StatsFigures(
        blocked7 = week.count { it.first.blocked },
        blocked30 = month.count { it.first.blocked },
        analysed7 = week.size,
        allowed7 = week.count { !it.first.blocked },
        prefixes = month.filter { it.first.blocked && it.first.pattern.isNotBlank() }
            .groupingBy { it.first.pattern }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { PrefixCount(it.key, it.value) },
        // Seven bars ending today.
        days = (6 downTo 0).map { ago ->
            val day = today.minusDays(ago.toLong())
            val label = if (ago == 0) "auj." else dayLabels[day.dayOfWeek.value - 1]
            label to calls.count { (entry, at) -> entry.blocked && at.atZone(zone).toLocalDate() == day }
        },
    )
}

@Composable
fun StatsScreen(onConnect: () -> Unit) {
    val app = NmccApp.instance
    var scope by rememberSaveable { mutableStateOf(StatsScope.DEVICE) }
    val baseUrl by app.prefs.baseUrl.collectAsState(initial = "")
    var device by remember { mutableStateOf<StatsFigures?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    // Keyed by scope and attempt: the answer for one is never shown under another.
    var remote by remember(scope, attempt) { mutableStateOf<Result<StatsBundle>?>(null) }
    // Read at each recomposition: a refused session drops its cookie.
    val signedIn = app.api.hasSessionCookie(baseUrl)

    LaunchedEffect(Unit) {
        device = withContext(Dispatchers.IO) {
            deviceFigures(parseJournal(app.prefs.getBlockedJournalJson()), Instant.now(), ZoneId.systemDefault())
        }
    }
    LaunchedEffect(scope, attempt, baseUrl) {
        if (scope == StatsScope.DEVICE || !app.api.hasSessionCookie(baseUrl)) return@LaunchedEffect
        remote = withContext(Dispatchers.IO) {
            runCatching {
                if (scope == StatsScope.ACCOUNT) app.api.statsMe(baseUrl) else app.api.statsInstance(baseUrl)
            }
        }
    }

    StatsContent(
        scope = scope,
        signedIn = signedIn,
        state = statsState(scope, signedIn, device, remote),
        onScope = { scope = it },
        onConnect = onConnect,
        onRetry = { attempt++ },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsContent(
    scope: StatsScope,
    signedIn: Boolean,
    state: StatsState,
    onScope: (StatsScope) -> Unit,
    onConnect: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            StatsScope.entries.forEachIndexed { index, item ->
                SegmentedButton(
                    selected = scope == item,
                    onClick = { onScope(item) },
                    enabled = signedIn || item == StatsScope.DEVICE,
                    shape = SegmentedButtonDefaults.itemShape(index, StatsScope.entries.size),
                    icon = {},
                ) { Text(item.label, maxLines = 1) }
            }
        }
        if (!signedIn) {
            Column {
                Text(
                    "Connectez une instance pour voir ces chiffres.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onConnect) { Text("Connecter une instance") }
            }
        }
        when (state) {
            StatsState.Disabled -> Unit
            StatsState.Loading -> Skeleton()
            StatsState.Empty -> EmptyState(
                NmccIllustration.Repos,
                "Pas encore de chiffres",
                "Les appels bloqués seront comptés ici dès le premier.",
                Modifier.fillMaxWidth().padding(top = 32.dp),
            )
            StatsState.Error -> Column {
                Text(
                    "Impossible de charger ces chiffres. Vérifiez votre connexion Internet.",
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onRetry) { Text("Réessayer") }
            }
            is StatsState.Data -> Figures(scope, state.figures)
        }
    }
}

@Composable
private fun Figures(scope: StatsScope, figures: StatsFigures) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Tile(figures.blocked7.toString(), "7 derniers jours", Modifier.weight(1f))
        Tile(figures.blocked30.toString(), "30 derniers jours", Modifier.weight(1f))
    }
    if (scope == StatsScope.DEVICE) {
        DayChart(figures.days)
    } else {
        val who = if (scope == StatsScope.INSTANCE) ", tous membres confondus" else ""
        Text(
            "Sur 7 jours$who : ${figures.analysed7} appels analysés, ${figures.allowed7} autorisés.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (figures.prefixes.isNotEmpty()) {
        // The server ranks all calls, not only the blocked ones: the remote title says so.
        PrefixShares(
            if (scope == StatsScope.DEVICE) "Débuts de numéro les plus bloqués" else "Débuts de numéro les plus fréquents",
            figures.prefixes,
        )
    }
    if (scope != StatsScope.DEVICE) {
        Muted("Le détail par jour n’existe que pour « Cet appareil ».")
    }
}

@Composable
private fun Muted(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** A "Bloqués" count; a null value draws its placeholder. */
@Composable
private fun Tile(value: String?, period: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Bloqués", style = MaterialTheme.typography.labelLarge)
            if (value == null) {
                Placeholder(Modifier.width(64.dp).height(44.dp))
            } else {
                Text(value, style = MaterialTheme.typography.displaySmall)
            }
            Muted(period)
        }
    }
}

@Composable
private fun Placeholder(modifier: Modifier) {
    Box(
        modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
}

@Composable
private fun Skeleton() {
    Column(
        Modifier.semantics(mergeDescendants = true) { contentDescription = "Chargement des chiffres" },
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Tile(null, "7 derniers jours", Modifier.weight(1f))
            Tile(null, "30 derniers jours", Modifier.weight(1f))
        }
        listOf(1f, 0.85f, 0.6f).forEach { Placeholder(Modifier.fillMaxWidth(it).height(24.dp)) }
    }
}

@Composable
private fun DayChart(days: List<Pair<String, Int>>) {
    val max = days.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Appels bloqués par jour", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.fillMaxWidth().height(140.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            days.forEach { (label, count) ->
                Column(
                    modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(count.toString(), style = MaterialTheme.typography.labelSmall)
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .width(18.dp)
                            .height((96f * count / max).dp.coerceAtLeast(if (count == 0) 2.dp else 8.dp))
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

/** Plain proportional bars with the count as text: they are shares, not progress (AND-22). */
@Composable
private fun PrefixShares(title: String, prefixes: List<PrefixCount>) {
    val max = prefixes.maxOf { it.count }.coerceAtLeast(1)
    val figures = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_FIGURES)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Muted("30 derniers jours")
        prefixes.forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // An exact rule gives a whole number (10 digits or more): no ellipsis, and room for it.
                val label = formatPhone(item.prefix) + if (item.prefix.length < 10) "…" else ""
                Text(label, style = figures, modifier = Modifier.widthIn(min = 112.dp))
                Box(
                    Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(item.count.toFloat() / max)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                Text("${item.count}", style = figures, textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
            }
        }
    }
}
