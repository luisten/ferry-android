package fi.ferry.messenger.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Stories of the people you chat with (design v4, the iOS repo's docs/design/mockups-v4-stories.html; iOS `Story`).
 * Instagram's rules are the engine's (core/chat/stories.go): whose story is up, new or seen, what may be sent. Here:
 * the ring's look, the viewer's data, and its words.
 */
object Story {
    /**
     * A person's story for one of our accounts, as the engine's `Stories` updates say it: up until `until` (ms; our own
     * clock ends it, as this copy can be a day old), new or seen, and new for close friends until then.
     */
    @Serializable
    data class State(
        val seen: Boolean = false,
        val until: Long,
        @SerialName("close_friends_until") val closeFriendsUntil: Long? = null,
    )

    /**
     * The ring on a picture (design v4 A): solid ink for new, the same with a green star for close friends, thin grey for
     * seen. A ring always means a story, never an account. `spoken` is what TalkBack adds to a row or a face (never a
     * shade alone); `state` follows "Maya Chen's story, ".
     */
    enum class Ring(val spoken: String, val state: String) {
        NEW("new story", "new"),
        CLOSE_FRIENDS("new story for close friends", "new, for close friends"),
        SEEN("story seen", "seen"),
    }

    fun ring(state: State?, now: Long): Ring? {
        if (state == null || state.until <= now) return null
        if (state.seen) return Ring.SEEN
        return if ((state.closeFriendsUntil ?: 0) > now) Ring.CLOSE_FRIENDS else Ring.NEW
    }

    /**
     * The ring around a picture of `size` dp (the sheet's table, 28 to 120): the gap, the line for new and for seen, and
     * the disc the close-friends star sits on (the star is about four fifths of it).
     */
    class Metrics(size: Float) {
        val gap = if (size <= 36) 1.5f else if (size <= 52) 2f else if (size <= 64) 2.5f else 3f
        val line = if (size <= 52) 2f else if (size <= 88) 3f else 3.5f
        val seenLine = if (size <= 52) 1f else 1.5f
        val star = if (size <= 28) 13f else if (size <= 36) 14f else if (size <= 52) 18f else if (size <= 64) 20f else if (size <= 88) 24f else 30f

        /** How far the ring reaches past the picture. */
        fun reach(ring: Ring) = gap + if (ring == Ring.SEEN) seenLine else line
    }

    /** Whose story, opened from which chat: the chat's account is the one that watches, likes and replies. */
    data class Target(val room: String, val user: String)

    /**
     * A story as the engine read it (`IGStory`): its items, oldest first, where to start (the first one Instagram
     * doesn't have as seen), and the chat a reply goes to (our DM with them; none with someone we've never messaged).
     */
    @Serializable
    data class Reel(
        val user: String,
        val items: List<Item>,
        val start: Int = 0,
        @SerialName("reply_room") val replyRoom: String? = null,
    )

    /** One photo or video. `id` is Instagram's ID for it; `preview` a video's still. */
    @Serializable
    data class Item(
        val id: String,
        val ts: Long,
        @SerialName("video") val isVideo: Boolean = false,
        val url: String,
        val preview: String? = null,
        val duration: Double? = null,
        val liked: Boolean = false,
        @SerialName("can_reply") val canReply: Boolean = false,
        @SerialName("close_friends") val closeFriends: Boolean = false,
        val seen: Boolean = false,
    ) {
        val mimetype: String get() = if (isVideo) "video/mp4" else "image/jpeg"
    }

    /** What opening a story came to. The app never tries again by itself: each try is one more question to Instagram. */
    sealed interface Load {
        data class Opened(val reel: Reel) : Load
        /** It ended before it could open (the ring was up to a day old). */
        data object Ended : Load
        data object Offline : Load
        data object Failed : Load
    }

    /** A photo stays this long (ms); a video plays once, for its length. */
    const val PHOTO_MS = 5_000L
    /** An item counts as seen once it has been on screen, loaded, for this long (ms). */
    const val SEEN_AFTER_MS = 1_000L

    /**
     * How full item `index`'s bar is while `current` shows at `progress` (0…1): bars before it fill only for what counted
     * as seen (now, or by Instagram's account of it), so a quick skip stays dim.
     */
    fun barFill(index: Int, current: Int, progress: Float, counted: Boolean): Float =
        if (index == current) progress.coerceIn(0f, 1f) else if (index < current && counted) 1f else 0f

    /** "now", "12m", "3h": how long ago an item went up. */
    fun age(ts: Long, now: Long): String {
        val seconds = maxOf(0, now / 1000 - ts / 1000)
        if (seconds < 60) return "now"
        return if (seconds < 3600) "${seconds / 60}m" else "${seconds / 3600}h"
    }

    /** The same, spoken: "just now", "12 minutes ago", "3 hours ago". */
    fun spokenAge(ts: Long, now: Long): String {
        val seconds = maxOf(0, now / 1000 - ts / 1000)
        if (seconds < 60) return "just now"
        val (n, unit) = if (seconds < 3600) seconds / 60 to "minute" else seconds / 3600 to "hour"
        return "$n $unit${if (n == 1L) "" else "s"} ago"
    }

    /** "Maya Chen's story, photo, 2 of 4, 3 hours ago, for close friends": where TalkBack lands in the viewer. */
    fun spokenItem(name: String, item: Item, index: Int, count: Int, now: Long): String =
        listOfNotNull("$name's story", if (item.isVideo) "video" else "photo", "${index + 1} of $count", spokenAge(item.ts, now),
            "for close friends".takeIf { item.closeFriends }).joinToString(", ")

    /** "Maya" for "Maya Chen": the viewer's words are about one person. */
    fun firstName(name: String): String = name.split(' ').firstOrNull { it.isNotEmpty() } ?: name

    // Words (the sheet's table)

    data class Words(val title: String, val body: String)

    /**
     * The notice, shown once ever, before anything is fetched: watching is visible, and as which account (its name and
     * @handle). `account` is null with one account, where nothing names it.
     */
    fun notice(name: String, account: Pair<String, String?>?): Words {
        val first = firstName(name)
        val title = "$first will see that you viewed it"
        if (account == null) {
            return Words(title, "Instagram shows people who viewed their story, so you'll be in $first's list. They see your replies and likes too.")
        }
        val handle = account.second?.let { " (@$it)" }.orEmpty()
        return Words(title, "Instagram shows people who viewed their story. You're opening this one as ${account.first}$handle, the account this " +
            "chat belongs to. Replies and likes come from it too.")
    }

    data class Failure(val title: String, val body: String, val retry: Boolean)

    /** What stands in for the story when it can't show: a title, a line, and whether trying again makes sense. */
    fun failure(load: Load, name: String): Failure? {
        val first = firstName(name)
        return when (load) {
            is Load.Opened -> null
            Load.Ended -> Failure("This story has ended", "Stories last 24 hours. $first's finished before it could open.", false)
            Load.Offline -> Failure("You're offline", "$first's story will open when you're back online.", true)
            Load.Failed -> Failure("Couldn't load $first's story", "Instagram didn't answer. Nothing was marked as seen.", true)
        }
    }

    /** The hint on a picture that opens a story: "Opens it as Alex Studio. Maya will see that you viewed it." */
    fun openHint(name: String, account: String?): String =
        "Opens it${account?.let { " as $it" }.orEmpty()}. ${firstName(name)} will see that you viewed it."
}
