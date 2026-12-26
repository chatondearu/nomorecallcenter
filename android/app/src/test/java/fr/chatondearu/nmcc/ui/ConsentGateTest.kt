package fr.chatondearu.nmcc.ui

import android.Manifest
import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.sync.fakeInstance
import fr.chatondearu.nmcc.ui.components.Snackbars
import fr.chatondearu.nmcc.ui.screens.LoginScreen
import fr.chatondearu.nmcc.ui.screens.SettingsScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xhdpi")
class ConsentGateTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app get() = NmccApp.instance

    @Before
    fun signedOut() = runBlocking {
        app.api.clearCookies()
        app.prefs.clearSessionLocal()
        app.prefs.setBaseUrl("")
    }

    private fun click(text: String) = rule.onNodeWithText(text).performClick()

    @Test
    fun signInSendsNothingBeforeTheDisclosureIsAccepted() {
        val received = CopyOnWriteArrayList<String>()
        fakeInstance(received).use { server ->
            val base = "http://127.0.0.1:${server.localPort}"
            rule.setContent { LoginScreen(onLoggedIn = {}, httpsOnly = false) }
            rule.onNodeWithText("Adresse de l’instance").performTextInput(base)
            rule.onNodeWithText("Adresse e-mail").performTextInput("a@example.com")
            rule.onNodeWithText("Mot de passe").performTextInput("password")

            fun submit() {
                rule.onNodeWithText("Se connecter").performScrollTo().performClick()
                rule.waitUntil(5_000) { rule.onAllNodesWithText("J’accepte").fetchSemanticsNodes().size == 1 }
            }

            submit()
            assertEquals(emptyList<String>(), received.toList())

            // Refused: back on the form, nothing sent, and asked again next time.
            click("Refuser")
            rule.onNodeWithText("Se connecter").assertExists()
            assertEquals(emptyList<String>(), received.toList())
            assertEquals("", runBlocking { app.prefs.getConsentUrl() })

            submit()
            click("J’accepte")
            rule.waitUntil(10_000) { received.any { it.startsWith("POST /api/auth/sign-in/email ") } }
            assertEquals(base, runBlocking { app.prefs.getConsentUrl() })
        }
    }

    @Test
    fun contactsPermissionIsAskedOnlyAfterTheDisclosureIsAccepted() {
        rule.setContent {
            val scope = rememberCoroutineScope()
            val snackbars = remember { Snackbars(SnackbarHostState(), scope) }
            SettingsScreen(rule.activity, snackbars, {}, {}, {})
        }
        fun requested() = shadowOf(rule.activity).lastRequestedPermission

        click("Contacts uniquement")
        rule.onNodeWithText("Accès à vos contacts").assertExists()
        assertNull(requested())

        click("Refuser")
        rule.onNodeWithText("Accès à vos contacts").assertDoesNotExist()
        assertNull(requested())

        click("Contacts uniquement")
        click("J’accepte")
        rule.waitForIdle()
        assertEquals(listOf(Manifest.permission.READ_CONTACTS), requested().requestedPermissions.toList())
    }

    @Test
    fun storedContactsOnlySurvivesAMissingPermission() {
        runBlocking { app.prefs.setContactsOnly(true) }
        rule.setContent {
            val scope = rememberCoroutineScope()
            val snackbars = remember { Snackbars(SnackbarHostState(), scope) }
            SettingsScreen(rule.activity, snackbars, {}, {}, {})
        }
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Autoriser l’accès").fetchSemanticsNodes().size == 1 }
        rule.onNodeWithText("Contacts uniquement").assertIsSelected()

        click("Autoriser l’accès")
        click("Refuser")
        rule.onNodeWithText("Autoriser l’accès").assertExists()
        assertEquals(true, runBlocking { app.prefs.contactsOnly.first() })
        runBlocking { app.prefs.setContactsOnly(false) }
    }
}
