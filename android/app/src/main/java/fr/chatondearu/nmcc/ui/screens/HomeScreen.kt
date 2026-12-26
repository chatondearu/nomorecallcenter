package fr.chatondearu.nmcc.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.screening.ScreeningRole
import fr.chatondearu.nmcc.screening.hasContactsPermission
import fr.chatondearu.nmcc.store.JournalEntry
import fr.chatondearu.nmcc.store.parseJournal
import fr.chatondearu.nmcc.ui.brand.NmccIcons
import fr.chatondearu.nmcc.ui.brand.ProtectionLight
import fr.chatondearu.nmcc.ui.components.JournalRow
import fr.chatondearu.nmcc.ui.components.SectionTitle
import fr.chatondearu.nmcc.ui.components.formatRelative
import java.time.Instant

enum class Protection { ACTIVE, CONTACTS_ONLY, INACTIVE, UNAVAILABLE }

/** A status screen (AND-01): the protection card and the last three calls. */
@Composable
fun HomeScreen(onActivate: () -> Unit, onOpenJournal: (key: String?) -> Unit) {
    val app = NmccApp.instance
    val context = LocalContext.current
    val raw by app.prefs.blockedJournalJson.collectAsState(initial = "[]")
    val contactsOnly by app.prefs.contactsOnly.collectAsState(initial = false)

    fun roleState() =
        ScreeningRole.holdsCallScreeningRole(context) to ScreeningRole.isRoleAvailable(context)
    var role by remember { mutableStateOf(roleState()) }
    var contactsGranted by remember { mutableStateOf(hasContactsPermission(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        role = roleState()
        contactsGranted = hasContactsPermission(context)
    }

    val (held, available) = role
    HomeContent(
        protection = when {
            !available -> Protection.UNAVAILABLE
            !held -> Protection.INACTIVE
            contactsOnly && contactsGranted -> Protection.CONTACTS_ONLY
            else -> Protection.ACTIVE
        },
        calls = remember(raw) { parseJournal(raw).take(3) },
        onActivate = onActivate,
        onOpenJournal = onOpenJournal,
    )
}

@Composable
fun HomeContent(
    protection: Protection,
    calls: List<JournalEntry>,
    onActivate: () -> Unit,
    onOpenJournal: (key: String?) -> Unit,
    now: Instant = Instant.now(),
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ProtectionCard(protection, onActivate, Modifier.padding(horizontal = 16.dp))
        if (protection != Protection.UNAVAILABLE) {
            SectionTitle("Derniers appels", Modifier.padding(top = 16.dp))
            if (calls.isEmpty()) {
                Text(
                    "Aucun appel filtré pour l’instant.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            calls.forEach { call ->
                JournalRow(call, formatRelative(call.at, now), onClick = { onOpenJournal(call.key) })
            }
            TextButton(onClick = { onOpenJournal(null) }, Modifier.padding(horizontal = 4.dp)) {
                Text("Tout l’historique")
            }
        }
    }
}

@Composable
private fun ProtectionCard(protection: Protection, onActivate: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (protection) {
        Protection.ACTIVE, Protection.CONTACTS_ONLY -> scheme.primary to scheme.onPrimary
        Protection.INACTIVE -> scheme.errorContainer to scheme.onErrorContainer
        Protection.UNAVAILABLE -> scheme.surfaceContainerHigh to scheme.onSurface
    }
    val lit = protection == Protection.ACTIVE || protection == Protection.CONTACTS_ONLY
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        Box(Modifier.heightIn(min = 112.dp)) {
            ProtectionLight(lit = lit, modifier = Modifier.align(Alignment.CenterEnd))
            Column(
                modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 24.dp, end = 72.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        when (protection) {
                            Protection.INACTIVE -> NmccIcons.Error
                            Protection.UNAVAILABLE -> NmccIcons.Info
                            else -> NmccIcons.Shield
                        },
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                    )
                    Column {
                        Text(
                            when (protection) {
                                Protection.INACTIVE -> "Protection inactive"
                                Protection.UNAVAILABLE -> "Filtrage indisponible"
                                else -> "Protection active"
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            when (protection) {
                                Protection.ACTIVE -> "Rejet silencieux des numéros bloqués. Vos contacts sonnent."
                                Protection.CONTACTS_ONLY -> "Contacts uniquement : les numéros inconnus sont rejetés"
                                Protection.INACTIVE -> "Le filtrage d’appels n’est pas activé sur ce téléphone : aucun appel n’est bloqué."
                                Protection.UNAVAILABLE -> "Ce téléphone ne propose pas le filtrage d’appels. nomorecallcenter ne peut pas y bloquer d’appels."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                // The single filled button of the screen.
                if (protection == Protection.INACTIVE) {
                    Button(
                        onClick = onActivate,
                        colors = ButtonDefaults.buttonColors(containerColor = scheme.error, contentColor = scheme.onError),
                    ) { Text("Activer le filtrage") }
                }
            }
        }
    }
}
