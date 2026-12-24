package fr.chatondearu.nmcc.store

import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.matcher.ScreenAction
import fr.chatondearu.nmcc.matcher.decideScreen
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The generated asset, against the matcher: one spelling per prefix covers both caller forms. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BundledListTest {

    @Test
    fun everyPrefixBlocksInBothSpellings() = runBlocking {
        val app = NmccApp.instance
        OfflineBootstrap.ensureBundledList(app, app.prefs)
        val entries = app.store.loadListEntries()
        fun action(number: String) = decideScreen(number, entries, emptyList()).action

        val prefixes = ("0162 0163 0270 0271 0377 0378 0424 0425 0568 0569 " +
            "09475 09476 09477 09478 09479 0948 0949 0892").split(' ')
        for (prefix in prefixes) {
            val national = prefix.padEnd(10, '0')
            assertEquals(national, ScreenAction.BLOCK, action(national))
            assertEquals(national, ScreenAction.BLOCK, action("+33" + national.drop(1)))
        }
        for (number in listOf("0269000000", "+33269000000", "0590000000", "+33590000000")) {
            assertEquals(number, ScreenAction.ALLOW, action(number))
        }
    }
}
