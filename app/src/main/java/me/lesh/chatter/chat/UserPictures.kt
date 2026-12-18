package me.lesh.chatter.chat

import me.lesh.chatter.util.runCatchingCancellable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Whether [url] is Twitch's stand-in for an account without a picture of its own: the same figure
 * in one of a few colors, which says less about who it is than their initial does.
 */
fun isDefaultPicture(url: String): Boolean = url.isEmpty() || "/user-default-pictures" in url

/**
 * Profile picture URLs of chatters by lower-case login, looked up the first time they are asked
 * for: up to a hundred people in one Helix request. Kept in memory only; Coil caches the pictures.
 * Past [maxKnown] people, those asked for longest ago are forgotten, so typing names to whisper
 * cannot grow it without end.
 */
class UserPictures(
    /** The users' profile picture URLs by login; empty where they have none. */
    private val lookUp: suspend (logins: List<String>) -> Map<String, String>,
    private val scope: CoroutineScope,
    private val maxKnown: Int = MAX_KNOWN,
) {
    private val _urls = MutableStateFlow<Map<String, String?>>(emptyMap())

    /** Null for a known login without a picture of its own; absent while not looked up yet. */
    val urls: StateFlow<Map<String, String?>> = _urls

    /** The logins asked for, the one asked for longest ago first. */
    private val asked = LinkedHashSet<String>()

    fun request(logins: Collection<String>) {
        val wanted = logins.mapTo(LinkedHashSet()) { it.lowercase() }
        val (missing, forgotten) = synchronized(asked) {
            // Taken out and put back, so a login asked for again moves to the end.
            val missing = wanted.filterNot { asked.remove(it) }
            asked.addAll(wanted)
            // Never one asked for now, or a screen showing more people would ask for them again and again.
            val excess = asked.size - maxKnown
            val forgotten = if (excess <= 0) emptyList() else asked.asSequence().filter { it !in wanted }.take(excess).toList()
            asked.removeAll(forgotten.toSet())
            missing to forgotten
        }
        if (forgotten.isNotEmpty()) _urls.update { it - forgotten.toSet() }
        if (missing.isEmpty()) return
        scope.launch {
            val found = runCatchingCancellable { lookUp(missing) }.getOrElse {
                // Asked again next time, rather than shown without pictures for good.
                synchronized(asked) { asked.removeAll(missing.toSet()) }
                return@launch
            }
            _urls.update { known -> known + missing.associateWith { login -> found[login]?.takeUnless(::isDefaultPicture) } }
        }
    }
}

/** A login and a picture URL take a few hundred bytes; this many stay well under a megabyte. */
private const val MAX_KNOWN = 2_000
