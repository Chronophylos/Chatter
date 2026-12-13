package me.lesh.chatter.chat

import me.lesh.chatter.auth.AuthRepository
import me.lesh.chatter.auth.Decrypted
import me.lesh.chatter.eventsub.EventSubEvent
import me.lesh.chatter.net.AppJson
import me.lesh.chatter.net.HelixApi
import me.lesh.chatter.net.HelixList
import me.lesh.chatter.net.HelixUnbanRequest
import me.lesh.chatter.testing.MemoryStore
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnbanRequestsTest {
    private val http = OkHttpClient()
    private val auth = AuthRepository(
        MemoryStore(), http,
        encrypt = { it },
        decrypt = { Decrypted.Plain(it) },
        clearWebSession = {},
    )
    private val requests = UnbanRequests(HelixApi(http) { null }, auth, Rooms())

    private fun asked(id: String, at: Long) =
        EventSubEvent.UnbanRequested("1337", id, "42", "viewer", "Viewer", "I am sorry", at)

    @Test
    fun newRequestsComeLastAndOnlyOnce() {
        requests.onRequested("channel", asked("r1", 1_000L))
        requests.onRequested("channel", asked("r2", 2_000L))
        requests.onRequested("channel", asked("r1", 1_000L))

        assertEquals(listOf("r1", "r2"), requests.pending.value.getValue("channel").map { it.id })
    }

    @Test
    fun anAnsweredRequestLeaves() {
        requests.onRequested("channel", asked("r1", 1_000L))
        requests.onRequested("channel", asked("r2", 2_000L))

        requests.onResolved("channel", "r1")
        assertEquals(listOf("r2"), requests.pending.value.getValue("channel").map { it.id })

        requests.keepOnly(emptySet())
        assertTrue(requests.pending.value.isEmpty())
    }

    @Test
    fun helixListsWhoAskedAndWhat() {
        val json = """
            {"data":[{"id":"r1","broadcaster_id":"1337","broadcaster_login":"channel","broadcaster_name":"Channel",
              "moderator_id":"","moderator_login":"","moderator_name":"","user_id":"42","user_login":"viewer",
              "user_name":"Viewer","text":"I am sorry","status":"pending","created_at":"2026-11-03T19:59:00Z",
              "resolved_at":null,"resolution_text":null}],"pagination":{}}
        """
        val request = AppJson.decodeFromString<HelixList<HelixUnbanRequest>>(json).data.single()
        assertEquals(HelixUnbanRequest("r1", "42", "viewer", "Viewer", "I am sorry", "2026-11-03T19:59:00Z"), request)
    }
}
