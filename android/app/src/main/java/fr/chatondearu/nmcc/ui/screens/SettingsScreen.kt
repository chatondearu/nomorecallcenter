package fr.chatondearu.nmcc.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.screening.hasContactsPermission
import fr.chatondearu.nmcc.sms.rememberSmsFilterSetting
import fr.chatondearu.nmcc.ui.components.NavRow
import fr.chatondearu.nmcc.ui.components.RadioRow
import fr.chatondearu.nmcc.ui.components.SettingsSection
import fr.chatondearu.nmcc.ui.components.Snackbars
import fr.chatondearu.nmcc.ui.components.SwitchRow
import fr.chatondearu.nmcc.ui.theme.LocalNmccExtendedColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private fun Context.granted(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
    )
}

data class SettingsState(
    /** The stored choice; it only applies with [contactsAccess]. */
    val contactsOnly: Boolean = false,
    val contactsAccess: Boolean = false,
    val blockHidden: Boolean = false,
    /** Null: no SMS switch (`play` variant). */
    val sms: Boolean? = false,
    val notifyBlocked: Boolean = false,
    /** From the session, not from the stored e-mail. */
    val signedIn: Boolean = false,
    val email: String = "",
    val baseUrl: String = "",
    val version: String = "",
)

data class SettingsActions(
    val onContactsOnly: (Boolean) -> Unit = {},
    val onBlockHidden: (Boolean) -> Unit = {},
    val onSms: (Boolean) -> Unit = {},
    val onNotify: (Boolean) -> Unit = {},
    val onTestNumber: () -> Unit = {},
    val onConnect: () -> Unit = {},
    val onSignOut: () -> Unit = {},
    val onAccount: () -> Unit = {},
    val onAbout: () -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    activity: Activity,
    snackbars: Snackbars,
    onOpenLogin: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenRules: (RulesTab) -> Unit,
) {
    val app = NmccApp.instance
    val scope = rememberCoroutineScope()
    val contactsOnly by app.prefs.contactsOnly.collectAsState(initial = false)
    val blockHidden by app.prefs.blockHiddenNumbers.collectAsState(initial = false)
    val notifyBlocked by app.prefs.notifyBlocked.collectAsState(initial = false)
    val email by app.prefs.email.collectAsState(initial = "")
    val baseUrl by app.prefs.baseUrl.collectAsState(initial = "")

    var contactsAccess by remember { mutableStateOf(hasContactsPermission(activity)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        contactsAccess = hasContactsPermission(activity)
        // Back from the browser, the account may be gone: a refused session signs the app out.
        scope.launch(Dispatchers.IO) {
            val server = app.prefs.getBaseUrl()
            if (app.api.hasSessionCookie(server)) runCatching { app.api.me(server) }
        }
    }
    var testing by rememberSaveable { mutableStateOf(false) }
    var disclosingContacts by rememberSaveable { mutableStateOf(false) }

    fun refused(message: String) = snackbars.show(message, "Ouvrir les réglages") { activity.openAppSettings() }

    val contactsRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        contactsAccess = granted
        // A refusal leaves the stored mode: default when choosing, inactive with a warning after a revocation.
        if (granted) {
            scope.launch { app.prefs.setContactsOnly(true) }
        } else {
            refused("Accès aux contacts refusé : « Contacts uniquement » reste désactivé.")
        }
    }
    val notifyRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        scope.launch { app.prefs.setNotifyBlocked(granted) }
        if (!granted) refused("Notifications refusées : aucune ne sera affichée.")
    }
    val smsSetting = rememberSmsFilterSetting(::refused)

    val version = remember {
        activity.packageManager.getPackageInfo(activity.packageName, 0).versionName.orEmpty()
    }

    SettingsContent(
        state = SettingsState(
            contactsOnly = contactsOnly,
            contactsAccess = contactsAccess,
            blockHidden = blockHidden,
            sms = smsSetting?.on,
            notifyBlocked = notifyBlocked,
            signedIn = app.api.hasSessionCookie(baseUrl),
            email = email,
            baseUrl = baseUrl,
            version = version,
        ),
        actions = SettingsActions(
            onContactsOnly = { on ->
                if (on && !contactsAccess) {
                    disclosingContacts = true
                } else {
                    scope.launch { app.prefs.setContactsOnly(on) }
                }
            },
            onBlockHidden = { on -> scope.launch { app.prefs.setBlockHiddenNumbers(on) } },
            onSms = { on -> smsSetting?.onChange?.invoke(on) },
            onNotify = { on ->
                if (on && Build.VERSION.SDK_INT >= 33 && !activity.granted(Manifest.permission.POST_NOTIFICATIONS)) {
                    notifyRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    scope.launch { app.prefs.setNotifyBlocked(on) }
                }
            },
            onTestNumber = { testing = true },
            onConnect = onOpenLogin,
            onSignOut = {
                scope.launch {
                    app.api.clearCookies()
                    app.prefs.clearSessionLocal()
                }
            },
            // In the browser: the app has no deletion screen of its own.
            onAccount = {
                val url = "$baseUrl/compte"
                runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    .onFailure { snackbars.show("Aucun navigateur : ouvrez $url.") }
            },
            onAbout = onOpenAbout,
        ),
    )

    if (disclosingContacts) {
        ContactsDisclosure(
            onAccept = {
                disclosingContacts = false
                contactsRequest.launch(Manifest.permission.READ_CONTACTS)
            },
            onRefuse = { disclosingContacts = false },
        )
    }

    if (testing) {
        ModalBottomSheet(
            onDismissRequest = { testing = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            TestNumberSheetContent(
                onOpenRules = {
                    testing = false
                    onOpenRules(it)
                },
            )
        }
    }
}

/** The two contacts modes (PRD-172), with a warning when the stored one cannot apply. */
@Composable
private fun ContactsSection(state: SettingsState, onContactsOnly: (Boolean) -> Unit) {
    SettingsSection("Contacts") {
        Column(Modifier.selectableGroup()) {
            RadioRow(
                "Mes contacts sonnent toujours",
                "Par défaut. Avec l’accès aux contacts, ils passent avant les listes, sauf si une règle « Bloquer » de vous les vise. Sans cet accès, ils sont filtrés comme les autres numéros.",
                selected = !state.contactsOnly,
            ) { onContactsOnly(false) }
            RadioRow(
                "Contacts uniquement",
                "Seuls vos contacts et les numéros autorisés sonnent. Demande l’accès aux contacts.",
                selected = state.contactsOnly,
            ) { onContactsOnly(true) }
        }
        if (state.contactsOnly && !state.contactsAccess) {
            val colors = LocalNmccExtendedColors.current
            Surface(
                color = colors.statusWatchContainer,
                contentColor = colors.onStatusWatchContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Column(Modifier.padding(start = 12.dp, top = 8.dp, end = 12.dp)) {
                    Text(
                        "« Contacts uniquement » est inactif : l’accès aux contacts manque. Les règles et les listes s’appliquent seules.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(
                        onClick = { onContactsOnly(true) },
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.onStatusWatchContainer),
                        contentPadding = PaddingValues(0.dp),
                    ) { Text("Autoriser l’accès") }
                }
            }
        }
        Text(
            "Votre carnet n’est jamais envoyé. Avec une instance et l’accès accordé, les numéros des contacts qui appellent lui sont envoyés.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/** Five sections (AND-13, plus Contacts). */
@Composable
fun SettingsContent(state: SettingsState, actions: SettingsActions) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ContactsSection(state, actions.onContactsOnly)
        SettingsSection("Filtrage") {
            SwitchRow(
                "Bloquer les numéros masqués",
                "Les appels sans numéro sont rejetés.",
                state.blockHidden,
                actions.onBlockHidden,
            )
            state.sms?.let { sms ->
                SwitchRow(
                    "Filtrer aussi les SMS (expérimental)",
                    "Écarte les SMS des numéros bloqués. Seul le numéro de l’expéditeur est lu, jamais le texte. Peut rester sans effet sur ce téléphone.",
                    sms,
                    actions.onSms,
                )
            }
            NavRow("Tester un numéro", "Voir ce que ferait le filtrage, sans rien enregistrer.", actions.onTestNumber)
        }
        SettingsSection("Notifications") {
            SwitchRow(
                "Notifier un appel bloqué",
                "L’appel reste rejeté en silence. La notification n’émet aucun son.",
                state.notifyBlocked,
                actions.onNotify,
            )
        }
        SettingsSection("Instance") {
            if (!state.signedIn) {
                NavRow("Connecter une instance", "Liste partagée et statistiques communes. Facultatif ; vos appels analysés lui sont alors envoyés, avec votre accord.", actions.onConnect)
            } else {
                ListItem(
                    headlineContent = { Text(state.email) },
                    supportingContent = { Text(state.baseUrl) },
                    trailingContent = { TextButton(actions.onSignOut) { Text("Se déconnecter") } },
                )
                NavRow("Mon compte et mes données", "Télécharger mes données ou supprimer mon compte", actions.onAccount)
            }
        }
        SettingsSection("À propos") {
            NavRow(
                "À propos de nomorecallcenter",
                "Version ${state.version} · licence, code source, données",
                actions.onAbout,
            )
        }
    }
}
