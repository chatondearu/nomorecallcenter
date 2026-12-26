package fr.chatondearu.nmcc.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import fr.chatondearu.nmcc.ui.screens.SettingsActions
import fr.chatondearu.nmcc.ui.screens.SettingsContent
import fr.chatondearu.nmcc.ui.screens.SettingsState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xhdpi")
class ContactsSettingTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val asked = mutableListOf<Boolean>()
    private var state by mutableStateOf(SettingsState())

    private val always get() = rule.onNodeWithText("Mes contacts sonnent toujours")
    private val only get() = rule.onNodeWithText("Contacts uniquement")
    private val grant get() = rule.onNodeWithText("Autoriser l’accès")

    @Test
    fun choicesFollowTheStoredFlagAndWarnWhenAccessIsMissing() {
        rule.setContent { SettingsContent(state, SettingsActions(onContactsOnly = { asked += it })) }

        always.assertIsSelected()
        only.assertIsNotSelected()
        grant.assertDoesNotExist()

        state = SettingsState(contactsOnly = true, contactsAccess = true)
        only.assertIsSelected()
        grant.assertDoesNotExist()

        // Access revoked: the choice stays shown, with the way to restore it.
        state = SettingsState(contactsOnly = true, contactsAccess = false)
        only.assertIsSelected()
        grant.performClick()
        always.performClick()
        assertEquals(listOf(true, false), asked)
    }
}
