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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.screening.hasContactsPermission
import fr.chatondearu.nmcc.ui.components.NavRow
import fr.chatondearu.nmcc.ui.components.SettingsSection
import fr.chatondearu.nmcc.ui.components.Snackbars
import fr.chatondearu.nmcc.ui.components.SwitchRow
import kotlinx.coroutines.launch

private val smsPermissions = arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)

private fun Context.granted(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
    )
}

data class SettingsState(
    val contactsOnly: Boolean = false,
    val blockHidden: Boolean = false,
    val sms: Boolean = false,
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
    val onAbout: () -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    activity: Activity,
    snackbars: Snackbars,
    onOpenLogin: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenRules: () -> Unit,
) {
    val app = NmccApp.instance
    val scope = rememberCoroutineScope()
    val contactsOnly by app.prefs.contactsOnly.collectAsState(initial = false)
    val blockHidden by app.prefs.blockHiddenNumbers.collectAsState(initial = false)
    val smsFilter by app.prefs.smsFilter.collectAsState(initial = true)
    val notifyBlocked by app.prefs.notifyBlocked.collectAsState(initial = false)
    val email by app.prefs.email.collectAsState(initial = "")
    val baseUrl by app.prefs.baseUrl.collectAsState(initial = "")

    fun smsGranted() = smsPermissions.all { activity.granted(it) }
    var smsAccess by remember { mutableStateOf(smsGranted()) }
    var contactsAccess by remember { mutableStateOf(hasContactsPermission(activity)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        smsAccess = smsGranted()
        contactsAccess = hasContactsPermission(activity)
    }
    var testing by rememberSaveable { mutableStateOf(false) }
    var disclosingContacts by rememberSaveable { mutableStateOf(false) }

    fun refused(message: String) = snackbars.show(message, "Ouvrir les réglages") { activity.openAppSettings() }

    val contactsRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        contactsAccess = granted
        scope.launch { app.prefs.setContactsOnly(granted) }
        if (!granted) refused("Accès aux contacts refusé : « Contacts uniquement » reste désactivé.")
    }
    val notifyRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        scope.launch { app.prefs.setNotifyBlocked(granted) }
        if (!granted) refused("Notifications refusées : aucune ne sera affichée.")
    }
    val smsRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        smsAccess = smsGranted()
        scope.launch { app.prefs.setSmsFilter(smsAccess) }
        if (!smsAccess) refused("Accès aux SMS refusé : le filtrage des SMS reste désactivé.")
    }

    val version = remember {
        activity.packageManager.getPackageInfo(activity.packageName, 0).versionName.orEmpty()
    }

    SettingsContent(
        state = SettingsState(
            contactsOnly = contactsOnly && contactsAccess,
            blockHidden = blockHidden,
            sms = smsFilter && smsAccess,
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
            onSms = { on ->
                if (on && !smsAccess) {
                    smsRequest.launch(smsPermissions)
                } else {
                    scope.launch { app.prefs.setSmsFilter(on) }
                }
            },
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
                    onOpenRules()
                },
            )
        }
    }
}

/** Four sections (AND-13). */
@Composable
fun SettingsContent(state: SettingsState, actions: SettingsActions) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SettingsSection("Filtrage") {
            SwitchRow(
                "Contacts uniquement",
                "Les numéros hors contacts sont rejetés. Votre carnet n’est pas envoyé ; avec une instance, les numéros de vos contacts qui appellent le sont.",
                state.contactsOnly,
                actions.onContactsOnly,
            )
            SwitchRow(
                "Bloquer les numéros masqués",
                "Les appels sans numéro sont rejetés.",
                state.blockHidden,
                actions.onBlockHidden,
            )
            SwitchRow(
                "Filtrer aussi les SMS (expérimental)",
                "Écarte les SMS des numéros bloqués. Seul le numéro de l’expéditeur est lu, jamais le texte. Peut rester sans effet sur ce téléphone.",
                state.sms,
                actions.onSms,
            )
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
