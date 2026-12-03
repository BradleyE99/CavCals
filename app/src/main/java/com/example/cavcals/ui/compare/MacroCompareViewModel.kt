package com.example.cavcals.ui.compare

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cavcals.analyze.Macros
import com.example.cavcals.auth.AuthRepository
import com.example.cavcals.data.Friends
import com.example.cavcals.data.FriendsRepository
import com.example.cavcals.data.MealRepository
import com.example.cavcals.data.PublicUser
import com.example.cavcals.data.SavedMeal
import com.example.cavcals.ui.common.startOfToday
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.util.Date

/** One column of the comparison: a person's meals on the selected day. [user] is null for "you". */
data class PersonDay(
    val user: PublicUser?,
    val meals: List<SavedMeal> = emptyList(),
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
) {
    val isMe: Boolean get() = user == null
    val totals: Macros get() = Friends.dayTotals(meals)
}

data class MacroCompareUiState(
    val day: Date = startOfToday(),
    val friends: List<PublicUser> = emptyList(),
    val friendsLoading: Boolean = true,
    val friendsLoadFailed: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
    /** You first, then the selected friends in the order of [friends]. */
    val people: List<PersonDay> = listOf(PersonDay(user = null)),
)

/**
 * Macro tab: your day's totals and meals next to the friends you pick.
 *
 * Each person gets their own Firestore listener on users/{uid}/meals for the day, and their own
 * loading/failed state, so one friend's meals failing to load (for example, rules not deployed
 * yet) doesn't hide everyone else's. firestore.rules only lets friends read each other's meals.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MacroCompareViewModel : ViewModel() {

    private sealed interface FriendsResult {
        data object Loading : FriendsResult
        data class Loaded(val friends: List<PublicUser>) : FriendsResult
        data object Failed : FriendsResult
    }

    private val selectedDay = MutableStateFlow(startOfToday())
    private val selectedIds = MutableStateFlow<Set<String>>(emptySet())

    private val friends: Flow<FriendsResult> = AuthRepository.currentUser.flatMapLatest { user ->
        if (user == null) {
            flowOf(FriendsResult.Loaded(emptyList()))
        } else {
            FriendsRepository.friends(user.uid)
                .map<List<PublicUser>, FriendsResult> { FriendsResult.Loaded(it) }
                .onStart { emit(FriendsResult.Loading) }
                .catch { e ->
                    Log.w(TAG, "Friends load failed: ${e.javaClass.simpleName}: ${e.message}")
                    emit(FriendsResult.Failed)
                }
        }
    }

    /** Selected friends that are still friends (someone may unfriend you while you look). */
    private val compared: Flow<List<PublicUser>> = combine(friends, selectedIds) { result, ids ->
        (result as? FriendsResult.Loaded)?.friends.orEmpty().filter { it.uid in ids }
    }.distinctUntilChanged()

    private val people: Flow<List<PersonDay>> =
        combine(AuthRepository.currentUser, selectedDay, compared) { user, day, others -> Triple(user, day, others) }
            .flatMapLatest { (user, day, others) ->
                if (user == null) return@flatMapLatest flowOf(listOf(PersonDay(user = null, isLoading = false)))
                val columns = listOf(personDay(user.uid, null, day)) + others.map { personDay(it.uid, it, day) }
                combine(columns) { it.toList() }
            }

    val uiState: StateFlow<MacroCompareUiState> =
        combine(selectedDay, friends, selectedIds, people) { day, friendsResult, ids, people ->
            MacroCompareUiState(
                day = day,
                friends = (friendsResult as? FriendsResult.Loaded)?.friends.orEmpty(),
                friendsLoading = friendsResult is FriendsResult.Loading,
                friendsLoadFailed = friendsResult is FriendsResult.Failed,
                selectedIds = ids,
                people = people,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MacroCompareUiState(),
        )

    fun onDayChange(day: Date) {
        selectedDay.value = day
    }

    fun onFriendToggle(uid: String) {
        selectedIds.update { if (uid in it) it - uid else it + uid }
    }

    private fun personDay(uid: String, user: PublicUser?, day: Date): Flow<PersonDay> =
        MealRepository.mealsOn(uid, day)
            .map { PersonDay(user, it, isLoading = false) }
            .onStart { emit(PersonDay(user)) }
            .catch { e ->
                Log.w(TAG, "Meals load failed: ${e.javaClass.simpleName}: ${e.message}")
                emit(PersonDay(user, isLoading = false, loadFailed = true))
            }

    private companion object {
        const val TAG = "MacroCompareViewModel"
    }
}
