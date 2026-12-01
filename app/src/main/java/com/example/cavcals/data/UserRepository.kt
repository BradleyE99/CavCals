package com.example.cavcals.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Light or dark mode as saved at users/{uid}.theme. [System] means no preference is saved. */
enum class ThemePreference(val firestoreValue: String?) {
    System(null),
    Light("light"),
    Dark("dark");

    companion object {
        fun fromFirestore(value: String?): ThemePreference =
            entries.firstOrNull { it.firestoreValue != null && it.firestoreValue == value } ?: System
    }
}

/** The parts of users/{uid} that Settings and the app theme read. */
data class UserProfile(
    val username: String?,
    val theme: ThemePreference,
)

enum class UsernameChangeResult { Changed, Taken }

/**
 * Writes the user's profile document at users/{uid}.
 *
 * Firebase Auth only stores login details (email, password hash, Google link). Anything else the
 * app wants to know about a person, like their name today and daily macro targets or group
 * membership later, lives in this Firestore document, keyed by the same uid. Analogy: Auth is the
 * ID card at the door, and users/{uid} is that person's file in the cabinet.
 *
 * Usernames are unique. Each one is claimed by a document at usernames/{lowercase name} holding
 * the owner's uid, and firestore.rules only lets users/{uid}.username change when that claim
 * belongs to the same uid. A Firestore document id can exist only once, which is what makes
 * two people unable to hold the same name, even if they tap Save at the same moment.
 *
 * The Firestore rules only let a signed-in user write their own users/{uid}.
 */
object UserRepository {

    private val firestore = FirebaseFirestore.getInstance()

    private fun userDoc(uid: String) = firestore.collection("users").document(uid)

    private fun usernameDoc(key: String) = firestore.collection("usernames").document(key)

    /** The searchable copy of the username (no email or other details). See [FriendsRepository]. */
    private fun publicProfileDoc(uid: String) = firestore.collection("publicProfiles").document(uid)

    private fun publicProfile(username: String) =
        mapOf("username" to username, "usernameLower" to Usernames.key(username))

    /** Creates the profile for a brand-new account. */
    suspend fun createProfile(uid: String, displayName: String?, email: String?, provider: String) {
        userDoc(uid).set(
            mapOf(
                "displayName" to displayName,
                "email" to email,
                "provider" to provider,
                // The server's clock, not the phone's, so every account is timestamped the same way.
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    /**
     * Google accounts can sign in many times, so only create the profile the first time.
     * Reading first keeps createdAt from being overwritten on every sign-in.
     */
    suspend fun createProfileIfMissing(uid: String, displayName: String?, email: String?, provider: String) {
        if (!userDoc(uid).get().await().exists()) {
            createProfile(uid, displayName, email, provider)
        }
    }

    /**
     * Live profile for [uid]. Firestore applies local writes to listeners right away, before the
     * server answers, so a theme change shows up here (and on screen) immediately.
     */
    fun profile(uid: String): Flow<UserProfile> = callbackFlow {
        val registration = userDoc(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot.toUserProfile())
        }
        awaitClose { registration.remove() }
    }

    /**
     * Sets or changes the username in one transaction:
     * 1. read users/{uid} (for the old name) and usernames/{new key};
     * 2. if the new key belongs to someone else, stop and report [UsernameChangeResult.Taken];
     * 3. otherwise claim usernames/{new key}, release the old claim, and update users/{uid}.
     *
     * Firestore retries the transaction if any document it read changes before it commits, so a
     * race with another person claiming the same name ends with one winner and one "Taken".
     * [newUsername] must already have passed [Usernames.validate].
     */
    suspend fun changeUsername(uid: String, newUsername: String): UsernameChangeResult {
        val newKey = Usernames.key(newUsername)
        return firestore.runTransaction { tx ->
            // All reads happen before any write, as Firestore transactions require.
            val userRef = userDoc(uid)
            val newClaimRef = usernameDoc(newKey)
            val oldKey = tx.get(userRef).getString("usernameLower")
            val newClaim = tx.get(newClaimRef)
            val oldClaimRef = oldKey?.takeIf { it != newKey }?.let(::usernameDoc)
            val ownsOldClaim = oldClaimRef != null && tx.get(oldClaimRef).getString("uid") == uid

            if (newClaim.exists() && newClaim.getString("uid") != uid) {
                return@runTransaction UsernameChangeResult.Taken
            }
            if (!newClaim.exists()) {
                tx.set(newClaimRef, mapOf("uid" to uid))
            }
            if (ownsOldClaim) {
                tx.delete(oldClaimRef!!)
            }
            // merge keeps the rest of the profile; it also creates users/{uid} for older accounts
            // that never got a profile document.
            tx.set(
                userRef,
                mapOf("username" to newUsername, "usernameLower" to newKey),
                SetOptions.merge(),
            )
            // Same transaction, so search never shows a name the user no longer has.
            tx.set(publicProfileDoc(uid), publicProfile(newUsername))
            UsernameChangeResult.Changed
        }.await()
    }

    /**
     * Creates or fixes publicProfiles/{uid} from the saved username. Accounts that picked a
     * username before friends existed have no public profile, so nobody could find them.
     * Called once per app start; it only writes when something is missing or out of date.
     */
    suspend fun syncPublicProfile(uid: String) {
        val username = userDoc(uid).get().await().getString("username") ?: return
        val current = publicProfileDoc(uid).get().await()
        if (current.getString("username") != username) {
            publicProfileDoc(uid).set(publicProfile(username)).await()
        }
    }

    /** Saves light/dark mode. [ThemePreference.System] removes the field to follow the phone again. */
    suspend fun setTheme(uid: String, theme: ThemePreference) {
        val value: Any = theme.firestoreValue ?: FieldValue.delete()
        userDoc(uid).set(mapOf("theme" to value), SetOptions.merge()).await()
    }

    private fun DocumentSnapshot?.toUserProfile() = UserProfile(
        username = this?.getString("username"),
        theme = ThemePreference.fromFirestore(this?.getString("theme")),
    )
}
