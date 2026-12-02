package fr.concoursradar.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The user's favourite accounts ("Mes favoris"), a quick selection among the followed accounts.
 * Kept on the phone only: no user account, nothing personal sent to the server.
 */
interface FavoriteAccounts {
    val favorites: Flow<Set<String>>
    suspend fun set(username: String, favorite: Boolean)
}

@Singleton
class DataStoreFavoriteAccounts @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : FavoriteAccounts {

    override val favorites: Flow<Set<String>> = dataStore.data.map { it[KEY].orEmpty() }

    override suspend fun set(username: String, favorite: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[KEY].orEmpty()
            prefs[KEY] = if (favorite) current + username else current - username
        }
    }

    private companion object {
        val KEY = stringSetPreferencesKey("favorite_accounts")
    }
}
