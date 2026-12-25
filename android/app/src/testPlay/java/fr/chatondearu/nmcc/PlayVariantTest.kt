package fr.chatondearu.nmcc

import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import fr.chatondearu.nmcc.ui.components.Snackbars
import fr.chatondearu.nmcc.ui.screens.AboutScreen
import fr.chatondearu.nmcc.ui.screens.ConsentContent
import fr.chatondearu.nmcc.ui.screens.LoginScreen
import fr.chatondearu.nmcc.ui.screens.SettingsScreen
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/** The `play` variant has no SMS and no cleartext HTTP (ADR-017). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xhdpi")
class PlayVariantTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app get() = NmccApp.instance

    @Test
    fun theMergedManifestHasNoSmsPermissionNorReceiver() {
        val info = app.packageManager.getPackageInfo(
            app.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_RECEIVERS,
        )
        val permissions = info.requestedPermissions.orEmpty().toList()
        assertEquals(emptyList<String>(), permissions.filter { "SMS" in it })
        assertEquals(emptyList<String>(), info.receivers.orEmpty().map { it.name }.filter { "Sms" in it })
    }

    @Test
    fun noScreenMentionsSms() {
        val screen = mutableStateOf(0)
        rule.setContent {
            val scope = rememberCoroutineScope()
            val snackbars = remember { Snackbars(SnackbarHostState(), scope) }
            when (screen.value) {
                0 -> SettingsScreen(rule.activity, snackbars, {}, {}, {})
                1 -> AboutScreen()
                else -> ConsentContent("https://appels.example.org", {}, {}, {})
            }
        }
        repeat(3) {
            screen.value = it
            rule.waitForIdle()
            val mentions = rule.onAllNodesWithText("SMS", substring = true).fetchSemanticsNodes()
            assertEquals("screen $it", 0, mentions.size)
        }
    }

    @Test
    fun anHttpAddressIsRefusedBeforeTheDisclosure() {
        runBlocking {
            app.api.clearCookies()
            app.prefs.clearSessionLocal()
            app.prefs.setBaseUrl("")
        }
        rule.setContent { LoginScreen(onLoggedIn = {}) }
        rule.onNodeWithText("Adresse de l’instance").performTextInput("http://192.168.1.10:3000")
        rule.onNodeWithText("Adresse e-mail").performTextInput("a@example.com")
        rule.onNodeWithText("Mot de passe").performTextInput("password")
        rule.onNodeWithText("Se connecter").performScrollTo().performClick()

        rule.onNodeWithText("n’accepte que les adresses en https://", substring = true).assertExists()
        rule.onNodeWithText("J’accepte").assertDoesNotExist()
    }

    @Test
    fun thePlayNetworkConfigForbidsCleartext() {
        val xml = app.resources.getXml(R.xml.network_security_config)
        var cleartext: String? = null
        while (xml.next() != XmlPullParser.END_DOCUMENT) {
            if (xml.eventType == XmlPullParser.START_TAG && xml.name == "base-config") {
                cleartext = xml.getAttributeValue(null, "cleartextTrafficPermitted")
            }
        }
        assertEquals("false", cleartext)
        assertFalse(BuildConfig.SMS_FILTER)
    }
}
