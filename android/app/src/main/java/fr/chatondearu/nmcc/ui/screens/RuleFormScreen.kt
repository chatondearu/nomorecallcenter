package fr.chatondearu.nmcc.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.matcher.MatchType
import fr.chatondearu.nmcc.matcher.RuleEffect
import fr.chatondearu.nmcc.network.ApiException
import fr.chatondearu.nmcc.ui.components.Snackbars
import fr.chatondearu.nmcc.ui.components.TtlChipRow
import kotlinx.coroutines.launch

private data class CountryOption(val callingCode: String, val label: String)

private val countryOptions = listOf(
    CountryOption("33", "France (+33)"),
    CountryOption("32", "Belgique (+32)"),
    CountryOption("41", "Suisse (+41)"),
    CountryOption("352", "Luxembourg (+352)"),
)

/** Values are the ones of the API. */
data class RuleDraft(
    /** Null: a prefilled international number of a country the menu does not list. */
    val countryCode: String? = "33",
    val number: String = "",
    val matchType: String = "prefix",
    val effect: String = "block",
    val ttlPreset: String = "7d",
) {
    val type: MatchType get() = if (matchType == "exact") MatchType.EXACT else MatchType.PREFIX
    val ruleEffect: RuleEffect get() = if (effect == "allow") RuleEffect.ALLOW else RuleEffect.BLOCK
}

/** Full-screen rule creation (AND-08, 09). */
@Composable
fun RuleFormScreen(
    prefillNumber: String?,
    prefillEffect: String?,
    prefillMatch: String?,
    prefillTtl: String?,
    snackbars: Snackbars,
    onSaved: (RuleEffect) -> Unit,
    onOpenRules: () -> Unit,
) {
    val app = NmccApp.instance
    val scope = rememberCoroutineScope()
    var countryCode by rememberSaveable {
        mutableStateOf(if (prefillNumber == null) "33" else callingCodeOf(prefillNumber))
    }
    var number by rememberSaveable { mutableStateOf(prefillNumber.orEmpty()) }
    var matchType by rememberSaveable { mutableStateOf(prefillMatch ?: "prefix") }
    var effect by rememberSaveable { mutableStateOf(prefillEffect ?: "block") }
    var ttlPreset by rememberSaveable { mutableStateOf(prefillTtl ?: "7d") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val draft = RuleDraft(countryCode, number, matchType, effect, ttlPreset)

    fun save() {
        error = exactNumberError(draft.countryCode, draft.number, draft.type)
        if (error != null) return
        val title = formatPattern(rulePreview(draft.countryCode, draft.number) ?: return, draft.type)
        saving = true
        scope.launch {
            app.sync.createPersonalRule(
                pattern = draft.number,
                matchType = draft.matchType,
                ttlPreset = draft.ttlPreset,
                countryCallingCode = draft.countryCode,
                effect = draft.effect,
            ).fold(
                onSuccess = { created ->
                    if (created.isEmpty()) {
                        snackbars.show("Une règle existe déjà pour $title", "Voir") { onOpenRules() }
                    } else {
                        snackbars.show("Règle $title ajoutée", "Annuler") {
                            if (created.map { app.sync.deletePersonalRule(it) }.any { it.isFailure }) {
                                snackbars.show("Échec de l’annulation : supprimez la règle dans Règles")
                            }
                        }
                    }
                    onSaved(draft.ruleEffect)
                },
                onFailure = {
                    saving = false
                    error = if ((it as? ApiException)?.status == 409) {
                        "Une règle existe déjà pour $title."
                    } else {
                        "Enregistrement impossible. Vérifiez la connexion, puis réessayez."
                    }
                },
            )
        }
    }

    RuleFormContent(
        draft = draft,
        error = error,
        saving = saving,
        onChange = {
            countryCode = it.countryCode
            number = it.number
            matchType = it.matchType
            effect = it.effect
            ttlPreset = it.ttlPreset
            error = null
        },
        onSave = ::save,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleFormContent(
    draft: RuleDraft,
    error: String?,
    saving: Boolean,
    onChange: (RuleDraft) -> Unit,
    onSave: () -> Unit,
) {
    var countryExpanded by remember { mutableStateOf(false) }
    val preview = rulePreview(draft.countryCode, draft.number)
    val enabled = draft.number.count { it.isDigit() } >= 2 && preview != null

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        ExposedDropdownMenuBox(expanded = countryExpanded, onExpandedChange = { countryExpanded = it }) {
            OutlinedTextField(
                value = countryOptions.firstOrNull { it.callingCode == draft.countryCode }?.label
                    ?: "Numéro international",
                onValueChange = {},
                readOnly = true,
                label = { Text("Pays") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(countryExpanded) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = countryExpanded, onDismissRequest = { countryExpanded = false }) {
                countryOptions.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        onClick = {
                            onChange(draft.copy(countryCode = option.callingCode))
                            countryExpanded = false
                        },
                    )
                }
            }
        }

        OutlinedTextField(
            value = draft.number,
            onValueChange = { onChange(draft.copy(number = it)) },
            label = { Text("Numéro ou début de numéro") },
            singleLine = true,
            isError = error != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            supportingText = {
                Text(
                    error
                        ?: preview?.let {
                            "Sera enregistré : ${formatPattern(it, draft.type)} " +
                                ruleSentence(draft.type, draft.ruleEffect, draft.ttlPreset)
                        }
                        ?: "Ex. 0199 bloque tous les numéros qui commencent ainsi.",
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Choice(
            "La règle s’applique à",
            listOf("prefix" to "Début de numéro", "exact" to "Numéro exact"),
            draft.matchType,
        ) { onChange(draft.copy(matchType = it)) }

        Choice("Effet", listOf("block" to "Bloquer", "allow" to "Autoriser"), draft.effect) {
            onChange(draft.copy(effect = it))
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Durée", style = MaterialTheme.typography.labelLarge)
            TtlChipRow(selected = draft.ttlPreset, onSelect = { onChange(draft.copy(ttlPreset = it)) })
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Button(onClick = onSave, enabled = enabled && !saving, modifier = Modifier.fillMaxWidth()) {
                Text("Enregistrer la règle")
            }
            // A disabled primary says why.
            if (!enabled) {
                Text(
                    "Saisissez au moins 2 chiffres pour enregistrer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Choice(label: String, options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, (value, text) ->
                SegmentedButton(
                    selected = selected == value,
                    onClick = { onSelect(value) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                ) {
                    Text(text)
                }
            }
        }
    }
}
