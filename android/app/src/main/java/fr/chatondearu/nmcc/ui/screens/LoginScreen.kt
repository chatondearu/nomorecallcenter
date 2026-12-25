package fr.chatondearu.nmcc.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.BuildConfig
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.network.SignInFailure
import fr.chatondearu.nmcc.ui.brand.NmccIcons
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** The message of a failure, and the field it is shown under (null: under the form). */
enum class LoginField { ADDRESS, PASSWORD }

fun signInMessage(failure: SignInFailure): Pair<LoginField?, String> = when (failure) {
    is SignInFailure.Unreachable ->
        LoginField.ADDRESS to "Impossible de joindre cette adresse. Vérifiez-la, ainsi que votre connexion Internet."
    is SignInFailure.NotAnInstance ->
        LoginField.ADDRESS to "Ce site répond, mais ce n’est pas une instance nomorecallcenter. " +
            "Demandez l’adresse exacte à la personne qui vous a invité."
    is SignInFailure.BadCredentials ->
        LoginField.PASSWORD to "Adresse e-mail ou mot de passe incorrect. Vérifiez les deux, puis réessayez."
    is SignInFailure.Insecure ->
        LoginField.ADDRESS to "Cette version de l’application n’accepte que les adresses en https://. " +
            "Demandez l’adresse sécurisée à la personne qui gère l’instance."
    is SignInFailure.Other -> null to "La connexion a échoué. Réessayez dans un moment."
}

/** Why [url] is refused before anything is sent to it, or null. The `play` variant is HTTPS only. */
fun addressFailure(url: String, httpsOnly: Boolean): SignInFailure? =
    SignInFailure.Insecure().takeIf { httpsOnly && url.toHttpUrlOrNull()?.isHttps == false }

/** The instance address an invitation link points to, or null when it is not one. */
fun invitationOrigin(link: String): String? {
    val url = link.trim().toHttpUrlOrNull() ?: return null
    if (url.encodedPath != "/rejoindre") return null
    return url.newBuilder().encodedPath("/").query(null).fragment(null)
        .username("").password("").build().toString().trimEnd('/')
}

data class LoginState(
    val baseUrl: String = "",
    val email: String = "",
    val password: String = "",
    val showPassword: Boolean = false,
    val loading: Boolean = false,
    val failure: SignInFailure? = null,
)

data class LoginActions(
    val onBaseUrl: (String) -> Unit = {},
    val onEmail: (String) -> Unit = {},
    val onPassword: (String) -> Unit = {},
    val onShowPassword: () -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onInvitation: () -> Unit = {},
)

/**
 * [onLoggedIn] closes the screen; the session is confirmed and stored by then.
 * [httpsOnly] is a parameter so that tests can sign in to a local `http://` server in any variant.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(onLoggedIn: () -> Unit, httpsOnly: Boolean = BuildConfig.HTTPS_ONLY) {
    val app = NmccApp.instance
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var baseUrl by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<SignInFailure?>(null) }
    var loading by remember { mutableStateOf(false) }
    var invited by rememberSaveable { mutableStateOf(false) }
    // Not saveable, like the password: a recreated activity is back on the form.
    var consentFor by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val storedUrl = app.prefs.baseUrl.first()
        if (baseUrl.isBlank()) baseUrl = storedUrl
        if (email.isBlank()) email = app.prefs.email.first()
        if (app.api.hasSessionCookie(storedUrl) && app.prefs.getConsentUrl() == storedUrl) {
            val alive = withContext(Dispatchers.IO) { runCatching { app.api.me(storedUrl) }.isSuccess }
            if (alive) onLoggedIn()
        }
    }

    /** [accepted] is the answer to the disclosure; without it, one is asked for a new server. */
    fun submit(accepted: Boolean = false) {
        if (loading) return
        val url = baseUrl.trim().trimEnd('/')
        failure = addressFailure(url, httpsOnly)
        if (failure != null) return
        loading = true
        scope.launch {
            if (accepted) {
                app.prefs.giveConsent(url)
            } else if (app.prefs.getConsentUrl() != url) {
                consentFor = url
                loading = false
                return@launch
            }
            try {
                withContext(Dispatchers.IO) {
                    app.api.signIn(url, email.trim(), password)
                    val user = app.api.me(url)
                    app.prefs.setBaseUrl(url)
                    app.prefs.setEmail(user.email)
                }
                onLoggedIn()
            } catch (e: CancellationException) {
                // Screen left mid-way: same rule as a failure.
                app.api.clearCookies()
                throw e
            } catch (e: Exception) {
                // Signed in but not confirmed: keep no session the app cannot name.
                app.api.clearCookies()
                failure = e as? SignInFailure ?: SignInFailure.Other(e)
            } finally {
                loading = false
            }
        }
    }

    consentFor?.let { url ->
        ConsentScreen(
            serverUrl = url,
            onAccept = {
                consentFor = null
                submit(accepted = true)
            },
            onRefuse = { consentFor = null },
        )
        return
    }

    LoginContent(
        LoginState(baseUrl, email, password, showPassword, loading, failure),
        LoginActions(
            onBaseUrl = { baseUrl = it },
            onEmail = { email = it },
            onPassword = { password = it },
            onShowPassword = { showPassword = !showPassword },
            onSubmit = { submit() },
            onInvitation = { invited = true },
        ),
    )

    if (invited) {
        ModalBottomSheet(
            onDismissRequest = { invited = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            InvitationSheetContent(
                onOpen = { link, origin ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                    }.onSuccess {
                        baseUrl = origin
                        failure = null
                        invited = false
                    }.isSuccess
                },
                onCancel = { invited = false },
            )
        }
    }
}

@Composable
fun LoginContent(state: LoginState, actions: LoginActions) {
    val error = state.failure?.let(::signInMessage)
    fun errorOn(field: LoginField?) = error?.takeIf { it.first == field }?.second

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Votre instance fournit la liste partagée et les statistiques communes.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val addressError = errorOn(LoginField.ADDRESS)
        OutlinedTextField(
            value = state.baseUrl,
            onValueChange = actions.onBaseUrl,
            label = { Text("Adresse de l’instance") },
            supportingText = { Text(addressError ?: "Ex. https://appels.example.org") },
            isError = addressError != null,
            enabled = !state.loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = state.email,
            onValueChange = actions.onEmail,
            label = { Text("Adresse e-mail") },
            enabled = !state.loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        val passwordError = errorOn(LoginField.PASSWORD)
        OutlinedTextField(
            value = state.password,
            onValueChange = actions.onPassword,
            label = { Text("Mot de passe") },
            supportingText = passwordError?.let { { Text(it) } },
            isError = passwordError != null,
            enabled = !state.loading,
            visualTransformation = if (state.showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            trailingIcon = {
                IconButton(onClick = actions.onShowPassword, enabled = !state.loading) {
                    Icon(
                        NmccIcons.Eye,
                        contentDescription = if (state.showPassword) "Masquer le mot de passe" else "Afficher le mot de passe",
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        errorOn(null)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                // Stays enabled while busy so the label keeps its contrast; submit ignores a second tap.
                onClick = actions.onSubmit,
                enabled = state.loading ||
                    (state.baseUrl.isNotBlank() && state.email.isNotBlank() && state.password.isNotBlank()),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.loading) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = LocalContentColor.current,
                            strokeWidth = 2.dp,
                        )
                        Text("Connexion…")
                    }
                } else {
                    Text("Se connecter")
                }
            }
            TextButton(actions.onInvitation, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) {
                Text("J’ai une invitation")
            }
        }
    }
}

/** [onOpen] gets the link and its origin, and answers false when no app can open it. */
@Composable
private fun InvitationSheetContent(onOpen: (link: String, origin: String) -> Boolean, onCancel: () -> Unit) {
    var link by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .navigationBarsPadding()
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Vous avez une invitation ?", style = MaterialTheme.typography.titleLarge)
        Text(
            "Une invitation est un lien. Il ouvre une page de votre instance où vous créez votre compte. " +
                "Revenez ensuite ici pour vous connecter.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = link,
            onValueChange = {
                link = it
                error = null
            },
            label = { Text("Lien d’invitation") },
            supportingText = { Text(error ?: "Collez le lien que vous avez reçu.") },
            isError = error != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Button(
            onClick = {
                val origin = invitationOrigin(link)
                if (origin == null) {
                    error = "Ce n’est pas un lien d’invitation. Il commence par http et contient « /rejoindre »."
                } else if (!onOpen(link.trim(), origin)) {
                    error = "Aucun navigateur ne peut ouvrir ce lien."
                }
            },
            enabled = link.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Ouvrir la page d’inscription") }
        TextButton(onCancel, modifier = Modifier.fillMaxWidth()) { Text("Annuler") }
    }
}
