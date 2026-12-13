package me.lesh.chatter.chat

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import me.lesh.chatter.eventsub.ModAction

/** One thing a mod did, as the activity page lists it. [at] is epoch millis. */
data class ModActivityEntry(val id: Long, val at: Long, val moderator: String, val action: ModAction)

/**
 * What mods did in each channel the user moderates, newest first, from EventSub's
 * `channel.moderate`. Twitch keeps no such history to fetch, so it starts with the session and is
 * kept in memory only, at most [MAX_PER_CHANNEL] actions a channel. Touched on the chat worker only.
 */
class ModActivity(private val now: () -> Long = System::currentTimeMillis) {
    private val _entries = MutableStateFlow<Map<String, List<ModActivityEntry>>>(emptyMap())

    /** Per channel, newest first. */
    val entries: StateFlow<Map<String, List<ModActivityEntry>>> = _entries

    private var nextId = 0L

    fun record(channel: String, moderator: String, action: ModAction) {
        val entry = ModActivityEntry(nextId++, now(), moderator, action)
        _entries.update { all ->
            val earlier = all[channel].orEmpty()
            val kept = if (earlier.size >= MAX_PER_CHANNEL) earlier.subList(0, MAX_PER_CHANNEL - 1) else earlier
            all + (channel to listOf(entry) + kept)
        }
    }

    fun forget(channel: String) = _entries.update { it - channel }

    fun keepOnly(channels: Set<String>) =
        _entries.update { all -> if (all.keys.all { it in channels }) all else all.filterKeys { it in channels } }

    fun clear() {
        _entries.value = emptyMap()
    }

    companion object {
        /** A wave of deletions in a big channel stays well within this; each entry is a few hundred bytes. */
        const val MAX_PER_CHANNEL = 500
    }
}
