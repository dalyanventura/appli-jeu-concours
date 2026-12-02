package fr.concoursradar.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FavoriteAccountsTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun store(scope: kotlinx.coroutines.CoroutineScope, file: File) =
        DataStoreFavoriteAccounts(PreferenceDataStoreFactory.create(scope = scope) { file })

    @Test
    fun `adds and removes favourites`() = runTest {
        val favorites = store(backgroundScope, File(folder.root, "prefs.preferences_pb"))
        assertEquals(emptySet<String>(), favorites.favorites.first())

        favorites.set("marque_a", favorite = true)
        favorites.set("marque_b", favorite = true)
        favorites.set("marque_a", favorite = true)   // idempotent
        assertEquals(setOf("marque_a", "marque_b"), favorites.favorites.first())

        favorites.set("marque_a", favorite = false)
        favorites.set("inconnue", favorite = false)   // removing a missing one is harmless
        assertEquals(setOf("marque_b"), favorites.favorites.first())
    }
}
