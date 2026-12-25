package fr.chatondearu.nmcc.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.BuildConfig
import fr.chatondearu.nmcc.ui.brand.BrandLogo
import fr.chatondearu.nmcc.ui.brand.NmccIcons
import fr.chatondearu.nmcc.ui.components.NavRow
import fr.chatondearu.nmcc.ui.components.SectionTitle

/** The publisher's policy, whatever the connected instance (older ones have no `/privacy`). */
const val PRIVACY_URL = "https://nmcc.neomatix.ltd/privacy"

/** Version, licence, source, list attribution and what an instance receives (AND-25). */
@Composable
fun AboutScreen() {
    val context = LocalContext.current
    val version = remember {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    fun open(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ListItem(
            headlineContent = { BrandLogo(markSize = 48.dp) },
            supportingContent = { Text("Version $version") },
        )
        NavRow("Confidentialité", "Politique de confidentialité", { open(PRIVACY_URL) }, NmccIcons.Open)
        NavRow("Licence", "GNU AGPL, version 3", { open("https://www.gnu.org/licenses/agpl-3.0.html") }, NmccIcons.Open)
        NavRow(
            "Code source",
            "github.com/chatondearu/nomorecallcenter",
            { open("https://github.com/chatondearu/nomorecallcenter") },
            NmccIcons.Open,
        )
        NavRow(
            "Liste ARCEP",
            "Préfixes du plan de numérotation ARCEP (CC BY-SA).",
            { open("https://www.arcep.fr/la-regulation/grands-dossiers-thematiques-transverses/la-numerotation.html") },
            NmccIcons.Open,
        )
        HorizontalDivider()
        SectionTitle("Ce que reçoit votre instance")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sans instance connectée, vos appels restent sur ce téléphone. La sauvegarde Android, si elle est activée, copie vos règles et vos réglages, pas votre historique.")
            val blockedSms = if (BuildConfig.SMS_FILTER) ", et pour chaque SMS bloqué" else ""
            Text("Avec une instance, et seulement après votre accord : pour chaque appel reçu et analysé$blockedSms, le numéro, l’heure et le résultat (bloqué ou autorisé). Les appels que vous passez ne sont pas envoyés. Les autres membres voient le début du numéro, et l’heure et le résultat des 50 derniers appels de l’instance, sans savoir de quel compte ils viennent.")
            Text("L’instance reçoit aussi vos règles, vos propositions à la liste partagée, et votre adresse e-mail et votre mot de passe à la connexion.")
            Text("Un administrateur peut révéler un numéro ; chaque révélation est consignée. Les propositions à la liste partagée lui sont affichées en entier, sans trace.")
            Text("Votre carnet de contacts n’est jamais envoyé. Si vous autorisez l’accès aux contacts, les appels de vos contacts sont analysés, donc envoyés eux aussi.")
        }
    }
}
