package fr.chatondearu.nmcc.ui

import android.app.Activity
import android.net.Uri
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.screening.ScreeningRole
import fr.chatondearu.nmcc.ui.components.Snackbars
import fr.chatondearu.nmcc.ui.screens.AboutScreen
import fr.chatondearu.nmcc.ui.screens.AddRuleFab
import fr.chatondearu.nmcc.ui.screens.ConsentScreen
import fr.chatondearu.nmcc.ui.screens.consentToAsk
import fr.chatondearu.nmcc.ui.screens.RuleFormScreen
import fr.chatondearu.nmcc.ui.screens.HomeScreen
import fr.chatondearu.nmcc.ui.screens.JournalScreen
import fr.chatondearu.nmcc.ui.screens.LoginScreen
import fr.chatondearu.nmcc.ui.screens.OnboardingScreen
import fr.chatondearu.nmcc.ui.screens.RulesScreen
import fr.chatondearu.nmcc.ui.screens.RulesTab
import fr.chatondearu.nmcc.ui.screens.newRuleRoute
import fr.chatondearu.nmcc.ui.screens.rulesTab
import fr.chatondearu.nmcc.ui.screens.SettingsScreen
import fr.chatondearu.nmcc.ui.screens.StatsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val RULE_FORM = "rule-form?number={number}&effect={effect}&match={match}&ttl={ttl}"
private const val JOURNAL = "journal?event={event}"

private fun optionalArg(name: String) = navArgument(name) {
    type = NavType.StringType
    nullable = true
}

/** A tab keeps its state, and Back from any tab goes home, then leaves the app (AND-18). */
private fun NavHostController.openTab(route: String) {
    // Restoring "home" would bring back the screen that was stacked on it.
    if (route == "home") {
        popBackStack("home", inclusive = false)
        return
    }
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun NmccNav(
    activity: Activity,
    designRoute: String? = null,
    eventKey: String? = null,
    onEventOpened: () -> Unit = {},
) {
    val app = NmccApp.instance
    val scope = rememberCoroutineScope()
    // Null until the flag is read.
    var firstRunDone by remember { mutableStateOf<Boolean?>(null) }
    // Step of the first run when the inactive card asks for it again.
    var firstRunAgain by rememberSaveable { mutableStateOf(false) }

    // Set once per launch, before [firstRunDone]: nothing else is drawn until it is answered.
    var consentFor by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        consentFor = consentToAsk(app.api, app.prefs)
        // A member who already granted the role before this version has nothing to set up.
        firstRunDone = app.prefs.firstRunDone.first() || ScreeningRole.holdsCallScreeningRole(activity)
    }

    val done = firstRunDone ?: return
    consentFor?.let { url ->
        Surface(Modifier.fillMaxSize()) {
            ConsentScreen(
                serverUrl = url,
                modifier = Modifier.safeDrawingPadding(),
                onAccept = {
                    scope.launch {
                        app.prefs.giveConsent(url)
                        consentFor = null
                    }
                },
                onRefuse = {
                    scope.launch {
                        app.api.clearCookies()
                        app.prefs.clearSessionLocal()
                        consentFor = null
                    }
                },
            )
        }
        return
    }
    val showFirstRun = when {
        designRoute != null -> designRoute == "onboarding"
        eventKey != null -> false
        else -> !done || firstRunAgain
    }
    if (showFirstRun) {
        Surface(Modifier.fillMaxSize()) {
            OnboardingScreen(
                activity = activity,
                initialStep = if (firstRunAgain) 1 else 0,
                onDone = {
                    scope.launch {
                        app.prefs.setFirstRunDone()
                        firstRunDone = true
                        firstRunAgain = false
                    }
                },
            )
        }
        return
    }

    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val host = remember { SnackbarHostState() }
    val snackbars = remember { Snackbars(host, scope) }
    val route = entry?.destination?.route?.substringBefore('?') ?: "home"

    // Here, not on the sign-in screen: it closes first, and a failed sync is not a failed sign-in.
    fun syncAfterSignIn() {
        scope.launch {
            app.sync.syncAll()
                .onSuccess { withContext(Dispatchers.IO) { app.events.flush() } }
                .onFailure {
                    snackbars.show("Connecté, mais la synchronisation a échoué", "Réessayer") { syncAfterSignIn() }
                }
        }
    }

    // Held here: the FAB of the frame follows the tab.
    var shownTab by rememberSaveable { mutableStateOf(RulesTab.BLOCKED) }

    fun openRules(tab: RulesTab) {
        shownTab = tab
        nav.openTab("rules")
    }

    NmccFrame(
        route = route,
        snackbar = host,
        onTab = nav::openTab,
        onBack = { nav.popBackStack() },
        fab = {
            if (route == "rules" && shownTab != RulesTab.SHARED) {
                AddRuleFab(shownTab) { nav.navigate(newRuleRoute(shownTab)) }
            }
        },
    ) {
        NavHost(navController = nav, startDestination = "home") {
            composable("home") {
                HomeScreen(
                    onActivate = { firstRunAgain = true },
                    onOpenJournal = { key ->
                        nav.navigate(if (key == null) "journal" else "journal?event=${Uri.encode(key)}")
                    },
                )
            }
            composable(JOURNAL, arguments = listOf(optionalArg("event"))) {
                JournalScreen(
                    eventKey = it.arguments?.getString("event"),
                    snackbars = snackbars,
                    onOpenRules = ::openRules,
                    onPrefillRule = { number, effect ->
                        nav.navigate("rule-form?number=$number&effect=$effect&match=exact")
                    },
                    onTestNumber = { nav.openTab("settings") },
                )
            }
            composable("rules") {
                RulesScreen(tab = shownTab, onTab = { shownTab = it }, snackbars = snackbars)
            }
            composable(
                RULE_FORM,
                arguments = listOf("number", "effect", "match", "ttl").map(::optionalArg),
            ) {
                RuleFormScreen(
                    prefillNumber = it.arguments?.getString("number"),
                    prefillEffect = it.arguments?.getString("effect"),
                    prefillMatch = it.arguments?.getString("match"),
                    prefillTtl = it.arguments?.getString("ttl"),
                    snackbars = snackbars,
                    onSaved = { effect ->
                        nav.popBackStack()
                        openRules(rulesTab(effect))
                    },
                    onOpenRules = { nav.openTab("rules") },
                )
            }
            composable("stats") {
                StatsScreen(onConnect = { nav.navigate("login") })
            }
            composable("settings") {
                SettingsScreen(
                    activity = activity,
                    snackbars = snackbars,
                    onOpenLogin = { nav.navigate("login") },
                    onOpenAbout = { nav.navigate("about") },
                    onOpenRules = ::openRules,
                )
            }
            composable("about") { AboutScreen() }
            composable("login") {
                LoginScreen(
                    onLoggedIn = {
                        nav.popBackStack()
                        syncAfterSignIn()
                    },
                )
            }
        }
        // After NavHost: the Scaffold composes it late, and navigating needs its graph.
        LaunchedEffect(designRoute) {
            val target = designRoute ?: return@LaunchedEffect
            if (target != "onboarding") nav.navigate(target) { launchSingleTop = true }
        }
        LaunchedEffect(eventKey) {
            val key = eventKey ?: return@LaunchedEffect
            nav.navigate("journal?event=${Uri.encode(key)}") { popUpTo("home") }
            onEventOpened()
        }
    }
}
