package fr.concoursradar.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UsernamesTest {
    @Test
    fun `names, mentions and profile links are normalized`() {
        assertEquals("marque_exemple", Usernames.normalize("  @Marque_Exemple "))
        assertEquals("marque.exemple", Usernames.normalize("marque.exemple"))
        assertEquals("marque_exemple", Usernames.normalize("https://www.instagram.com/marque_exemple/?hl=fr"))
        assertEquals("marque_exemple", Usernames.normalize("instagram.com/Marque_Exemple"))
    }

    @Test
    fun `invalid names are rejected`() {
        assertNull(Usernames.normalize(""))
        assertNull(Usernames.normalize("@"))
        assertNull(Usernames.normalize("marque exemple"))
        assertNull(Usernames.normalize("marque-exemple"))
        assertNull(Usernames.normalize("a".repeat(31)))
    }

    @Test
    fun `unknown server answers map to an error`() {
        assertEquals(FollowResult.ADDED, FollowResult.fromDb("added"))
        assertEquals(FollowResult.REFUSED, FollowResult.fromDb("refused"))
        assertEquals(FollowResult.ERROR, FollowResult.fromDb(""))
        assertEquals(FollowResult.ERROR, FollowResult.fromDb("something_new"))
    }
}
