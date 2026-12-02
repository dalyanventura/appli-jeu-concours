package fr.concoursradar.app.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.concoursradar.app.data.Category
import fr.concoursradar.app.data.Contest
import fr.concoursradar.app.data.ContestRepository
import fr.concoursradar.app.data.EntryType
import fr.concoursradar.app.data.FavoriteAccounts
import fr.concoursradar.app.data.FeedFilters
import fr.concoursradar.app.data.FollowResult
import fr.concoursradar.app.data.SortOrder
import fr.concoursradar.app.data.Usernames
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FilterOptions(
    val categories: List<Category> = emptyList(),
    val accounts: List<String> = emptyList(),
) {
    fun label(slug: String): String = categories.firstOrNull { it.slug == slug }?.label ?: slug
}

/** Adding a followed account from the account sheet. */
data class FollowState(
    val sending: Boolean = false,
    val username: String? = null,
    val result: FollowResult? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FeedViewModel @Inject constructor(
    private val repository: ContestRepository,
    private val favoriteAccounts: FavoriteAccounts,
) : ViewModel() {

    private val _filters = MutableStateFlow(FeedFilters())
    val filters: StateFlow<FeedFilters> = _filters.asStateFlow()

    private val _options = MutableStateFlow(FilterOptions())
    val options: StateFlow<FilterOptions> = _options.asStateFlow()

    private val _follow = MutableStateFlow(FollowState())
    val follow: StateFlow<FollowState> = _follow.asStateFlow()

    /** Accounts the user starred, stored on the phone. */
    val favorites: StateFlow<Set<String>> = favoriteAccounts.favorites
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val isConfigured: Boolean get() = repository.isConfigured

    /** A new pager per filter change; cachedIn keeps pages across configuration changes. */
    val contests: Flow<PagingData<Contest>> = _filters
        .flatMapLatest { repository.contests(it) }
        .cachedIn(viewModelScope)

    init {
        loadOptions()
    }

    /** Themes and followed accounts; failures are silent here (the feed shows the error and retry). */
    fun loadOptions() {
        viewModelScope.launch {
            runCatching { repository.categories() }.onSuccess { list -> _options.update { it.copy(categories = list) } }
            loadAccounts()
        }
    }

    private suspend fun loadAccounts() {
        runCatching { repository.accounts() }.onSuccess { list -> _options.update { it.copy(accounts = list) } }
    }

    fun followAccount(input: String) {
        if (_follow.value.sending) return
        val username = Usernames.normalize(input)
        if (username == null) {
            _follow.value = FollowState(result = FollowResult.INVALID)
            return
        }
        _follow.value = FollowState(sending = true, username = username)
        viewModelScope.launch {
            val result = try {
                repository.followAccount(username)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FollowResult.ERROR
            }
            if (result == FollowResult.ADDED) loadAccounts()
            // following from the app means the user cares about this account: star it
            if (result == FollowResult.ADDED || result == FollowResult.ALREADY_FOLLOWED) {
                favoriteAccounts.set(username, favorite = true)
            }
            _follow.value = FollowState(username = username, result = result)
        }
    }

    fun resetFollow() {
        if (!_follow.value.sending) _follow.value = FollowState()
    }

    fun toggleCategory(slug: String) = _filters.update {
        it.copy(categories = if (slug in it.categories) it.categories - slug else it.categories + slug)
    }

    fun toggleEntryType(type: EntryType) = _filters.update {
        it.copy(entryTypes = if (type in it.entryTypes) it.entryTypes - type else it.entryTypes + type)
    }

    fun toggleAccount(username: String) = _filters.update {
        it.copy(accounts = if (username in it.accounts) it.accounts - username else it.accounts + username)
    }

    fun toggleFavorite(username: String) {
        viewModelScope.launch { favoriteAccounts.set(username, favorite = username !in favorites.value) }
    }

    /** "Mes favoris" chip: filter on the starred accounts, or back to all accounts if already shown. */
    fun toggleFavoritesFilter() {
        viewModelScope.launch {
            val favorites = favoriteAccounts.favorites.first()
            _filters.update {
                it.copy(accounts = if (favorites.isEmpty() || it.accounts == favorites) emptySet() else favorites)
            }
        }
    }

    fun clearAccounts() = _filters.update { it.copy(accounts = emptySet()) }

    fun setSort(sort: SortOrder) = _filters.update { it.copy(sort = sort) }

    fun clearFilters() = _filters.update { FeedFilters(sort = it.sort) }
}
