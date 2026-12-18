package me.lesh.chatter.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue

/**
 * The whisper being written in the open conversation, with its suggestions. Every conversation
 * keeps its own draft while the app runs, as a channel's page does, and so does every account.
 */
internal class WhisperDraft {
    var text by mutableStateOf(TextFieldValue(""))
    var suggestions by mutableStateOf<List<Suggestion>>(emptyList())

    /** The account and login of the conversation on screen; null while none is open. */
    private var shown: Pair<String?, String>? = null
    private val others = HashMap<Pair<String?, String>, TextFieldValue>()

    /** Shows the draft for [login] written as [account], or none with a null [login]. */
    fun show(account: String?, login: String?) {
        val next = login?.let { account to it.lowercase() }
        if (next == shown) return
        shown?.let { if (text.text.isBlank()) others.remove(it) else others[it] = text }
        shown = next
        text = next?.let(others::remove) ?: TextFieldValue("")
        suggestions = emptyList()
    }

    /**
     * Puts the draft for [login] away, unless another conversation has taken the screen meanwhile,
     * as one opened from a notification does while this one slides out.
     */
    fun leave(account: String?, login: String) {
        if (shown == account to login.lowercase()) show(account, null)
    }

    /**
     * Takes [typed], which went out to [login] as [account], out of that draft, unless the user has
     * written on since.
     */
    fun sent(account: String?, login: String, typed: TextFieldValue) {
        val key = account to login.lowercase()
        if (key == shown) {
            if (text != typed) return
            text = TextFieldValue("")
            suggestions = emptyList()
        } else if (others[key] == typed) {
            others.remove(key)
        }
    }
}
