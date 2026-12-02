package fr.concoursradar.app.ui.feed

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import fr.concoursradar.app.R
import fr.concoursradar.app.data.EntryType
import fr.concoursradar.app.data.FeedFilters
import fr.concoursradar.app.data.FollowResult
import fr.concoursradar.app.data.Usernames

private val rowPadding = PaddingValues(horizontal = 16.dp)
private val chipSpacing = Arrangement.spacedBy(8.dp)

/** Row 1: account + favourites + how to enter. Row 2: themes. */
@Composable
fun FilterBar(
    filters: FeedFilters,
    options: FilterOptions,
    favorites: Set<String>,
    onAccountClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onClearAccount: () -> Unit,
    onToggleEntryType: (EntryType) -> Unit,
    onToggleCategory: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LazyRow(contentPadding = rowPadding, horizontalArrangement = chipSpacing) {
            item {
                val accounts = filters.accounts
                if (accounts.isEmpty()) {
                    FilterChip(
                        selected = false,
                        onClick = onAccountClick,
                        label = { Text(stringResource(R.string.account_all)) },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
                    )
                } else {
                    InputChip(
                        selected = true,
                        onClick = onAccountClick,
                        label = {
                            Text(
                                if (accounts.size == 1) {
                                    stringResource(R.string.account_filter, accounts.first())
                                } else {
                                    pluralStringResource(R.plurals.accounts_selected, accounts.size, accounts.size)
                                },
                            )
                        },
                        trailingIcon = {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.clear_filters),
                                modifier = Modifier.clickable(onClick = onClearAccount),
                            )
                        },
                    )
                }
            }
            if (favorites.isNotEmpty()) {
                item {
                    FilterChip(
                        selected = filters.accounts == favorites,
                        onClick = onFavoritesClick,
                        label = { Text(stringResource(R.string.favorites_chip)) },
                        leadingIcon = { Icon(Icons.Filled.Favorite, contentDescription = null) },
                    )
                }
            }
            items(EntryType.filterable) { type ->
                FilterChip(
                    selected = type in filters.entryTypes,
                    onClick = { onToggleEntryType(type) },
                    label = { Text(stringResource(type.labelRes())) },
                )
            }
        }
        LazyRow(contentPadding = rowPadding, horizontalArrangement = chipSpacing) {
            items(options.categories, key = { it.slug }) { category ->
                FilterChip(
                    selected = category.slug in filters.categories,
                    onClick = { onToggleCategory(category.slug) },
                    label = { Text("${categoryEmoji(category.slug)} ${category.label}") },
                )
            }
        }
    }
}

/**
 * Multi-select list of followed accounts, favourites first (the heart stars an account for the
 * "Mes favoris" chip). The search field doubles as the way to follow a new account: when its text
 * is a valid username that is not followed yet, a "Suivre @…" row appears.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSheet(
    accounts: List<String>,
    selected: Set<String>,
    favorites: Set<String>,
    follow: FollowState,
    onToggle: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onClear: () -> Unit,
    onFollow: (String) -> Unit,
    onResetFollow: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val needle = query.trim().removePrefix("@")
    val candidate = Usernames.normalize(query)?.takeIf { it !in accounts }
    val visible = accounts
        .filter { needle.isBlank() || it.contains(needle, ignoreCase = true) || it == candidate }
        .sortedByDescending { it in favorites }   // stable: alphabetical order kept within each group
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.navigationBarsPadding().imePadding()) {
            Text(
                stringResource(R.string.account_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Text(
                stringResource(R.string.account_sheet_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    onResetFollow()
                },
                singleLine = true,
                label = { Text(stringResource(R.string.account_search)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            )
            follow.result?.let { result ->
                Text(
                    followMessage(result, follow.username),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (result == FollowResult.ADDED || result == FollowResult.ALREADY_FOLLOWED) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
            LazyColumn {
                if (candidate != null) {
                    item(key = "follow") {
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.follow_action, candidate)) },
                            supportingContent = { Text(stringResource(R.string.follow_hint)) },
                            leadingContent = { Icon(Icons.Filled.Add, contentDescription = null) },
                            trailingContent = { if (follow.sending) CircularProgressIndicator(Modifier.size(24.dp)) },
                            modifier = Modifier
                                .clickable(enabled = !follow.sending) { onFollow(candidate) }
                                .padding(horizontal = 8.dp),
                        )
                    }
                }
                item(key = "all") {
                    AccountRow(stringResource(R.string.account_all), selected.isEmpty(), onClick = onClear)
                }
                items(visible, key = { it }) { username ->
                    AccountRow(
                        text = stringResource(R.string.account_filter, username),
                        checked = username in selected,
                        favorite = username in favorites,
                        favoriteLabel = username,
                        onToggleFavorite = { onToggleFavorite(username) },
                    ) {
                        onToggle(username)
                    }
                }
                if (accounts.isEmpty()) {
                    item(key = "none") {
                        Text(
                            stringResource(R.string.account_none),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun followMessage(result: FollowResult, username: String?): String {
    val name = username.orEmpty()
    return when (result) {
        FollowResult.ADDED -> stringResource(R.string.follow_added, name)
        FollowResult.ALREADY_FOLLOWED -> stringResource(R.string.follow_already, name)
        FollowResult.REFUSED -> stringResource(R.string.follow_refused, name)
        FollowResult.INVALID -> stringResource(R.string.follow_invalid)
        FollowResult.LIMIT_REACHED -> stringResource(R.string.follow_limit)
        FollowResult.RATE_LIMITED -> stringResource(R.string.follow_rate_limited)
        FollowResult.ERROR -> stringResource(R.string.follow_error)
    }
}

@Composable
private fun AccountRow(
    text: String,
    checked: Boolean,
    favorite: Boolean? = null,   // null: no heart (the "all accounts" row)
    favoriteLabel: String = "",
    onToggleFavorite: () -> Unit = {},
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(text) },
        leadingContent = favorite?.let {
            {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = stringResource(
                            if (favorite) R.string.favorite_remove else R.string.favorite_add,
                            favoriteLabel,
                        ),
                        tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        trailingContent = { Checkbox(checked = checked, onCheckedChange = null) },
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 8.dp),
    )
}
