package fr.chatondearu.nmcc.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.matcher.RuleEffect
import fr.chatondearu.nmcc.network.SyncRule
import fr.chatondearu.nmcc.store.OfflineBootstrap
import fr.chatondearu.nmcc.ui.brand.NmccIcons
import fr.chatondearu.nmcc.ui.brand.NmccIllustration
import fr.chatondearu.nmcc.ui.components.EmptyState
import fr.chatondearu.nmcc.ui.components.RuleRow
import fr.chatondearu.nmcc.ui.components.SectionTitle
import fr.chatondearu.nmcc.ui.components.Snackbars
import kotlinx.coroutines.launch
import java.time.Instant

/** What the row menu and the switches ask for. */
data class RuleActions(
    val onToggle: (RuleRowModel, Boolean) -> Unit = { _, _ -> },
    val onRenew: (RuleRowModel) -> Unit = {},
    val onMakePermanent: (RuleRowModel) -> Unit = {},
    val onDelete: (RuleRowModel) -> Unit = {},
    val onPropose: (RuleRowModel) -> Unit = {},
    val onToggleEntry: (ListRowModel, Boolean) -> Unit = { _, _ -> },
    val onRefreshList: () -> Unit = {},
)

/** Personal rules and the shared list (AND-03, 07, 10, 11, 20). */
@Composable
fun RulesScreen(tab: RulesTab, onTab: (RulesTab) -> Unit, snackbars: Snackbars) {
    val app = NmccApp.instance
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val rulesJson by app.prefs.rulesJson.collectAsState(initial = null)
    val listJsons by app.prefs.listJsons.collectAsState(initial = null)
    val rules by produceState<List<RuleRowModel>?>(null, rulesJson) {
        if (rulesJson != null) value = ruleRows(app.store.loadSyncRules())
    }
    val entries by produceState<List<ListRowModel>?>(null, listJsons) {
        if (listJsons != null) value = listRows(app.store.loadAllListEntries())
    }

    // A failed call leaves the row as it was: the store is only written on success.
    fun lifecycle(row: RuleRowModel, done: String, failed: String, call: suspend (String) -> Result<Unit>) {
        scope.launch {
            val results = row.ids.map { call(it) }
            if (results.all { it.isSuccess }) {
                snackbars.show("Règle ${row.title} $done")
            } else {
                snackbars.show("Impossible de $failed la règle ${row.title}", "Réessayer") {
                    lifecycle(row, done, failed, call)
                }
            }
        }
    }

    suspend fun restore(deleted: List<SyncRule>, expired: Boolean) {
        // A lapsed copy hidden behind a live one must not come back with a fresh duration.
        val wanted = if (expired) {
            deleted
        } else {
            deleted.filter { rule -> rule.expiresAt?.let { Instant.parse(it) > Instant.now() } ?: true }
        }
        // An expired rule comes back with a fresh duration, so on.
        val restored = app.sync.restorePersonalRules(wanted, if (expired) emptyList() else wanted.filterNot { it.active })
        snackbars.show(if (restored.isSuccess) "Règle rétablie" else "Échec du rétablissement de la règle")
    }

    fun delete(row: RuleRowModel, already: List<SyncRule> = emptyList()) {
        scope.launch {
            val (done, left) = row.rules.partition { app.sync.deletePersonalRule(it.id).isSuccess }
            val deleted = already + done
            if (left.isEmpty()) {
                snackbars.show("Règle ${row.title} supprimée", "Annuler") { restore(deleted, row.expired) }
            } else {
                snackbars.show("Impossible de supprimer la règle ${row.title}", "Réessayer") {
                    delete(row.copy(rules = left), deleted)
                }
            }
        }
    }

    val baseUrl by app.prefs.baseUrl.collectAsState(initial = "")

    RulesContent(
        signedIn = app.api.hasSessionCookie(baseUrl),
        rules = rules ?: return,
        entries = entries ?: return,
        tab = tab,
        onTab = onTab,
        actions = RuleActions(
            onToggle = { row, on -> scope.launch { row.ids.forEach { app.store.setPersonalRuleActive(it, on) } } },
            onRenew = { lifecycle(it, "prolongée", "prolonger", app.sync::renewRule) },
            onMakePermanent = { lifecycle(it, "rendue permanente", "rendre permanente", app.sync::makeRulePermanent) },
            onDelete = { delete(it) },
            onPropose = { row ->
                proposableRule(row)?.let { rule ->
                    snackbars.propose(row.title) { app.sync.proposeToGlobal(rule) }
                }
            },
            onToggleEntry = { row, on -> scope.launch { row.ids.forEach { app.store.setListEntryActive(it, on) } } },
            onRefreshList = {
                scope.launch {
                    val result = if (app.prefs.getBaseUrl().isBlank()) {
                        runCatching { OfflineBootstrap.ensureBundledList(context, app.prefs) }
                    } else {
                        app.sync.syncAll()
                    }
                    if (result.isFailure) snackbars.show("Impossible d’actualiser la liste")
                }
            },
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesContent(
    rules: List<RuleRowModel>,
    entries: List<ListRowModel>,
    tab: RulesTab,
    onTab: (RulesTab) -> Unit,
    actions: RuleActions,
    now: Instant = Instant.now(),
    signedIn: Boolean = false,
) {
    val (allowed, blocked) = rules.partition { it.effect == RuleEffect.ALLOW }
    Column(Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tab.ordinal) {
            listOf(
                RulesTab.BLOCKED to "Bloqués (${blocked.size})",
                RulesTab.ALLOWED to "Autorisés (${allowed.size})",
                RulesTab.SHARED to "Liste partagée (${entries.size})",
            ).forEach { (value, label) ->
                Tab(tab == value, onClick = { onTab(value) }, text = { Text(label, textAlign = TextAlign.Center) })
            }
        }
        // A list per tab: the scroll position and an open menu do not carry over.
        key(tab) {
            when (tab) {
                RulesTab.BLOCKED -> PersonalList(blocked, tab, actions, now, signedIn)
                RulesTab.ALLOWED -> PersonalList(allowed, tab, actions, now, signedIn)
                RulesTab.SHARED -> SharedList(entries, actions)
            }
        }
    }
}

@Composable
private fun PersonalList(
    rules: List<RuleRowModel>,
    tab: RulesTab,
    actions: RuleActions,
    now: Instant,
    signedIn: Boolean,
) {
    val allow = tab == RulesTab.ALLOWED
    if (rules.isEmpty()) {
        // Its one action is the FAB of the frame.
        EmptyState(
            NmccIllustration.Regles,
            if (allow) "Aucun numéro autorisé" else "Aucune règle de blocage",
            if (allow) {
                "Ajoutez ici une personne ou un professionnel dont le numéro est dans une tranche bloquée."
            } else {
                "Bloquez un numéro, ou tous les numéros qui commencent de la même façon."
            },
            Modifier.fillMaxSize(),
        )
        return
    }
    // Room under the last row for the FAB.
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
        if (allow) item { TabNote("Ces numéros sonnent toujours, même s’ils sont dans une tranche bloquée.") }
        items(rules, key = { it.ids.first() }) { row ->
            RuleRow(
                title = row.title,
                support = row.support(now),
                checked = row.active,
                onCheckedChange = { actions.onToggle(row, it) },
                enabled = !row.expired,
                menu = { RuleMenu(row, actions, signedIn) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun RuleMenu(row: RuleRowModel, actions: RuleActions, signedIn: Boolean) {
    var open by remember { mutableStateOf(false) }

    @Composable
    fun item(label: String, onClick: (RuleRowModel) -> Unit) {
        DropdownMenuItem(
            text = { Text(label) },
            onClick = {
                open = false
                onClick(row)
            },
        )
    }

    IconButton(onClick = { open = true }) {
        Icon(NmccIcons.More, contentDescription = "Actions pour la règle ${row.title}")
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        if (!row.permanent) {
            item(renewLabel(row.ttlPreset), actions.onRenew)
            item("Rendre permanente", actions.onMakePermanent)
        }
        if (proposableRule(row) != null) {
            DropdownMenuItem(
                text = {
                    Column {
                        Text(PROPOSE_LABEL)
                        // Its own colour: the explanation stays readable while the item is disabled.
                        if (!signedIn) {
                            Text(
                                PROPOSE_SIGNED_OUT,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                enabled = signedIn,
                onClick = {
                    open = false
                    actions.onPropose(row)
                },
            )
        }
        DropdownMenuItem(
            text = { Text("Supprimer", color = MaterialTheme.colorScheme.error) },
            onClick = {
                open = false
                actions.onDelete(row)
            },
        )
    }
}

@Composable
private fun SharedList(entries: List<ListRowModel>, actions: RuleActions) {
    if (entries.isEmpty()) {
        EmptyState(
            NmccIllustration.Regles,
            "Liste vide",
            "Aucun début de numéro partagé sur ce téléphone.",
            Modifier.fillMaxSize(),
        ) {
            FilledTonalButton(actions.onRefreshList) { Text("Actualiser la liste") }
        }
        return
    }
    val (arcep, added) = entries.partition { it.arcep }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            TabNote(
                "Débuts de numéro bloqués pour tous les membres. Désactivez ceux que vous voulez " +
                    "laisser passer sur ce téléphone.",
            )
        }
        listOf("Liste partagée" to added, "Liste ARCEP" to arcep).forEach { (source, rows) ->
            if (rows.isEmpty()) return@forEach
            item { SectionTitle("$source (${rows.size})") }
            items(rows, key = { it.ids.first() }) { row ->
                RuleRow(
                    title = row.title,
                    support = row.support,
                    checked = row.active,
                    onCheckedChange = { actions.onToggleEntry(row, it) },
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun TabNote(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
    )
}

@Composable
fun AddRuleFab(tab: RulesTab, onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = { Icon(NmccIcons.Add, contentDescription = null) },
        text = { Text(if (tab == RulesTab.ALLOWED) "Autoriser un numéro" else "Bloquer un numéro") },
    )
}
