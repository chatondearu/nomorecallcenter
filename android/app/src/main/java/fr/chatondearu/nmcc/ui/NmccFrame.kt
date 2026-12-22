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

private data class Screen(val title: String, val tab: String, val back: Boolean = false)

private val screens = mapOf(
    "home" to Screen("Accueil", "home"),
    "journal" to Screen("Historique", "home", back = true),
    "rules" to Screen("Règles", "rules"),
    "stats" to Screen("Statistiques", "stats"),
    "settings" to Screen("Paramètres", "settings"),
    "about" to Screen("À propos", "settings", back = true),
    "login" to Screen("Instance", "settings", back = true),
)

/** App bar, snackbar host and bottom bar around every screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NmccFrame(
    route: String,
    snackbar: SnackbarHostState,
    onTab: (String) -> Unit,
    onBack: () -> Unit,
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
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (route != "login") {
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
