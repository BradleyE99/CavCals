package com.example.cavcals.data

import com.example.cavcals.analyze.Macros
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

class FriendsTest {

    @Test
    fun requestIdIsFromThenTo() {
        assertEquals("alice_bob", Friends.requestId("alice", "bob"))
    }

    @Test
    fun searchPrefixIsLowercaseAndTrimmed() {
        assertEquals("cav_f", Friends.searchPrefix("  Cav_F "))
        assertEquals("brad", Friends.searchPrefix("@Brad"))
        assertEquals("a", Friends.searchPrefix("a"))
    }

    @Test
    fun searchPrefixRejectsWhatNoUsernameCanStartWith() {
        assertNull(Friends.searchPrefix(""))
        assertNull(Friends.searchPrefix("   "))
        assertNull(Friends.searchPrefix("has space"))
        assertNull(Friends.searchPrefix("dash-name"))
        assertNull(Friends.searchPrefix("a".repeat(21)))
    }

    @Test
    fun relationshipPicksTheRightButton() {
        val friends = setOf("f")
        val incoming = setOf("in")
        val outgoing = setOf("out")
        fun rel(uid: String) = Friends.relationship(uid, "me", friends, incoming, outgoing)
        assertEquals(Relationship.Self, rel("me"))
        assertEquals(Relationship.Friend, rel("f"))
        assertEquals(Relationship.RequestReceived, rel("in"))
        assertEquals(Relationship.RequestSent, rel("out"))
        assertEquals(Relationship.None, rel("stranger"))
    }

    @Test
    fun sortsByNameIgnoringCaseWithUnknownLast() {
        val sorted = Friends.sortedByName(
            listOf(PublicUser("1", null), PublicUser("2", "zed"), PublicUser("3", "Amy"), PublicUser("4", "bob")),
        )
        assertEquals(listOf("3", "4", "2", "1"), sorted.map { it.uid })
    }

    @Test
    fun dayTotalsAddUpMeals() {
        val meals = listOf(
            SavedMeal("a", "Breakfast", Date(0), emptyList(), Macros(400.0, 20.0, 10.0, 50.0)),
            SavedMeal("b", "Lunch", Date(0), emptyList(), Macros(600.0, 40.0, 20.0, 60.0)),
        )
        assertEquals(Macros(1000.0, 60.0, 30.0, 110.0), Friends.dayTotals(meals))
        assertEquals(Macros.ZERO, Friends.dayTotals(emptyList()))
    }
}
