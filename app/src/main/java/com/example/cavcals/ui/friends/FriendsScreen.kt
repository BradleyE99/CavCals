package com.example.cavcals.ui.friends

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cavcals.R
import com.example.cavcals.data.PublicUser
import com.example.cavcals.data.Relationship
import com.example.cavcals.ui.theme.CavCalsTheme

/** Friends tab: connects [FriendsContent] to [FriendsViewModel]. */
@Composable
fun FriendsScreen(
    modifier: Modifier = Modifier,
    viewModel: FriendsViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    FriendsContent(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onAdd = viewModel::onAddClick,
        onAccept = viewModel::onAcceptClick,
        onDecline = viewModel::onDeclineClick,
        onCancelRequest = viewModel::onCancelRequestClick,
        onRemoveConfirmed = viewModel::onRemoveFriendConfirmed,
        modifier = modifier,
    )
}

@Composable
fun FriendsContent(
    state: FriendsUiState,
    onQueryChange: (String) -> Unit,
    onAdd: (PublicUser) -> Unit,
    onAccept: (PublicUser) -> Unit,
    onDecline: (PublicUser) -> Unit,
    onCancelRequest: (PublicUser) -> Unit,
    onRemoveConfirmed: (PublicUser) -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmRemove by remember { mutableStateOf<PublicUser?>(null) }
    val canAct = state.myUsername != null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(stringResource(R.string.friends_title), style = MaterialTheme.typography.headlineMedium)
                state.myUsername?.let {
                    Text(stringResource(R.string.friends_your_username, it), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (!state.isProfileLoading && !canAct) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.friends_need_username), modifier = Modifier.padding(12.dp))
                }
            }
        }

        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                label = { Text(stringResource(R.string.friends_search_label)) },
                singleLine = true,
                enabled = canAct,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Search,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        when {
            state.isSearching -> item { Text(stringResource(R.string.friends_searching)) }
            state.searchMessage != null -> item {
                val isError = state.searchMessage != R.string.friends_no_results
                Text(
                    stringResource(state.searchMessage, state.query.trim()),
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> items(state.results, key = { "result_" + it.user.uid }) { result ->
                PersonRow(result.user) {
                    val busy = result.user.uid in state.busy
                    when (result.relationship) {
                        Relationship.Self -> StatusText(R.string.friends_status_you)
                        Relationship.Friend -> StatusText(R.string.friends_status_friend)
                        Relationship.RequestSent -> StatusText(R.string.friends_status_requested)
                        Relationship.RequestReceived ->
                            Button(onClick = { onAccept(result.user) }, enabled = !busy) {
                                Text(stringResource(R.string.friends_accept))
                            }
                        Relationship.None ->
                            Button(onClick = { onAdd(result.user) }, enabled = !busy && canAct) {
                                Text(stringResource(R.string.friends_add))
                            }
                    }
                }
            }
        }

        state.actionError?.let { error ->
            item {
                Text(
                    stringResource(error),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }

        when {
            state.isLoading -> item { Text(stringResource(R.string.friends_loading)) }
            state.loadFailed -> item {
                Text(stringResource(R.string.friends_load_failed), color = MaterialTheme.colorScheme.error)
            }
            else -> {
                if (state.incoming.isNotEmpty()) {
                    item { SectionTitle(R.string.friends_requests_section) }
                    items(state.incoming, key = { "in_" + it.uid }) { user ->
                        val busy = user.uid in state.busy
                        PersonRow(user) {
                            TextButton(onClick = { onDecline(user) }, enabled = !busy) {
                                Text(stringResource(R.string.friends_decline))
                            }
                            Button(onClick = { onAccept(user) }, enabled = !busy) {
                                Text(stringResource(R.string.friends_accept))
                            }
                        }
                    }
                }

                item { SectionTitle(R.string.friends_list_section) }
                item {
                    Text(stringResource(R.string.friends_privacy_note), style = MaterialTheme.typography.bodySmall)
                }
                if (state.friends.isEmpty()) {
                    item { Text(stringResource(R.string.friends_none)) }
                }
                items(state.friends, key = { "friend_" + it.uid }) { user ->
                    PersonRow(user) {
                        OutlinedButton(onClick = { confirmRemove = user }, enabled = user.uid !in state.busy) {
                            Text(stringResource(R.string.friends_remove))
                        }
                    }
                }

                if (state.outgoing.isNotEmpty()) {
                    item { SectionTitle(R.string.friends_sent_section) }
                    items(state.outgoing, key = { "out_" + it.uid }) { user ->
                        PersonRow(user) {
                            TextButton(onClick = { onCancelRequest(user) }, enabled = user.uid !in state.busy) {
                                Text(stringResource(R.string.friends_cancel_request))
                            }
                        }
                    }
                }
            }
        }
    }

    confirmRemove?.let { user ->
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            title = { Text(stringResource(R.string.friends_remove_title, displayName(user))) },
            text = { Text(stringResource(R.string.friends_remove_body)) },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveConfirmed(user)
                    confirmRemove = null
                }) { Text(stringResource(R.string.friends_remove_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = null }) { Text(stringResource(R.string.friends_remove_dismiss)) }
            },
        )
    }
}

@Composable
fun displayName(user: PublicUser): String = user.username ?: stringResource(R.string.friends_unknown_user)

@Composable
private fun SectionTitle(text: Int) {
    Text(stringResource(text), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun StatusText(text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}

/** A username on the left and that person's buttons on the right. */
@Composable
private fun PersonRow(user: PublicUser, actions: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                displayName(user),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            actions()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FriendsPreview() {
    CavCalsTheme {
        FriendsContent(
            state = FriendsUiState(
                myUsername = "Cav_Fan",
                isProfileLoading = false,
                query = "ja",
                results = listOf(
                    SearchResult(PublicUser("1", "jamie"), Relationship.None),
                    SearchResult(PublicUser("2", "Jas.p"), Relationship.Friend),
                ),
                incoming = listOf(PublicUser("3", "sam_lifts")),
                friends = listOf(PublicUser("2", "Jas.p")),
                isLoading = false,
            ),
            onQueryChange = {},
            onAdd = {},
            onAccept = {},
            onDecline = {},
            onCancelRequest = {},
            onRemoveConfirmed = {},
        )
    }
}
