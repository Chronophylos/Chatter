package me.lesh.chatter.chat

/**
 * Twitch sends each whisper over IRC and over EventSub, at different moments and with different
 * ids. Whichever copy comes first is kept; the other way's copy of the same text from the same
 * person to the same account is dropped. So a whisper arrives as long as either way works.
 *
 * Only touched on [ChatRepository]'s worker.
 */
class WhisperCopies(private val now: () -> Long = System::currentTimeMillis) {
    enum class Route { Irc, EventSub }

    private class Arrival(val route: Route, val key: String, val id: String, val at: Long)

    /** Oldest first; each waits for its copy from the other way until [WINDOW_MS] passed. */
    private val waiting = ArrayDeque<Arrival>()

    /**
     * The id of the copy of this whisper that already came the other way, or null if this copy
     * is the first.
     */
    fun earlierCopy(route: Route, owner: String, login: String, text: String, id: String): String? {
        val time = now()
        while (waiting.isNotEmpty() && time - waiting.first().at > WINDOW_MS) waiting.removeFirst()
        val key = "$owner ${login.lowercase()} ${text.trim()}"
        // One copy cancels one: a person who sends "?" twice still shows up twice.
        val twin = waiting.indexOfFirst { it.route != route && it.key == key }
        if (twin >= 0) return waiting.removeAt(twin).id
        waiting.addLast(Arrival(route, key, id, time))
        if (waiting.size > MAX_WAITING) waiting.removeFirst()
        return null
    }

    private companion object {
        /** EventSub and IRC are each a second or two behind at worst; this covers a slow phone too. */
        const val WINDOW_MS = 60_000L
        const val MAX_WAITING = 64
    }
}
