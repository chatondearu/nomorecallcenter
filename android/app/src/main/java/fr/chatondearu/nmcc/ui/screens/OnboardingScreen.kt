package fr.chatondearu.nmcc.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.screening.ScreeningRole
import fr.chatondearu.nmcc.ui.brand.BrandLogo
import fr.chatondearu.nmcc.ui.brand.Illustration
import fr.chatondearu.nmcc.ui.brand.NmccIcons
import fr.chatondearu.nmcc.ui.brand.NmccIllustration

const val STEP_VALUE = 0
const val STEP_ROLE = 1
const val STEP_REFUSED = 2

/** First run (AND-06): what the app does, then the system role request. */
@Composable
fun OnboardingScreen(activity: Activity, initialStep: Int, onDone: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(initialStep) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (ScreeningRole.holdsCallScreeningRole(activity)) onDone() else step = STEP_REFUSED
    }
    BackHandler { if (step == STEP_VALUE) onDone() else step -= 1 }
    OnboardingContent(
        step = step,
        onContinue = { step = STEP_ROLE },
        onActivate = {
            val intent = ScreeningRole.createRequestIntent(activity)
            if (intent != null && intent.resolveActivity(activity.packageManager) != null) {
                launcher.launch(intent)
            } else {
                step = STEP_REFUSED
            }
        },
        onOpenDefaultApps = { ScreeningRole.openDefaultAppsSettings(activity) },
        onLater = onDone,
    )
}

@Composable
fun OnboardingContent(
    step: Int,
    onContinue: () -> Unit,
    onActivate: () -> Unit,
    onOpenDefaultApps: () -> Unit,
    onLater: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BrandLogo(markSize = 32.dp)
            when (step) {
                STEP_VALUE -> {
                    Illustration(NmccIllustration.entries.first(), Modifier.align(Alignment.CenterHorizontally), width = 260.dp)
                    Text(
                        buildAnnotatedString {
                            append("Les démarcheurs ")
                            withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) { append("n’atteignent plus") }
                            append(" votre téléphone.")
                        },
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Muted("nomorecallcenter rejette en silence les appels des numéros réservés au démarchage. Votre téléphone ne sonne pas.")
                }
                STEP_ROLE -> {
                    Text("Activer le filtrage d’appels", style = MaterialTheme.typography.headlineMedium)
                    Muted("Android va vous demander de choisir nomorecallcenter comme application de filtrage d’appels. Sans ce choix, aucun appel ne peut être bloqué.")
                    Fact("L’application reçoit le numéro des appels entrants, jamais leur contenu.")
                    Fact("Tant que vous ne connectez pas d’instance, vos appels restent sur ce téléphone.")
                }
                else -> {
                    Icon(
                        NmccIcons.Error,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp),
                    )
                    Text("Le filtrage n’est pas activé", style = MaterialTheme.typography.headlineMedium)
                    Muted("Sans ce choix, Android ne transmet aucun appel à nomorecallcenter : rien n’est bloqué.")
                    Muted("Si Android n’affiche plus la demande, choisissez nomorecallcenter vous-même dans Applications par défaut, à la ligne du filtrage d’appels.")
                }
            }
        }
        if (step != STEP_REFUSED) {
            Text("Étape ${step + 1} sur 2", style = MaterialTheme.typography.labelLarge)
        }
        val wide = Modifier.fillMaxWidth()
        when (step) {
            STEP_VALUE -> Button(onContinue, wide) { Text("Continuer") }
            STEP_ROLE -> {
                Button(onActivate, wide) { Text("Activer le filtrage") }
                TextButton(onLater, wide) { Text("Plus tard") }
            }
            else -> {
                Button(onActivate, wide) { Text("Réessayer") }
                OutlinedButton(onOpenDefaultApps, wide) { Text("Ouvrir les applications par défaut") }
                TextButton(onLater, wide) { Text("Plus tard") }
            }
        }
    }
}

@Composable
private fun Muted(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Fact(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(NmccIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(text)
    }
}
