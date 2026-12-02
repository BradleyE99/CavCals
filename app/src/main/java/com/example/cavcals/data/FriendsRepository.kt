package com.example.cavcals.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.tasks.await

/**
 * Friends, friend requests and username search in Firestore.
 *
 * - publicProfiles/{uid}: {username, usernameLower}. Only users with a username have one, so
 *   only they can be found. Search is a prefix range query on usernameLower.
 * - friendRequests/{from}_{to}: {from, to, createdAt}, a request waiting for an answer.
 * - users/{uid}/friends/{friendUid}: {since}, written on both sides when a request is accepted.
 *
 * firestore.rules enforces all of it (who may write what, and that only friends read meals);
 * the checks here just keep the app from attempting writes the server would refuse.
 */
@OptIn(ExperimentalCoroutinesApi::class)
object FriendsRepository {

    private val firestore = FirebaseFirestore.getInstance()

    private val publicProfiles = firestore.collection("publicProfiles")
    private val requests = firestore.collection("friendRequests")

    private fun friendsOf(uid: String) =
        firestore.collection("users").document(uid).collection("friends")

    /** Users whose username starts with [prefix] (already lowercase, see [Friends.searchPrefix]). */
    suspend fun search(prefix: String): List<PublicUser> {
        // "" sorts after every username character, so [prefix, prefix + ] is
        // "everything that starts with prefix". usernameLower has an automatic single-field index.
        val snapshot = publicProfiles
            .whereGreaterThanOrEqualTo("usernameLower", prefix)
            .whereLessThanOrEqualTo("usernameLower", prefix + "")
            .orderBy("usernameLower")
            .limit(Friends.SEARCH_LIMIT)
            .get()
            .await()
        return snapshot.documents.map { PublicUser(it.id, it.getString("username")) }
    }

    /** The signed-in user's friends, live, sorted by username. */
    fun friends(uid: String): Flow<List<PublicUser>> = withUsernames(ids(friendsOf(uid)) { it.id })

    /** Requests other people sent to [uid], live. */
    fun incomingRequests(uid: String): Flow<List<PublicUser>> =
        withUsernames(ids(requests.whereEqualTo("to", uid)) { it.getString("from") })

    /** Requests [uid] sent that are still waiting, live. */
    fun outgoingRequests(uid: String): Flow<List<PublicUser>> =
        withUsernames(ids(requests.whereEqualTo("from", uid)) { it.getString("to") })

    suspend fun sendRequest(me: String, them: String) {
        // The rules only accept a request from someone with a public profile. Older accounts
        // get one at app start, but that can fail (offline, or rules deployed after launch).
        UserRepository.syncPublicProfile(me)
        requests.document(Friends.requestId(me, them)).set(
            mapOf("from" to me, "to" to them, "createdAt" to FieldValue.serverTimestamp()),
        ).await()
    }

    /** Accepts [from]'s request: both friend documents and the request's removal in one batch. */
    suspend fun acceptRequest(me: String, from: String) {
        val since = mapOf("since" to FieldValue.serverTimestamp())
        firestore.batch()
            .set(friendsOf(me).document(from), since)
            .set(friendsOf(from).document(me), since)
            .delete(requests.document(Friends.requestId(from, me)))
            .commit()
            .await()
    }

    /** Declines a request (as its recipient) or cancels it (as its sender). */
    suspend fun deleteRequest(from: String, to: String) {
        requests.document(Friends.requestId(from, to)).delete().await()
    }

    /** Unfriends on both sides, so neither can see the other's meals any more. */
    suspend fun removeFriend(me: String, them: String) {
        firestore.batch()
            .delete(friendsOf(me).document(them))
            .delete(friendsOf(them).document(me))
            .commit()
            .await()
    }

    /** A live list of ids picked out of each document of [query]. */
    private fun ids(query: Query, pick: (DocumentSnapshot) -> String?): Flow<List<String>> =
        callbackFlow {
            val registration = query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents.orEmpty().mapNotNull(pick))
            }
            awaitClose { registration.remove() }
        }

    /**
     * Looks up each id's current username, so a friend who renames shows the new name.
     * mapLatest drops a lookup still running when the list changes again.
     */
    private fun withUsernames(ids: Flow<List<String>>): Flow<List<PublicUser>> =
        ids.distinctUntilChanged().mapLatest { list ->
            coroutineScope {
                list.map { id ->
                    async {
                        val name = runCatching { publicProfiles.document(id).get().await().getString("username") }
                            .getOrNull()
                        PublicUser(id, name)
                    }
                }.awaitAll()
            }.let(Friends::sortedByName)
        }
}
