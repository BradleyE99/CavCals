package com.example.cavcals.ui.friends

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cavcals.R
import com.example.cavcals.auth.AuthRepository
import com.example.cavcals.data.Friends
import com.example.cavcals.data.FriendsRepository
import com.example.cavcals.data.PublicUser
import com.example.cavcals.data.Relationship
import com.example.cavcals.data.UserRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchResult(val user: PublicUser, val relationship: Relationship)

data class FriendsUiState(
    /** The signed-in user's username; null means they can't send or receive requests yet. */
    val myUsername: String? = null,
    val isProfileLoading: Boolean = true,
    val query: String = "",
    val results: List<SearchResult> = emptyList(),
    val isSearching: Boolean = false,
    @param:StringRes val searchMessage: Int? = null,
    val incoming: List<PublicUser> = emptyList(),
    val outgoing: List<PublicUser> = emptyList(),
    val friends: List<PublicUser> = emptyList(),
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    /** People with a request/accept/remove still being saved, so their buttons are disabled. */
    val busy: Set<String> = emptySet(),
    @param:StringRes val actionError: Int? = null,
)

/**
 * Friends tab: search usernames, send/accept/decline/cancel requests, and remove friends.
 *
 * The lists come live from Firestore; this ViewModel only owns the search text and which
 * actions are in flight. Search results are matched against the live lists, so a result's button
 * flips from "Add" to "Requested" as soon as the request is written.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class FriendsViewModel : ViewModel() {

    private data class Social(
        val incoming: List<PublicUser> = emptyList(),
        val outgoing: List<PublicUser> = emptyList(),
        val friends: List<PublicUser> = emptyList(),
        val isLoading: Boolean = true,
        val failed: Boolean = false,
    )

    private sealed interface Search {
        data object Idle : Search
        data object Invalid : Search
        data object Running : Search
        data class Done(val prefix: String, val users: List<PublicUser>) : Search
        data object Failed : Search
    }

    private data class Actions(val busy: Set<String> = emptySet(), @param:StringRes val error: Int? = null)

    private val query = MutableStateFlow("")
    private val actions = MutableStateFlow(Actions())

    private val myUsername: Flow<Pair<Boolean, String?>> = AuthRepository.currentUser.flatMapLatest { user ->
        if (user == null) {
            flowOf(false to null)
        } else {
            UserRepository.profile(user.uid)
                .map<_, Pair<Boolean, String?>> { false to it.username }
                .onStart { emit(true to null) }
                .catch { emit(false to null) }
        }
    }

    private val social: Flow<Social> = AuthRepository.currentUser.flatMapLatest { user ->
        if (user == null) {
            flowOf(Social(isLoading = false))
        } else {
            combine(
                FriendsRepository.incomingRequests(user.uid),
                FriendsRepository.outgoingRequests(user.uid),
                FriendsRepository.friends(user.uid),
            ) { incoming, outgoing, friends -> Social(incoming, outgoing, friends, isLoading = false) }
                .onStart { emit(Social()) }
                .catch { e ->
                    Log.w(TAG, "Friends load failed: ${e.javaClass.simpleName}: ${e.message}")
                    emit(Social(isLoading = false, failed = true))
                }
        }
    }

    private val search: Flow<Search> = query
        .map { it.trim() }
        .distinctUntilChanged()
        .debounce(300)
        .flatMapLatest { text ->
            if (text.isEmpty()) return@flatMapLatest flowOf(Search.Idle)
            val prefix = Friends.searchPrefix(text) ?: return@flatMapLatest flowOf(Search.Invalid)
            flow {
                emit(Search.Running)
                try {
                    emit(Search.Done(prefix, FriendsRepository.search(prefix)))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Search failed: ${e.javaClass.simpleName}: ${e.message}")
                    emit(Search.Failed)
                }
            }
        }
        .onStart { emit(Search.Idle) }

    val uiState: StateFlow<FriendsUiState> =
        combine(myUsername, social, query, search, actions) { (profileLoading, username), social, query, search, actions ->
            val me = AuthRepository.currentUser.value?.uid.orEmpty()
            val friendIds = social.friends.map { it.uid }.toSet()
            val incomingIds = social.incoming.map { it.uid }.toSet()
            val outgoingIds = social.outgoing.map { it.uid }.toSet()
            FriendsUiState(
                myUsername = username,
                isProfileLoading = profileLoading,
                query = query,
                results = (search as? Search.Done)?.users.orEmpty().map {
                    SearchResult(it, Friends.relationship(it.uid, me, friendIds, incomingIds, outgoingIds))
                },
                isSearching = search is Search.Running,
                searchMessage = when (search) {
                    Search.Invalid -> R.string.friends_search_invalid
                    Search.Failed -> R.string.friends_search_failed
                    is Search.Done -> if (search.users.isEmpty()) R.string.friends_no_results else null
                    else -> null
                },
                incoming = social.incoming,
                outgoing = social.outgoing,
                friends = social.friends,
                isLoading = social.isLoading,
                loadFailed = social.failed,
                busy = actions.busy,
                actionError = actions.error,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FriendsUiState(),
        )

    fun onQueryChange(text: String) {
        query.value = text
    }

    fun onAddClick(user: PublicUser) = act(user.uid) { me -> FriendsRepository.sendRequest(me, user.uid) }

    fun onAcceptClick(user: PublicUser) = act(user.uid) { me -> FriendsRepository.acceptRequest(me, user.uid) }

    fun onDeclineClick(user: PublicUser) = act(user.uid) { me -> FriendsRepository.deleteRequest(user.uid, me) }

    fun onCancelRequestClick(user: PublicUser) = act(user.uid) { me -> FriendsRepository.deleteRequest(me, user.uid) }

    fun onRemoveFriendConfirmed(user: PublicUser) = act(user.uid) { me -> FriendsRepository.removeFriend(me, user.uid) }

    fun onErrorShown() = actions.update { it.copy(error = null) }

    private fun act(uid: String, block: suspend (me: String) -> Unit) {
        val me = AuthRepository.currentUser.value?.uid ?: return
        if (uid in actions.value.busy) return
        actions.update { it.copy(busy = it.busy + uid, error = null) }
        viewModelScope.launch {
            try {
                block(me)
                actions.update { it.copy(busy = it.busy - uid) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Friend action failed: ${e.javaClass.simpleName}: ${e.message}")
                val refused = e is FirebaseFirestoreException &&
                    e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                actions.update {
                    it.copy(
                        busy = it.busy - uid,
                        error = if (refused) R.string.friends_action_refused else R.string.friends_action_failed,
                    )
                }
            }
        }
    }

    private companion object {
        const val TAG = "FriendsViewModel"
    }
}
