package fr.chatondearu.nmcc.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class AboutTest {
    @Test
    fun privacyUrlFollowsTheInstance() {
        assertEquals("https://nmcc.neomatix.ltd/privacy", privacyUrl(""))
        assertEquals("https://appels.example.org/privacy", privacyUrl("https://appels.example.org/"))
    }
}
