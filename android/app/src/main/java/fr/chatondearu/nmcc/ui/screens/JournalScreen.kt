package fr.chatondearu.nmcc.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.matcher.MatchType
import fr.chatondearu.nmcc.matcher.RuleEffect
import fr.chatondearu.nmcc.matcher.normalizeNumber
import fr.chatondearu.nmcc.network.ApiException
import fr.chatondearu.nmcc.network.SyncRule
import fr.chatondearu.nmcc.store.JournalEntry
import fr.chatondearu.nmcc.store.MatchSource
import fr.chatondearu.nmcc.store.parseJournal
import fr.chatondearu.nmcc.sync.AllowState
import fr.chatondearu.nmcc.sync.allowStateOf
import fr.chatondearu.nmcc.ui.brand.NmccIcons
import fr.chatondearu.nmcc.ui.brand.NmccIllustration
import fr.chatondearu.nmcc.ui.components.EmptyState
import fr.chatondearu.nmcc.ui.components.JournalRow
import fr.chatondearu.nmcc.ui.components.SectionTitle
import fr.chatondearu.nmcc.ui.components.Snackbars
import fr.chatondearu.nmcc.ui.components.TABULAR_FIGURES
import fr.chatondearu.nmcc.ui.components.formatDay
import fr.chatondearu.nmcc.ui.components.formatExpiry
import fr.chatondearu.nmcc.ui.components.formatPhone
import fr.chatondearu.nmcc.ui.components.formatTime
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * Calling code of E.164 digits for the rule form. Null for a country the form does not list:
 * guessing it would rewrite the number.
 */
fun callingCodeOf(digits: String): String? =
    listOf("33", "32", "41", "352").firstOrNull { digits.startsWith(it) }

/** The journal (AND-04, AND-16): where a member corrects a decision. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(
    eventKey: String?,
    snackbars: Snackbars,
    onOpenRules: (RulesTab) -> Unit,
    onPrefillRule: (number: String, effect: String) -> Unit,
    onTestNumber: () -> Unit,
) {
    val app = NmccApp.instance
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val raw by app.prefs.blockedJournalJson.collectAsState(initial = null)
    val entries = remember(raw) { raw?.let(::parseJournal) }
    val baseUrl by app.prefs.baseUrl.collectAsState(initial = "")
    // The deep-linked call opens once: closing the sheet must not reopen it.
    var openKey by rememberSaveable { mutableStateOf(eventKey) }

    if (entries == null) return
    JournalContent(entries, onOpen = { openKey = it.key }, onTestNumber = onTestNumber)

    val open = entries.firstOrNull { it.key == openKey } ?: return
    val rule by produceState<SyncRule?>(null, open.key) {
        val effect = if (open.blocked) RuleEffect.BLOCK else RuleEffect.ALLOW
        value = app.store.loadSyncRules()
            .firstOrNull { it.effect == effect && normalizeNumber(it.pattern) == open.pattern }
    }

    fun blockForGood(number: String) {
        openKey = null
        scope.launch {
            val result = app.sync.createPersonalRule(
                pattern = number,
                matchType = "exact",
                ttlPreset = "permanent",
                // The journal holds full international numbers: no country expansion.
                countryCallingCode = null,
                effect = "block",
            )
            val created = result.getOrDefault(emptyList())
            when {
                result.isFailure -> snackbars.show(result.exceptionOrNull()?.message ?: "Échec du blocage")
                created.isEmpty() -> snackbars.show("Une règle bloque déjà ce numéro", "Voir") { onOpenRules(RulesTab.BLOCKED) }
                else -> snackbars.show("${formatPhone(number)} bloqué définitivement", "Annuler") {
                    if (created.map { app.sync.deletePersonalRule(it) }.any { it.isFailure }) {
                        snackbars.show("Échec de l’annulation : supprimez la règle dans Règles")
                    }
                }
            }
        }
    }

    val allow by produceState<AllowState?>(null, open.key) {
        value = open.digits?.let { allowStateOf(app.store.loadSyncRules(), it) }
    }

    // On the snackbar scope: the change and its undo survive leaving the screen.
    fun changeAllow(done: String, failed: String, change: suspend () -> Result<suspend () -> Result<Unit>>) {
        openKey = null
        snackbars.launch {
            change().fold(
                onSuccess = { undo ->
                    snackbars.show(done, "Annuler") {
                        if (undo().isFailure) snackbars.show("Échec de l’annulation : vérifiez dans Règles")
                    }
                },
                onFailure = {
                    // 409: the instance keeps expired rules, which the phone no longer sees.
                    val twin = (it as? ApiException)?.status == 409
                    snackbars.show(if (twin) "L’instance a déjà une ancienne règle pour ce numéro" else failed)
                },
            )
        }
    }

    ModalBottomSheet(onDismissRequest = { openKey = null }) {
        EntrySheet(
            entry = open,
            rule = rule,
            allow = allow,
            onAllow = { number ->
                changeAllow("${formatPhone(number)} autorisé", "Échec de l’autorisation") {
                    app.sync.allowNumber(number)
                }
            },
            onRemoveAllow = { number ->
                changeAllow("${formatPhone(number)} retiré des numéros autorisés", "Échec du retrait") {
                    app.sync.removeAllow(number)
                }
            },
            onPrefill = { number, effect ->
                openKey = null
                onPrefillRule(number, effect)
            },
            onBlockForGood = ::blockForGood,
            signedIn = app.api.hasSessionCookie(baseUrl),
            onPropose = { number ->
                openKey = null
                snackbars.propose(formatPhone(number)) { app.sync.proposeNumber(number) }
            },
            onCopy = { number ->
                context.getSystemService(ClipboardManager::class.java)
                    ?.setPrimaryClip(ClipData.newPlainText("Numéro", formatPhone(number)))
                openKey = null
                // Android 13+ confirms a copy by itself.
                if (Build.VERSION.SDK_INT < 33) snackbars.show("Numéro copié")
            },
            onOpenRules = {
                openKey = null
                onOpenRules(rulesTab(open.source, open.blocked))
            },
        )
    }
}

@Composable
fun JournalContent(
    entries: List<JournalEntry>,
    onOpen: (JournalEntry) -> Unit,
    onTestNumber: () -> Unit,
    now: Instant = Instant.now(),
) {
    if (entries.isEmpty()) {
        EmptyState(
            NmccIllustration.entries[1],
            "Aucun appel filtré pour l’instant",
            "Les appels bloqués et autorisés apparaîtront ici.",
            Modifier.fillMaxSize(),
        ) {
            FilledTonalButton(onTestNumber) { Text("Tester un numéro") }
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        entries.groupBy { formatDay(it.at, now) }.forEach { (day, calls) ->
            item { SectionTitle(day) }
            items(calls) { call -> JournalRow(call, formatTime(call.at), onClick = { onOpen(call) }) }
        }
        item {
            Text(
                "Les 100 derniers appels filtrés. Les tests de numéro n’y figurent pas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun EntrySheet(
    entry: JournalEntry,
    rule: SyncRule?,
    allow: AllowState?,
    onAllow: (String) -> Unit,
    onRemoveAllow: (String) -> Unit,
    onPrefill: (number: String, effect: String) -> Unit,
    onBlockForGood: (String) -> Unit,
    signedIn: Boolean,
    onPropose: (String) -> Unit,
    onCopy: (String) -> Unit,
    onOpenRules: () -> Unit,
) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(
                formatPhone(entry.number),
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = TABULAR_FIGURES),
            )
            Text(
                "${if (entry.blocked) "Bloqué" else "Autorisé"} ${formatDay(entry.at).replaceFirstChar { it.lowercase() }} à ${formatTime(entry.at)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        entry.digits?.let { number ->
            allow?.let {
                if (it.allowed) {
                    Text(
                        if (it.prefix == null) {
                            "Ce numéro est autorisé : il sonnera."
                        } else {
                            "Autorisé par le début de numéro ${formatPhone(it.prefix)}… : il sonnera."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                if (it.offersAllow(entry.blocked)) {
                    Action("Autoriser ce numéro", NmccIcons.CheckCircle, support = "En permanence.") { onAllow(number) }
                }
                if (it.exact) {
                    Action("Retirer des numéros autorisés", NmccIcons.Block) { onRemoveAllow(number) }
                }
            }
            if (entry.blocked) {
                // An allow wins over a block: offering it would report a block that does nothing.
                if (allow?.allowed == false) {
                    Action("Bloquer définitivement", NmccIcons.Block) { onBlockForGood(number) }
                }
            } else {
                Action("Bloquer ce numéro", NmccIcons.Block) { onPrefill(number, "block") }
            }
            proposableNumber(entry)?.let {
                Action(
                    PROPOSE_LABEL,
                    NmccIcons.Group,
                    support = PROPOSE_SIGNED_OUT.takeUnless { signedIn },
                    enabled = signedIn,
                ) { onPropose(it) }
            }
            Action("Copier le numéro", NmccIcons.Copy) { onCopy(number) }
        }
        val fromList = entry.source == MatchSource.LIST_ARCEP || entry.source == MatchSource.LIST_SHARED
        if (entry.pattern.isNotBlank()) {
            HorizontalDivider()
            SectionTitle("Règle appliquée")
            ListItem(
                modifier = Modifier.clickable(onClick = onOpenRules),
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                // The ellipsis says "prefix": not on an exact rule.
                headlineContent = {
                    val prefix = fromList || rule?.matchType == MatchType.PREFIX
                    Text(formatPhone(entry.pattern) + if (prefix) "…" else "")
                },
                supportingContent = {
                    Text(
                        when {
                            fromList -> "${entry.source?.label} · Bloquer"
                            rule != null -> "Règle personnelle · " +
                                "${if (rule.effect == RuleEffect.ALLOW) "Autoriser" else "Bloquer"} · ${formatExpiry(rule.expiresAt)}"
                            else -> "Cette règle n’existe plus"
                        },
                    )
                },
                trailingContent = { Icon(NmccIcons.Chevron, contentDescription = null) },
            )
        }
    }
}

@Composable
private fun Action(
    label: String,
    icon: ImageVector,
    support: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    // Material's disabled opacity; the explanation below stays readable.
    val dimmed = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val colors = if (enabled) {
        ListItemDefaults.colors(containerColor = Color.Transparent)
    } else {
        ListItemDefaults.colors(containerColor = Color.Transparent, headlineColor = dimmed, leadingIconColor = dimmed)
    }
    ListItem(
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick),
        colors = colors,
        leadingContent = { Icon(icon, contentDescription = null) },
        headlineContent = { Text(label) },
        supportingContent = support?.let { { Text(it) } },
    )
}
