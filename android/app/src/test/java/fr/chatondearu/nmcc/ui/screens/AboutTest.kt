package fr.chatondearu.nmcc.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class AboutTest {
    @Test
    fun privacyLinkIsThePublishersPolicy() {
        assertEquals("https://nmcc.neomatix.ltd/privacy", PRIVACY_URL)
    }
}
