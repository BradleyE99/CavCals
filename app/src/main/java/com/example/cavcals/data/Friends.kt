package com.example.cavcals.data

import com.example.cavcals.analyze.Macros

/** Someone who picked a username, as publicProfiles/{uid} shows them. [username] is null if unknown. */
data class PublicUser(val uid: String, val username: String?)

/** How a user found in search relates to the signed-in user; it decides the button shown. */
enum class Relationship { Self, Friend, RequestSent, RequestReceived, None }

/**
 * Friend rules that don't need Firebase, kept here so they can be unit tested.
 *
 * Friendship is mutual and request-based: A sends a request, and only once B accepts does each
 * appear in the other's friends list. Friends can see each other's meals, so a one-way "follow"
 * would let anyone with your username watch what you eat.
 */
object Friends {

    /** Search results shown at most. firestore.rules allows list queries up to 20. */
    const val SEARCH_LIMIT = 10L

    /** friendRequests/{id} for a request from [from] to [to]. firestore.rules checks this format. */
    fun requestId(from: String, to: String): String = "${from}_$to"

    /**
     * The lowercase prefix to search usernames with, or null when [query] can't match anyone
     * (empty, or holding characters a username can't have). A leading "@" is ignored.
     */
    fun searchPrefix(query: String): String? {
        val prefix = Usernames.key(query.trim().removePrefix("@"))
        if (prefix.isEmpty() || prefix.length > Usernames.MAX_LENGTH) return null
        return prefix.takeIf { SEARCHABLE.matches(it) }
    }

    fun relationship(
        uid: String,
        me: String,
        friendIds: Set<String>,
        incomingIds: Set<String>,
        outgoingIds: Set<String>,
    ): Relationship = when (uid) {
        me -> Relationship.Self
        in friendIds -> Relationship.Friend
        in incomingIds -> Relationship.RequestReceived
        in outgoingIds -> Relationship.RequestSent
        else -> Relationship.None
    }

    /** Sorts people by username, case-insensitively, with unknown names last. */
    fun sortedByName(users: List<PublicUser>): List<PublicUser> =
        users.sortedWith(compareBy(nullsLast()) { it.username?.let(Usernames::key) })

    fun dayTotals(meals: List<SavedMeal>): Macros =
        meals.fold(Macros.ZERO) { sum, meal -> sum + meal.totals }

    private val SEARCHABLE = Regex("^[a-z0-9_.]+$")
}
