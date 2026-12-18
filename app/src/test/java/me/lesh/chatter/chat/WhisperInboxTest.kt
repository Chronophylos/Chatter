package me.lesh.chatter.chat

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import me.lesh.chatter.testing.MemoryStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A whisper is stored for the account Twitch sent it to, however long it took to get to the store
 * and whatever happened to the accounts on the way.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WhisperInboxTest {
    private val active = MutableStateFlow<String?>("b")
    private val accounts = MutableStateFlow(listOf("a", "b"))

    /** Holds the next write back until [open], like a slow disk. */
    private class HeldStore(private val store: DataStore<Preferences> = MemoryStore()) : DataStore<Preferences> by store {
        private var gate: CompletableDeferred<Unit>? = CompletableDeferred()
        fun open() = gate?.complete(Unit)

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            gate?.let { it.await(); gate = null }
            return store.updateData(transform)
        }
    }

    private fun whisper(id: String, owner: String?) =
        InboxWhisper(id = id, login = "friend", displayName = "Friend", text = "secret", timestamp = 0, owner = owner)

    @Test
    fun aWhisperForTheOtherAccountStaysInItsInbox() = runTest {
        val inbox = WhisperInboxRepository(MemoryStore(), active, accounts, backgroundScope)
        inbox.add(whisper("1", owner = "a"))
        runCurrent()
        assertEquals(emptyList<InboxWhisper>(), inbox.whispers.value)

        active.value = "a"
        runCurrent()
        assertEquals(listOf("1"), inbox.whispers.value.map { it.id })
    }

    @Test
    fun aWhisperWaitingForTheStoreWhileItsAccountIsRemovedIsDropped() = runTest {
        val store = HeldStore()
        val inbox = WhisperInboxRepository(store, active, accounts, backgroundScope)
        launch { inbox.add(whisper("1", owner = "a")) }
        runCurrent()

        accounts.value = listOf("b")
        store.open()
        runCurrent()

        active.value = "a"
        runCurrent()
        assertEquals(emptyList<InboxWhisper>(), inbox.whispers.value)
    }

    /** The notification is built from the inbox, so the whisper must be in it by then. */
    @Test
    fun aWhisperIsAnnouncedOnceItIsKeptAndOnlyOnce() = runTest {
        val inbox = WhisperInboxRepository(MemoryStore(), active, accounts, backgroundScope)
        val announced = mutableListOf<String>()
        backgroundScope.launch { inbox.arrivals.collect { announced += it.id } }
        runCurrent()
        inbox.add(whisper("1", owner = "b"), announce = true)
        assertEquals(listOf("1"), inbox.whispersWith("b", WhisperPartner("friend", null)).map { it.id })

        inbox.add(whisper("1", owner = "b"), announce = true)
        inbox.add(whisper("2", owner = "b"))
        inbox.add(whisper("3", owner = "gone"), announce = true)
        runCurrent()
        assertEquals(listOf("1"), announced)
    }

    @Test
    fun aWhisperGetsTheEmotesItLackedOnce() = runTest {
        val inbox = WhisperInboxRepository(MemoryStore(), active, accounts, backgroundScope)
        inbox.add(whisper("1", owner = "b"))
        inbox.markAllRead()
        inbox.addEmotes(whisper("1", owner = "b").copy(text = "other", emotes = "25:0-4"))
        inbox.addEmotes(whisper("1", owner = "b").copy(emotes = "1902:0-4"))
        runCurrent()
        val kept = inbox.whispers.value.single()
        assertEquals("25:0-4", kept.emotes)
        assertEquals("secret", kept.text)
        assertEquals(true, kept.read)
    }

    @Test
    fun emotesForAWhisperNotKeptAddNothing() = runTest {
        val inbox = WhisperInboxRepository(MemoryStore(), active, accounts, backgroundScope)
        inbox.addEmotes(whisper("1", owner = "b").copy(emotes = "25:0-4"))
        runCurrent()
        assertEquals(emptyList<InboxWhisper>(), inbox.whispers.value)
    }

    @Test
    fun aWhisperWithoutAnAccountIsNotStored() = runTest {
        val inbox = WhisperInboxRepository(MemoryStore(), active, accounts, backgroundScope)
        inbox.add(whisper("1", owner = null))
        accounts.value.forEach { account ->
            active.value = account
            runCurrent()
            assertEquals(emptyList<InboxWhisper>(), inbox.whispers.value)
        }
    }
}
