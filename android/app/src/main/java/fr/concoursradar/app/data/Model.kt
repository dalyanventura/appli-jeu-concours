package fr.concoursradar.app.data

import java.time.Instant
import java.time.LocalDate

/** How to enter, as computed by the collector (posts.entry_type). */
enum class EntryType(val dbValue: String) {
    INSTAGRAM("instagram"),
    PURCHASE("purchase"),
    IN_STORE("in_store"),
    EXTERNAL_FORM("external_form"),
    OTHER("other");

    companion object {
        fun fromDb(value: String?): EntryType = entries.firstOrNull { it.dbValue == value } ?: OTHER

        /** Offered as filters ("other" is not a useful filter). */
        val filterable = listOf(INSTAGRAM, PURCHASE, IN_STORE, EXTERNAL_FORM)
    }
}

enum class MediaType { IMAGE, VIDEO, CAROUSEL_ALBUM }

data class Contest(
    val id: String,
    val permalink: String,
    val caption: String,
    val imageUrl: String?,          // null for videos (media_url is an .mp4) or missing media
    val mediaType: MediaType,
    val author: String?,            // only for posts read from a followed account
    val publishedAt: Instant,
    val categories: List<String>,
    val entryType: EntryType,
    val deadline: LocalDate?,
)

data class Category(val slug: String, val label: String)

enum class SortOrder { RECENT, ENDING_SOON }

data class FeedFilters(
    val categories: Set<String> = emptySet(),
    val accounts: Set<String> = emptySet(),
    val entryTypes: Set<EntryType> = emptySet(),
    val sort: SortOrder = SortOrder.RECENT,
) {
    val isFiltered: Boolean get() = categories.isNotEmpty() || accounts.isNotEmpty() || entryTypes.isNotEmpty()
}

/** Outcome of `follow_account` (see supabase/migrations/20261201120000_follow_account_from_app.sql). */
enum class FollowResult(val dbValue: String) {
    ADDED("added"),
    ALREADY_FOLLOWED("already_followed"),
    REFUSED("refused"),
    INVALID("invalid"),
    LIMIT_REACHED("limit_reached"),
    RATE_LIMITED("rate_limited"),
    ERROR("");

    companion object {
        fun fromDb(value: String): FollowResult = entries.firstOrNull { it.dbValue == value && it != ERROR } ?: ERROR
    }
}

object Usernames {
    private val valid = Regex("^[a-z0-9._]{1,30}$")
    private val profileUrl = Regex("""instagram\.com/([A-Za-z0-9._]+)""", RegexOption.IGNORE_CASE)

    /** "@Marque", "marque " or a profile link (https://www.instagram.com/marque/?hl=fr) → "marque"; null if invalid. */
    fun normalize(input: String): String? {
        val trimmed = input.trim()
        val raw = profileUrl.find(trimmed)?.groupValues?.get(1) ?: trimmed.removePrefix("@")
        return raw.lowercase().takeIf { valid.matches(it) }
    }
}
