package fr.chatondearu.nmcc.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.BuildConfig
import fr.chatondearu.nmcc.network.ApiClient
import fr.chatondearu.nmcc.prefs.AppPrefs

/** The connected server still to be consented to (a session opened by 0.4.0), or null. */
suspend fun consentToAsk(api: ApiClient, prefs: AppPrefs): String? {
    val base = prefs.getBaseUrl()
    return base.takeIf { api.hasSessionCookie(base) && prefs.getConsentUrl() != base }
}

/** Disclosure shown before anything is sent to [serverUrl]. Back is a refusal. */
@Composable
fun ConsentScreen(serverUrl: String, onAccept: () -> Unit, onRefuse: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    BackHandler(onBack = onRefuse)
    ConsentContent(
        serverUrl = serverUrl,
        onAccept = onAccept,
        onRefuse = onRefuse,
        onPrivacy = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))) } },
        modifier = modifier,
    )
}

@Composable
fun ConsentContent(
    serverUrl: String,
    onAccept: () -> Unit,
    onRefuse: () -> Unit,
    onPrivacy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Ce que recevra votre instance", style = MaterialTheme.typography.headlineMedium)
            Text("Si vous acceptez, l’application envoie ces données au serveur que vous avez saisi, $serverUrl, géré par son exploitant :")
            Text("• Pour chaque appel reçu et analysé : le numéro, l’heure et le résultat (bloqué ou autorisé). Si vous autorisez l’accès aux contacts, les appels de vos contacts aussi.")
            if (BuildConfig.SMS_FILTER) {
                Text("• Pour chaque SMS bloqué par le filtre SMS : le numéro de l’expéditeur et l’heure, jamais le texte.")
            }
            Text("• Vos règles et vos propositions à la liste partagée.")
            Text("• Votre adresse e-mail et votre mot de passe, pour vous connecter.")
            Text("Ces données servent à votre compte et à votre historique, à synchroniser vos règles, à des statistiques que voient aussi les autres membres (totaux, débuts de numéro, et heure et résultat des 50 derniers appels, sans votre compte) et à la modération de la liste partagée, où un numéro ou préfixe proposé puis accepté est diffusé en entier à tous les membres ; l’application ne les envoie à aucun autre serveur.")
            Text("L’administrateur du serveur voit le début des numéros et peut en révéler un en entier ; chaque révélation est consignée. Ce que vous proposez à la liste partagée lui est affiché en entier, sans trace. La personne qui gère le serveur a accès à toutes les données.")
            Text("Si vous refusez, l’application n’est pas connectée et continue de filtrer les appels sur ce téléphone.")
            TextButton(onPrivacy) { Text("Politique de confidentialité") }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onAccept, Modifier.fillMaxWidth()) { Text("J’accepte") }
            TextButton(onRefuse, Modifier.fillMaxWidth()) { Text("Refuser") }
        }
    }
}

/** Shown right before the `READ_CONTACTS` system prompt. Dismissing is a refusal. */
@Composable
fun ContactsDisclosure(onAccept: () -> Unit, onRefuse: () -> Unit) {
    AlertDialog(
        onDismissRequest = onRefuse,
        title = { Text("Accès à vos contacts") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("L’application lit votre carnet d’adresses, sur ce téléphone, pour reconnaître les appels de vos contacts. Ils passent toujours, sauf ceux que vous bloquez vous-même ; avec « Contacts uniquement », les autres appels sont rejetés. Le carnet n’est jamais envoyé.")
                if (BuildConfig.SMS_FILTER) {
                    Text("Avec le filtre SMS, le numéro de l’expéditeur de chaque SMS est aussi comparé à ce carnet : les SMS de vos contacts passent, sauf ceux des numéros que vous bloquez vous-même.")
                }
                Text("Si une instance est connectée, les appels de vos contacts lui sont envoyés comme les autres : numéro, heure et résultat.")
            }
        },
        confirmButton = { TextButton(onAccept) { Text("J’accepte") } },
        dismissButton = { TextButton(onRefuse) { Text("Refuser") } },
    )
}
