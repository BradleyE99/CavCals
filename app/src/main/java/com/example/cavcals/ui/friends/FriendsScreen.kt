package com.example.cavcals.ui.friends

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cavcals.R
import com.example.cavcals.ui.common.LocalBottomBarInset
import com.example.cavcals.data.PublicUser
import com.example.cavcals.data.Relationship
import com.example.cavcals.ui.components.Avatar
import com.example.cavcals.ui.components.Banner
import com.example.cavcals.ui.components.BannerTone
import com.example.cavcals.ui.components.CavCard
import com.example.cavcals.ui.components.EmptyState
import com.example.cavcals.ui.components.LoadingCards
import com.example.cavcals.ui.components.ScreenHeader
import com.example.cavcals.ui.components.SectionHeader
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp + LocalBottomBarInset.current),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.friends_title),
                trailing = state.myUsername?.let { name -> { UsernameBadge(name) } },
            )
        }

        if (!state.isProfileLoading && !canAct) {
            item {
                Banner(
                    text = stringResource(R.string.friends_need_username),
                    icon = Icons.Rounded.AlternateEmail,
                    tone = BannerTone.Warning,
                )
            }
        }

        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.friends_search_label)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (state.query.isNotEmpty()) {
                    {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.friends_clear_search))
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                enabled = canAct,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Search,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        when {
            state.isSearching -> item { LoadingCards(count = 1, height = 68.dp) }
            state.searchMessage != null -> item {
                val isError = state.searchMessage != R.string.friends_no_results
                if (isError) {
                    Banner(text = stringResource(state.searchMessage, state.query.trim()), icon = Icons.Rounded.ErrorOutline)
                } else {
                    EmptyState(icon = Icons.Rounded.SearchOff, title = stringResource(state.searchMessage, state.query.trim()))
                }
            }
            else -> items(state.results, key = { "result_" + it.user.uid }) { result ->
                PersonRow(result.user) {
                    val busy = result.user.uid in state.busy
                    when (result.relationship) {
                        Relationship.Self -> StatusPill(R.string.friends_status_you)
                        Relationship.Friend -> StatusPill(R.string.friends_status_friend)
                        Relationship.RequestSent -> StatusPill(R.string.friends_status_requested)
                        Relationship.RequestReceived ->
                            ActionButton(R.string.friends_accept, Icons.Rounded.Check, busy) { onAccept(result.user) }
                        Relationship.None ->
                            ActionButton(R.string.friends_add, Icons.Rounded.PersonAdd, busy, enabled = canAct) {
                                onAdd(result.user)
                            }
                    }
                }
            }
        }

        state.actionError?.let { error ->
            item { Banner(text = stringResource(error), icon = Icons.Rounded.ErrorOutline) }
        }

        when {
            state.isLoading -> item { LoadingCards(count = 3, height = 68.dp) }
            state.loadFailed -> item {
                Banner(text = stringResource(R.string.friends_load_failed), icon = Icons.Rounded.CloudOff)
            }
            else -> {
                if (state.incoming.isNotEmpty()) {
                    item { SectionHeader(stringResource(R.string.friends_requests_section), count = state.incoming.size) }
                    items(state.incoming, key = { "in_" + it.uid }) { user ->
                        val busy = user.uid in state.busy
                        PersonRow(user) {
                            FilledTonalIconButton(onClick = { onDecline(user) }, enabled = !busy) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.friends_decline))
                            }
                            ActionButton(R.string.friends_accept, Icons.Rounded.Check, busy) { onAccept(user) }
                        }
                    }
                }

                item { SectionHeader(stringResource(R.string.friends_list_section), count = state.friends.size) }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                        Text(
                            stringResource(R.string.friends_privacy_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (state.friends.isEmpty()) {
                    item { EmptyState(icon = Icons.Rounded.Groups, title = stringResource(R.string.friends_none)) }
                }
                items(state.friends, key = { "friend_" + it.uid }) { user ->
                    PersonRow(user) {
                        FilledTonalIconButton(onClick = { confirmRemove = user }, enabled = user.uid !in state.busy) {
                            Icon(
                                Icons.Rounded.PersonRemove,
                                contentDescription = stringResource(R.string.friends_remove),
                            )
                        }
                    }
                }

                if (state.outgoing.isNotEmpty()) {
                    item { SectionHeader(stringResource(R.string.friends_sent_section), count = state.outgoing.size) }
                    items(state.outgoing, key = { "out_" + it.uid }) { user ->
                        PersonRow(user) {
                            TextButton(onClick = { onCancelRequest(user) }, enabled = user.uid !in state.busy) {
                                Text(stringResource(R.string.friends_cancel_request), style = MaterialTheme.typography.labelLarge)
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
            icon = { Avatar(displayName(user), size = 56.dp) },
            title = { Text(stringResource(R.string.friends_remove_title, displayName(user))) },
            text = { Text(stringResource(R.string.friends_remove_body)) },
            confirmButton = {
                Button(onClick = {
                    onRemoveConfirmed(user)
                    confirmRemove = null
                }, shape = CircleShape) { Text(stringResource(R.string.friends_remove_confirm)) }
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
private fun UsernameBadge(name: String) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(name, size = 28.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            "@$name",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun StatusPill(text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun ActionButton(
    text: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    busy: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !busy,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        if (busy) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.padding(end = 6.dp).size(16.dp))
        } else {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(18.dp))
        }
        Text(stringResource(text), style = MaterialTheme.typography.labelLarge)
    }
}

/** Avatar and @username on the left, that person's buttons on the right. */
@Composable
private fun PersonRow(user: PublicUser, actions: @Composable () -> Unit) {
    val name = displayName(user)
    CavCard(contentPadding = 12.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Avatar(name)
            Spacer(Modifier.width(4.dp))
            Text(
                if (user.username != null) "@$name" else name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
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
