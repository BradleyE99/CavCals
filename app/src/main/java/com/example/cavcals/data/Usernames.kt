package com.example.cavcals.data

import java.util.Locale

/**
 * Username format rules, shared by the Settings screen (instant feedback) and [UserRepository]
 * (the lowercase key used for uniqueness). firestore.rules checks the same pattern on the server,
 * so a modified app still cannot save a malformed name.
 */
object Usernames {

    const val MIN_LENGTH = 3
    const val MAX_LENGTH = 20

    private val ALLOWED = Regex("^[A-Za-z0-9_.]+$")

    enum class Problem { Blank, TooShort, TooLong, InvalidCharacters }

    /** Returns what is wrong with [name], or null if it is a valid username. */
    fun validate(name: String): Problem? = when {
        name.isEmpty() -> Problem.Blank
        name.length < MIN_LENGTH -> Problem.TooShort
        name.length > MAX_LENGTH -> Problem.TooLong
        !ALLOWED.matches(name) -> Problem.InvalidCharacters
        else -> null
    }

    /**
     * The uniqueness key: "Brad_E" and "brad_e" are the same username. users/{uid}.username keeps
     * the casing the person typed for display; usernames/{key} uses this lowercase form.
     */
    fun key(name: String): String = name.lowercase(Locale.ROOT)
}
