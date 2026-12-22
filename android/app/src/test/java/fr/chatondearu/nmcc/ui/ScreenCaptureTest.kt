package fr.chatondearu.nmcc.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import fr.chatondearu.nmcc.store.JournalEntry
import fr.chatondearu.nmcc.store.MatchSource
import fr.chatondearu.nmcc.ui.screens.HomeContent
import fr.chatondearu.nmcc.ui.screens.JournalContent
import fr.chatondearu.nmcc.ui.screens.OnboardingContent
import fr.chatondearu.nmcc.ui.screens.Protection
import fr.chatondearu.nmcc.ui.screens.STEP_VALUE
import fr.chatondearu.nmcc.ui.screens.SettingsActions
import fr.chatondearu.nmcc.ui.screens.SettingsContent
import fr.chatondearu.nmcc.ui.screens.SettingsState
import fr.chatondearu.nmcc.ui.theme.NmccTheme
import fr.chatondearu.nmcc.ui.theme.repoRoot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * UI parity, layer 3, Android side (ADR-013): the screens registered in design/parity.json,
 * drawn on the JVM with the data of the prototypes, into design/shots/parity/android/.
 * The system bars are not drawn.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xhdpi")
class ScreenCaptureTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val now = Instant.now()

    private fun call(number: String, blocked: Boolean, source: MatchSource, hoursAgo: Long) = JournalEntry(
        number = number,
        pattern = "",
        at = now.minus(hoursAgo, ChronoUnit.HOURS).toString(),
        blocked = blocked,
        source = source,
    )

    private val calls = listOf(
        call("33199000142", true, MatchSource.LIST_ARCEP, 0),
        call("33639980117", false, MatchSource.RULE, 3),
        call("33465710023", true, MatchSource.RULE, 26),
    )

    @Composable
    private fun Framed(route: String, content: @Composable () -> Unit) {
        NmccFrame(route, remember { SnackbarHostState() }, onTab = {}, onBack = {}, content = content)
    }

    private val screens: Map<String, @Composable () -> Unit> = mapOf(
        "onboarding" to { OnboardingContent(STEP_VALUE, {}, {}, {}, {}) },
        "home" to { Framed("home") { HomeContent(Protection.ACTIVE, calls, {}, {}, now) } },
        "journal" to { Framed("journal") { JournalContent(calls, {}, {}, now) } },
        "settings" to {
            Framed("settings") {
                SettingsContent(
                    SettingsState(email = "camille@example.com", baseUrl = "https://appels.example.org", version = "0.1.1"),
                    SettingsActions(),
                )
            }
        },
    )

    @Test
    fun captureRegisteredScreens() {
        var screen by mutableStateOf(screens.keys.first())
        var dark by mutableStateOf(false)
        rule.setContent {
            NmccTheme(darkTheme = dark) { Surface { screens.getValue(screen)() } }
        }
        val dir = File(repoRoot, "design/shots/parity/android").apply { mkdirs() }

        for (name in screens.keys) {
            for (theme in listOf("light", "dark")) {
                screen = name
                dark = theme == "dark"
                rule.waitForIdle()
                val view = rule.activity.findViewById<View>(android.R.id.content)
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                rule.runOnUiThread { view.draw(Canvas(bitmap)) }
                File(dir, "$name-$theme.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }
}
