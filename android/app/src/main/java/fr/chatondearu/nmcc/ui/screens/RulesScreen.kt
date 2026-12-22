package fr.chatondearu.nmcc.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.matcher.MatchType
import fr.chatondearu.nmcc.matcher.RuleEffect
import fr.chatondearu.nmcc.matcher.expandCountryPrefixPatterns
import fr.chatondearu.nmcc.network.SyncListEntry
import fr.chatondearu.nmcc.network.SyncRule
import fr.chatondearu.nmcc.ui.components.TtlChipRow
import fr.chatondearu.nmcc.ui.components.ttlChipLabel
import kotlinx.coroutines.launch

private data class CountryOption(val callingCode: String, val label: String)

private val countryOptions = listOf(
    CountryOption("33", "France (+33)"),
    CountryOption("32", "Belgique (+32)"),
    CountryOption("41", "Suisse (+41)"),
    CountryOption("352", "Luxembourg (+352)"),
)

private enum class RulesTab { DEFAULT, PERSONAL }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesScreen(prefillNumber: String? = null, prefillEffect: String? = null) {
    val app = NmccApp.instance
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(RulesTab.PERSONAL) }
    var personalRules by remember { mutableStateOf<List<SyncRule>>(emptyList()) }
    var defaultEntries by remember { mutableStateOf<List<SyncListEntry>>(emptyList()) }
    // Null: a prefilled international number, saved as is.
    var countryCode by remember {
        mutableStateOf(if (prefillNumber == null) "33" else callingCodeOf(prefillNumber))
    }
    var countryExpanded by remember { mutableStateOf(false) }
    var pattern by remember { mutableStateOf(prefillNumber.orEmpty()) }
    var matchType by remember { mutableStateOf(if (prefillNumber == null) "prefix" else "exact") }
    var effect by remember { mutableStateOf(prefillEffect ?: "block") }
    var ttl by remember { mutableStateOf("7d") }
    var message by remember { mutableStateOf<String?>(null) }
    var rulePendingDelete by remember { mutableStateOf<SyncRule?>(null) }

    // A number prefilled from the journal can come from a country the menu does not list.
    val selectedCountry = countryOptions.firstOrNull { it.callingCode == countryCode }
        ?: CountryOption("", "Numéro international")
    val preview = remember(countryCode, pattern) {
        val code = countryCode
        if (code == null) {
            listOf(pattern.filter { it.isDigit() }).filter { it.length >= 2 }
        } else {
            runCatching { expandCountryPrefixPatterns(code, pattern) }.getOrDefault(emptyList())
        }
    }

    fun reload() {
        scope.launch {
            personalRules = app.store.loadSyncRules()
            defaultEntries = app.store.loadAllListEntries()
        }
    }

    LaunchedEffect(Unit) { reload() }

    rulePendingDelete?.let { rule ->
        AlertDialog(
            onDismissRequest = { rulePendingDelete = null },
            title = { Text("Supprimer la règle ?") },
            text = {
                Text(
                    "Le motif ${rule.pattern} sera retiré de vos règles personnelles. " +
                        "Cette action est irréversible.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            app.sync.deletePersonalRule(rule.id).fold(
                                onSuccess = {
                                    rulePendingDelete = null
                                    reload()
                                },
                                onFailure = {
                                    message = it.message ?: "Échec de la suppression"
                                    rulePendingDelete = null
                                },
                            )
                        }
                    },
                ) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = { rulePendingDelete = null }) {
                    Text("Annuler")
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 24.dp),
    ) {
        item {
            Text(
                "Tranches officielles FR (intégrées) et vos règles personnelles. Activez ou désactivez. " +
                    "Le rôle de filtrage doit être actif (Accueil).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == RulesTab.DEFAULT,
                    onClick = { tab = RulesTab.DEFAULT },
                    label = { Text("Liste FR (${defaultEntries.size})") },
                )
                FilterChip(
                    selected = tab == RulesTab.PERSONAL,
                    onClick = { tab = RulesTab.PERSONAL },
                    label = { Text("Personnelles (${personalRules.size})") },
                )
            }
        }

        if (tab == RulesTab.PERSONAL) {
            item {
                Text("Indicatif", style = MaterialTheme.typography.labelLarge)
                ExposedDropdownMenuBox(
                    expanded = countryExpanded,
                    onExpandedChange = { countryExpanded = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                ) {
                    OutlinedTextField(
                        value = selectedCountry.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Pays") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(countryExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = countryExpanded,
                        onDismissRequest = { countryExpanded = false },
                    ) {
                        countryOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    countryCode = option.callingCode
                                    countryExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = { Text("Chiffres locaux (ex. 783 ou 0783)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    supportingText = {
                        if (preview.isNotEmpty()) {
                            Text("Sera enregistré : ${preview.joinToString(" · ")}")
                        }
                    },
                )
            }

            item {
                Text("Correspondance", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    listOf("prefix" to "Préfixe", "exact" to "Exact").forEach { (value, label) ->
                        FilterChip(
                            selected = matchType == value,
                            onClick = { matchType = value },
                            label = { Text(label) },
                        )
                    }
                }
            }

            item {
                Text("Effet", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    listOf("block" to "Bloquer", "allow" to "Autoriser").forEach { (value, label) ->
                        FilterChip(
                            selected = effect == value,
                            onClick = { effect = value },
                            label = { Text(label) },
                        )
                    }
                }
            }

            item {
                Text("Durée", style = MaterialTheme.typography.labelLarge)
                TtlChipRow(selected = ttl, onSelect = { ttl = it })
            }

            item {
                Button(
                    onClick = {
                        scope.launch {
                            message = app.sync.createPersonalRule(
                                pattern = pattern,
                                matchType = matchType,
                                ttlPreset = ttl,
                                countryCallingCode = countryCode,
                                effect = effect,
                            ).fold(
                                onSuccess = {
                                    val saved = preview.joinToString(", ")
                                    pattern = ""
                                    reload()
                                    "Enregistré : $saved"
                                },
                                onFailure = { it.message ?: "Échec de la création" },
                            )
                        }
                    },
                    enabled = pattern.filter { it.isDigit() }.length >= 2,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Ajouter une règle personnelle")
                }
                if (message != null) {
                    Text(
                        message!!,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            items(personalRules.filter { it.ttlPreset == ttl }, key = { it.id }) { rule ->
                RuleToggleRow(
                    title = rule.pattern,
                    subtitle = "${if (rule.effect == RuleEffect.ALLOW) "autoriser" else "bloquer"} · " +
                        "${if (rule.matchType == MatchType.EXACT) "exact" else "préfixe"} · ${ttlChipLabel(rule.ttlPreset)}" +
                        (rule.expiresAt?.let { " · expire $it" } ?: " · permanente"),
                    checked = rule.active,
                    onCheckedChange = { enabled ->
                        scope.launch {
                            app.store.setPersonalRuleActive(rule.id, enabled)
                            reload()
                        }
                    },
                    onDelete = { rulePendingDelete = rule },
                )
            }

            if (personalRules.none { it.ttlPreset == ttl }) {
                item {
                    Text("Aucune règle pour cette durée", style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            item {
                Text(
                    "Préfixes ARCEP NPV / démarchage intégrés. Désactivez ceux que vous voulez laisser passer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(defaultEntries, key = { it.id }) { entry ->
                RuleToggleRow(
                    title = entry.pattern,
                    subtitle = "liste · ${entry.id}",
                    checked = entry.active,
                    onCheckedChange = { enabled ->
                        scope.launch {
                            app.store.setListEntryActive(entry.id, enabled)
                            reload()
                        }
                    },
                )
            }
            if (defaultEntries.isEmpty()) {
                item {
                    Text("Liste vide", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun RuleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        if (onDelete != null) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Supprimer",
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
