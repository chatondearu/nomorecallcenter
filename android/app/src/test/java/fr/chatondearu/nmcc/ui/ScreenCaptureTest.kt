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
import fr.chatondearu.nmcc.matcher.MatchType
import fr.chatondearu.nmcc.matcher.RuleEffect
import fr.chatondearu.nmcc.network.PrefixCount
import fr.chatondearu.nmcc.network.SyncListEntry
import fr.chatondearu.nmcc.ui.screens.LoginActions
import fr.chatondearu.nmcc.ui.screens.LoginContent
import fr.chatondearu.nmcc.ui.screens.LoginState
import fr.chatondearu.nmcc.ui.screens.StatsContent
import fr.chatondearu.nmcc.ui.screens.StatsFigures
import fr.chatondearu.nmcc.ui.screens.StatsScope
import fr.chatondearu.nmcc.ui.screens.StatsState
import fr.chatondearu.nmcc.network.SyncRule
import fr.chatondearu.nmcc.store.JournalEntry
import fr.chatondearu.nmcc.store.MatchSource
import fr.chatondearu.nmcc.ui.screens.AddRuleFab
import fr.chatondearu.nmcc.ui.screens.ConsentContent
import fr.chatondearu.nmcc.ui.screens.RuleActions
import fr.chatondearu.nmcc.ui.screens.RuleDraft
import fr.chatondearu.nmcc.ui.screens.RuleFormContent
import fr.chatondearu.nmcc.ui.screens.RulesContent
import fr.chatondearu.nmcc.ui.screens.RulesTab
import fr.chatondearu.nmcc.ui.screens.listRows
import fr.chatondearu.nmcc.ui.screens.ruleRows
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

    private fun personal(
        pattern: String,
        matchType: MatchType,
        effect: RuleEffect,
        expiresInHours: Long?,
        active: Boolean = true,
    ) = SyncRule(
        id = pattern,
        pattern = pattern,
        matchType = matchType,
        ttlPreset = if (expiresInHours == null) "permanent" else "7d",
        expiresAt = expiresInHours?.let { now.plus(it, ChronoUnit.HOURS).toString() },
        active = active,
        effect = effect,
    )

    private val rules = ruleRows(
        listOf(
            personal("3346571", MatchType.PREFIX, RuleEffect.BLOCK, 6),
            personal("33199", MatchType.PREFIX, RuleEffect.BLOCK, 72),
            personal("33353010012", MatchType.EXACT, RuleEffect.ALLOW, 26 * 24L),
            personal("33639980117", MatchType.EXACT, RuleEffect.ALLOW, null),
            personal("3326191", MatchType.PREFIX, RuleEffect.BLOCK, null, active = false),
        ),
        now,
    )

    // Only their number shows on the captured tab.
    private val shared = listRows((100..137).map { SyncListEntry("npv-$it", "33$it", true, 1) })

    @Composable
    private fun Framed(route: String, fab: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
        NmccFrame(route, remember { SnackbarHostState() }, onTab = {}, onBack = {}, fab = fab, content = content)
    }

    @Composable
    private fun Rules(tab: RulesTab) {
        Framed("rules", fab = { AddRuleFab(tab) {} }) {
            RulesContent(rules, shared, tab = tab, onTab = {}, actions = RuleActions(), now = now)
        }
    }

    private val screens: Map<String, @Composable () -> Unit> = mapOf(
        "onboarding" to { OnboardingContent(STEP_VALUE, {}, {}, {}, {}) },
        "consent" to { ConsentContent("https://appels.example.org", {}, {}, {}) },
        "home" to { Framed("home") { HomeContent(Protection.ACTIVE, calls, {}, {}, now) } },
        "journal" to { Framed("journal") { JournalContent(calls, {}, {}, now) } },
        "rules" to { Rules(RulesTab.BLOCKED) },
        "rules-allowed" to { Rules(RulesTab.ALLOWED) },
        "rule-form" to { Framed("rule-form") { RuleFormContent(RuleDraft(), null, false, {}, {}) } },
        "settings" to {
            Framed("settings") {
                SettingsContent(
                    SettingsState(
                        signedIn = true,
                        email = "camille@example.com",
                        baseUrl = "https://appels.example.org",
                        version = "0.4.0",
                    ),
                    SettingsActions(),
                )
            }
        },
        "login" to { Framed("login") { LoginContent(LoginState(), LoginActions()) } },
        "stats" to {
            Framed("stats") {
                StatsContent(StatsScope.DEVICE, true, StatsState.Data(deviceStats), {}, {}, {})
            }
        },
    )

    private val deviceStats = StatsFigures(
        blocked7 = 12,
        blocked30 = 41,
        analysed7 = 20,
        allowed7 = 8,
        prefixes = listOf(
            PrefixCount("33162", 17),
            PrefixCount("33948", 11),
            PrefixCount("33270", 8),
            PrefixCount("33424", 5),
        ),
        days = listOf("mer." to 1, "jeu." to 0, "ven." to 3, "sam." to 0, "dim." to 2, "lun." to 4, "auj." to 2),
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
