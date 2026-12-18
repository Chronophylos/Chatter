package me.lesh.chatter.chat

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import me.lesh.chatter.eventsub.EventSubEvent
import me.lesh.chatter.irc.IrcMessage
import me.lesh.chatter.net.AppJson
import me.lesh.chatter.net.decodeStored
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.Serializable

/**
 * A whisper the user received or sent, kept like a mention. For a sent one, [login],
 * [displayName] and [userId] are the recipient's.
 */
@Serializable
data class InboxWhisper(
    val id: String,
    val login: String,
    /** The sender's Twitch id, needed to answer. Null for older whispers. */
    val userId: String? = null,
    val displayName: String,
    val text: String,
    val timestamp: Long,
    /** ARGB color from the `color` tag, or null if the sender never picked one. */
    val color: Int? = null,
    val read: Boolean = false,
    /** The receiving account's user id; null for rows from before owners were stored. */
    val owner: String? = null,
    /** Sent by the user. Twitch keeps no history to read, so this is the only record of it. */
    val outgoing: Boolean = false,
    /**
     * Twitch's emote positions, as IRC's `emotes` tag. Only IRC sends them: a sent whisper and one
     * from EventSub have none, and older rows neither.
     */
    val emotes: String? = null,
) {
    companion object {
        /**
         * Reads a `WHISPER` line; EventSub sends the same whisper again, see [WhisperCopies]. Twitch
         * numbers whispers per thread, so thread and number together identify one.
         */
        fun from(msg: IrcMessage): InboxWhisper? {
            val login = msg.nick ?: return null
            val text = msg.trailing ?: return null
            val thread = msg.tag("thread-id") ?: login
            val number = msg.tag("message-id") ?: msg.tag("tmi-sent-ts") ?: System.nanoTime().toString()
            return InboxWhisper(
                id = "$thread-$number",
                login = login,
                userId = msg.tag("user-id"),
                displayName = msg.tag("display-name") ?: login,
                text = text,
                // Whispers carry no send time; they arrive as they are written.
                timestamp = System.currentTimeMillis(),
                color = MessageBuilder.parseColor(msg.tag("color")),
                emotes = msg.tag("emotes")?.ifEmpty { null },
            )
        }

        /** [displayName] is the recipient's, as far as it is known. */
        fun from(sent: SentWhisper, displayName: String) = InboxWhisper(
            id = sent.id,
            login = sent.login,
            userId = sent.userId,
            displayName = displayName,
            text = sent.text,
            timestamp = sent.timestamp,
            read = true,
            owner = sent.owner,
            outgoing = true,
        )

        /** EventSub sends no color; [color] is the one the sender has in the chat, if known. */
        fun from(event: EventSubEvent.Whispered, color: Int?) = InboxWhisper(
            id = event.whisperId,
            login = event.fromLogin,
            userId = event.fromUserId,
            displayName = event.fromDisplayName,
            text = event.text,
            // Arrival time on the phone, like a sent one, so the order holds with a clock that is off.
            timestamp = System.currentTimeMillis(),
            color = color,
        )
    }
}

/**
 * What the chat hands the inbox: a whisper to keep, or with [emotesOnly] the emotes of one it keeps.
 * With [announce] the whisper gets a notification once it is kept.
 */
data class WhisperForInbox(val whisper: InboxWhisper, val emotesOnly: Boolean = false, val announce: Boolean = false)

/** Every whisper received, newest first, kept across restarts. */
class WhisperInboxRepository(
    private val store: DataStore<Preferences>,
    /** The active account's user id; only its whispers are shown. */
    private val owner: StateFlow<String?>,
    /** Every account on the phone; see [me.lesh.chatter.auth.AuthRepository.knownUserIds]. */
    private val accounts: StateFlow<List<String>>,
    scope: CoroutineScope,
) {
    /**
     * The active account's whispers, newest first; see [InboxOwners]. Decoded only when they
     * changed: the mentions share the store.
     */
    private val active: StateFlow<Pair<String?, List<InboxWhisper>>> = combine(
        store.data.map { it[WHISPERS] }.distinctUntilChanged().map { decode(it).orEmpty() },
        owner,
    ) { all, me ->
        me to if (me == null) emptyList() else all.filter { it.owner == me }
    }.stateIn(scope, SharingStarted.Eagerly, null to emptyList())

    val whispers: StateFlow<List<InboxWhisper>> = active
        .map { it.second }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    /**
     * The active account with its conversations. The account comes along, so a list that lags
     * behind a switch is never taken for the next account's.
     */
    val activeConversations: Flow<Pair<String?, List<WhisperConversation>>> = active.map { (me, list) -> me to conversationsOf(list) }

    /** One per person, the most recent first. */
    val conversations: StateFlow<List<WhisperConversation>> = whispers
        .map(::conversationsOf)
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val unreadCount: StateFlow<Int> = whispers
        .map { list -> list.count { !it.read } }
        .stateIn(scope, SharingStarted.Eagerly, 0)

    private val _arrivals = MutableSharedFlow<InboxWhisper>(extraBufferCapacity = 16)
    /**
     * Whispers to be announced, each once it is kept, so its notification can be built from the
     * inbox. A copy that came again is not announced twice.
     */
    val arrivals: SharedFlow<InboxWhisper> = _arrivals

    /**
     * Keeps [whisper] for its [InboxWhisper.owner], whichever account is active by now. Checked in
     * the same write as the store, so an account removed meanwhile gets nothing: its
     * [forget] has run already, or will run after this.
     */
    suspend fun add(whisper: InboxWhisper, announce: Boolean = false) {
        var kept = false
        update { list ->
            val account = whisper.owner
            when {
                account == null || account !in accounts.value -> list
                // Whisper ids are per thread, so the same id can occur for another account.
                list.any { it.id == whisper.id && it.owner == account } -> list
                else -> (listOf(whisper) + list).take(LIMIT).also { kept = true }
            }
        }
        if (kept && announce) _arrivals.emit(whisper)
    }

    /**
     * Everything [owner] exchanged with [partner], newest first, read from the store rather than
     * [whispers], which can lag a moment behind a write.
     */
    suspend fun whispersWith(owner: String, partner: WhisperPartner): List<InboxWhisper> =
        decode(store.data.first()[WHISPERS]).orEmpty().filter { it.owner == owner && partner.isWith(it) }

    /**
     * Gives the whisper kept under [whisper]'s id and owner the emotes it lacked, which IRC's copy
     * brings when EventSub's came first. One muted or deleted meanwhile stays away.
     */
    suspend fun addEmotes(whisper: InboxWhisper) = update { list ->
        val kept = list.indexOfFirst { it.id == whisper.id && it.owner == whisper.owner }
        if (kept < 0 || list[kept].emotes != null || whisper.emotes == null) list
        else list.toMutableList().also { it[kept] = it[kept].copy(emotes = whisper.emotes) }
    }

    /**
     * Keeps a whisper the user sent. Without a display name it takes the one the recipient's own
     * whispers had, so a conversation keeps one spelling.
     */
    suspend fun addSent(sent: SentWhisper) = update { list ->
        if (sent.owner !in accounts.value || list.any { it.id == sent.id && it.owner == sent.owner }) return@update list
        val name = sent.displayName
            ?: list.firstOrNull { it.owner == sent.owner && it.login.equals(sent.login, ignoreCase = true) && !it.outgoing }?.displayName
            ?: sent.login
        (listOf(InboxWhisper.from(sent, name)) + list).take(LIMIT)
    }

    suspend fun markRead(id: String) = update { list ->
        val me = owner.value
        list.map { if (it.id == id && it.owner == me) it.copy(read = true) else it }
    }

    suspend fun markAllRead() = update { list ->
        val me = owner.value
        if (list.none { it.owner == me && !it.read }) list
        else list.map { if (it.owner == me) it.copy(read = true) else it }
    }

    /** Reads everything in [conversation] that the active account received. */
    suspend fun markConversationRead(conversation: WhisperConversation) = update { list ->
        val me = owner.value
        val ids = conversation.whispers.mapTo(HashSet()) { it.id }
        val inConversation = { w: InboxWhisper -> w.owner == me && !w.read && w.id in ids }
        if (list.none(inConversation)) list else list.map { if (inConversation(it)) it.copy(read = true) else it }
    }

    /** Deletes the whispers of [conversation]; one that arrived after it was shown stays. */
    suspend fun clearConversation(conversation: WhisperConversation) = update { list ->
        val me = owner.value
        val ids = conversation.whispers.mapTo(HashSet()) { it.id }
        val inConversation = { w: InboxWhisper -> w.owner == me && w.id in ids }
        if (list.none(inConversation)) list else list.filterNot(inConversation)
    }

    /** Empties the active account's inbox; other accounts keep theirs. */
    suspend fun clear() = update { list ->
        val me = owner.value
        if (list.none { it.owner == me }) list else list.filterNot { it.owner == me }
    }

    /** Deletes the whispers of [accounts]. */
    suspend fun forget(accounts: Collection<String>) = update { list ->
        InboxOwners.forget(list, accounts) { it.owner }
    }

    /** See [InboxOwners.adoptOwnerless]. */
    suspend fun adoptOwnerless(accounts: Collection<String>) = update { list ->
        InboxOwners.adoptOwnerless(list, accounts, { it.owner }) { row, id -> row.copy(owner = id) }
    }

    /** Never writes over an inbox it cannot read; see [decodeStored]. */
    private suspend fun update(transform: (List<InboxWhisper>) -> List<InboxWhisper>) {
        store.edit { p ->
            val current = decode(p[WHISPERS]) ?: return@edit
            val next = transform(current)
            if (next !== current) p[WHISPERS] = AppJson.encodeToString(next)
        }
    }

    private companion object {
        val WHISPERS = stringPreferencesKey("inbox_whispers")
        /** Whispers are rare; with both sides kept this is still months' worth. */
        const val LIMIT = 500

        fun decode(raw: String?): List<InboxWhisper>? = decodeStored(raw, emptyList(), "whispers")
    }
}
