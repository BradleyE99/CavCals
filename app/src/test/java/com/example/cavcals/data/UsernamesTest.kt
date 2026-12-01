package com.example.cavcals.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UsernamesTest {

    @Test
    fun validNamesPass() {
        assertNull(Usernames.validate("abc"))
        assertNull(Usernames.validate("Cav_Fan.99"))
        assertNull(Usernames.validate("a".repeat(20)))
    }

    @Test
    fun badNamesReportTheProblem() {
        assertEquals(Usernames.Problem.Blank, Usernames.validate(""))
        assertEquals(Usernames.Problem.TooShort, Usernames.validate("ab"))
        assertEquals(Usernames.Problem.TooLong, Usernames.validate("a".repeat(21)))
        assertEquals(Usernames.Problem.InvalidCharacters, Usernames.validate("has space"))
        assertEquals(Usernames.Problem.InvalidCharacters, Usernames.validate("emoji😀"))
        assertEquals(Usernames.Problem.InvalidCharacters, Usernames.validate("dash-name"))
    }

    @Test
    fun keyIgnoresCase() {
        assertEquals("brad_e", Usernames.key("Brad_E"))
        assertEquals(Usernames.key("CAV.FAN"), Usernames.key("cav.fan"))
    }

    @Test
    fun themePreferenceReadsFirestoreValues() {
        assertEquals(ThemePreference.Dark, ThemePreference.fromFirestore("dark"))
        assertEquals(ThemePreference.Light, ThemePreference.fromFirestore("light"))
        assertEquals(ThemePreference.System, ThemePreference.fromFirestore(null))
        assertEquals(ThemePreference.System, ThemePreference.fromFirestore("purple"))
    }
}
