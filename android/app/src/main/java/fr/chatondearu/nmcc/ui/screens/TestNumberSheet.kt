package fr.chatondearu.nmcc.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.matcher.ScreenAction
import fr.chatondearu.nmcc.matcher.ScreenDecision
import fr.chatondearu.nmcc.prefs.AppPrefs
import fr.chatondearu.nmcc.screening.decideIncoming
import fr.chatondearu.nmcc.screening.hasContactsPermission
import fr.chatondearu.nmcc.store.LocalRuleStore
import fr.chatondearu.nmcc.store.MatchSource
import fr.chatondearu.nmcc.store.OfflineBootstrap
import fr.chatondearu.nmcc.store.matchSource
import fr.chatondearu.nmcc.ui.components.SectionTitle
import fr.chatondearu.nmcc.ui.components.StatusPill
import fr.chatondearu.nmcc.ui.components.formatDay
import fr.chatondearu.nmcc.ui.components.formatPhone
import fr.chatondearu.nmcc.ui.components.formatTime
import fr.chatondearu.nmcc.ui.components.formatTypedNumber
import kotlinx.coroutines.launch
import org.json.JSONObject

data class NumberTest(val number: String, val decision: ScreenDecision, val source: MatchSource?)

/** What screening would do with [raw]. Writes nothing: no journal, no stats, no event (AND-02). */
suspend fun testNumber(context: Context, prefs: AppPrefs, store: LocalRuleStore, raw: String): NumberTest {
    OfflineBootstrap.ensureBundledList(context, prefs)
    val decision = decideIncoming(context, prefs, store, raw)
    val contactsOnly = prefs.getContactsOnly() && hasContactsPermission(context)
    return NumberTest(raw, decision, matchSource(decision, store.loadAllListEntries(), contactsOnly))
}

private fun lastScreenedCall(raw: String): String? = runCatching {
    val o = JSONObject(raw)
    // The simulator of earlier versions wrote here too: that is not a call Android sent.
    if (o.optString("source") == "simulate") return null
    val at = o.getString("at")
    val number = o.optString("normalized").ifBlank { o.optString("raw") }
    listOfNotNull(
        "${formatDay(at)} à ${formatTime(at)}",
        number.takeIf { it.isNotBlank() }?.let(::formatPhone),
        if (o.optString("action") == "blocked") "bloqué" else "autorisé",
    ).joinToString(" · ")
}.getOrNull()

@Composable
fun TestNumberSheetContent(onOpenRules: (RulesTab) -> Unit) {
    val app = NmccApp.instance
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var input by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<NumberTest?>(null) }
    val last by app.prefs.lastScreenJson.collectAsState(initial = "")

    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Tester un numéro", style = MaterialTheme.typography.titleLarge)
            Text(
                "Aucun appel n’est passé. Le test n’ajoute rien à l’historique ni aux statistiques.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    result = null
                },
                label = { Text("Numéro à tester") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { scope.launch { result = testNumber(context, app.prefs, app.store, input) } },
                enabled = input.count { it.isDigit() } >= 2,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Tester ce numéro") }
            result?.let { test ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill("Test")
                        val verdict = if (test.decision.action == ScreenAction.BLOCK) "bloqué" else "autorisé"
                        Text("${formatTypedNumber(test.number)} serait $verdict", style = MaterialTheme.typography.titleMedium)
                        val pattern = test.decision.matchedPattern
                        Text(
                            listOfNotNull(test.source?.label, pattern?.let(::formatPhone))
                                .joinToString(", ")
                                .let { if (it.isEmpty()) "Aucune règle ne correspond" else "Règle appliquée : $it" },
                        )
                        if (pattern != null) {
                            val tab = rulesTab(test.source, test.decision.action == ScreenAction.BLOCK)
                            TextButton({ onOpenRules(tab) }) { Text("Voir la règle") }
                        }
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(top = 16.dp))
        SectionTitle("Diagnostic")
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = { Text("Dernier appel transmis par Android") },
            supportingContent = { Text(lastScreenedCall(last) ?: "Aucun pour l’instant") },
        )
        Text(
            "Si cette ligne reste vide après un appel reçu, le filtrage d’appels n’est pas actif sur ce téléphone.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}
