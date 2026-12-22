package fr.chatondearu.nmcc

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import fr.chatondearu.nmcc.ui.NmccNav
import fr.chatondearu.nmcc.ui.theme.NmccTheme

class MainActivity : ComponentActivity() {
    private var designRoute by mutableStateOf<String?>(null)
    private var eventKey by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        designRoute = intent.designRouteExtra()
        // A recreated activity keeps its own navigation: the notification was already opened.
        if (savedInstanceState == null) eventKey = intent.getStringExtra(EXTRA_EVENT_KEY)
        enableEdgeToEdge()
        setContent {
            NmccTheme {
                NmccNav(
                    activity = this,
                    designRoute = designRoute,
                    eventKey = eventKey,
                    onEventOpened = { eventKey = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.designRouteExtra()?.let { designRoute = it }
        intent.getStringExtra(EXTRA_EVENT_KEY)?.let { eventKey = it }
    }

    private fun Intent.designRouteExtra(): String? =
        getStringExtra(EXTRA_DESIGN_ROUTE)?.takeIf { it in DESIGN_ROUTES }

    companion object {
        const val EXTRA_DESIGN_ROUTE = "NMCC_DESIGN_ROUTE"

        /** Journal key of the call a notification opens. */
        const val EXTRA_EVENT_KEY = "NMCC_EVENT_KEY"

        /** Routes reachable via `adb shell am start … --es NMCC_DESIGN_ROUTE <route>` (design captures). */
        val DESIGN_ROUTES = setOf("onboarding", "home", "journal", "rules", "stats", "settings", "about", "login")
    }
}
