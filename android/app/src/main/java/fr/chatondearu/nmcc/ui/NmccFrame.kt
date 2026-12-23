package fr.chatondearu.nmcc.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import fr.chatondearu.nmcc.ui.brand.BrandLogo
import fr.chatondearu.nmcc.ui.brand.NmccIcons

private data class Screen(
    val title: String,
    val tab: String,
    val back: Boolean = false,
    /** A full-screen form: a close button and no bottom bar. */
    val form: Boolean = false,
)

private val screens = mapOf(
    "home" to Screen("Accueil", "home"),
    "journal" to Screen("Historique", "home", back = true),
    "rules" to Screen("Règles", "rules"),
    "rule-form" to Screen("Ajouter une règle", "rules", form = true),
    "stats" to Screen("Statistiques", "stats"),
    "settings" to Screen("Paramètres", "settings"),
    "about" to Screen("À propos", "settings", back = true),
    "login" to Screen("Connexion à l’instance", "settings", back = true),
)

/** App bar, snackbar host and bottom bar around every screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NmccFrame(
    route: String,
    snackbar: SnackbarHostState,
    onTab: (String) -> Unit,
    onBack: () -> Unit,
    fab: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val screen = screens[route] ?: screens.getValue("home")
    val tabs = listOf(
        Triple("home", "Accueil", NmccIcons.Home),
        Triple("rules", "Règles", NmccIcons.List),
        Triple("stats", "Statistiques", NmccIcons.Chart),
        Triple("settings", "Paramètres", NmccIcons.Settings),
    )
    Scaffold(
        topBar = {
            TopAppBar(
                title = { if (route == "home") BrandLogo() else Text(screen.title) },
                navigationIcon = {
                    if (screen.back) {
                        IconButton(onClick = onBack) { Icon(NmccIcons.Back, contentDescription = "Retour") }
                    }
                    if (screen.form) {
                        IconButton(onClick = onBack) {
                            Icon(NmccIcons.Close, contentDescription = "Fermer sans enregistrer")
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        // The scaffold lifts it above the snackbar.
        floatingActionButton = fab,
        bottomBar = {
            if (route != "login" && !screen.form) {
                NavigationBar {
                    tabs.forEach { (id, label, icon) ->
                        NavigationBarItem(
                            selected = screen.tab == id,
                            onClick = { onTab(id) },
                            icon = { Icon(icon, contentDescription = null) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) { content() }
    }
}
