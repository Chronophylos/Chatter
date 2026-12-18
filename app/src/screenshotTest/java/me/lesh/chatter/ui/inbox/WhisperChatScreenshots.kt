package me.lesh.chatter.ui.inbox

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import coil3.ImageLoader
import com.android.tools.screenshot.PreviewTest
import me.lesh.chatter.chat.InboxWhisper
import me.lesh.chatter.chat.OutgoingWhisper
import me.lesh.chatter.settings.Settings
import me.lesh.chatter.settings.ThemeMode
import me.lesh.chatter.ui.chat.rememberChatStyle
import me.lesh.chatter.ui.theme.ChatterTheme

/*
 * One whisper conversation: bubbles from both sides, each with its time inside, short and long, and
 * whispers of the user's that Twitch has not accepted yet.
 */

private const val MINUTE = 60_000L

/** A fixed time, so the day and the times stay the same from one run to the next. */
private const val NOW = 1_764_000_000_000L

/** Newest first, as the conversation takes them. */
private val CONVERSATION = listOf(
    InboxWhisper("c6", "mila", displayName = "Mila", text = "See you there!", timestamp = NOW - 1 * MINUTE),
    InboxWhisper("c5", "mila", displayName = "Mila", text = "Perfect, thanks", timestamp = NOW - 2 * MINUTE),
    InboxWhisper("c4", "mila", displayName = "Mila", text = "Here it is: we start at 8 pm, and the brackets are up on the website since this morning", timestamp = NOW - 3 * MINUTE, outgoing = true),
    InboxWhisper("c3", "mila", displayName = "Mila", text = "Sure", timestamp = NOW - 4 * MINUTE, outgoing = true),
    InboxWhisper("c2", "mila", displayName = "Mila", text = "Can you send me the link to the tournament again? I lost it", timestamp = NOW - 30 * MINUTE),
    InboxWhisper("c1", "mila", displayName = "Mila", text = "hey", timestamp = NOW - 31 * MINUTE),
)

/** Twitch refused the first and is still to answer about the second. */
private val UNSENT = listOf(
    OutgoingWhisper("u1", "me", "mila", null, "Did you get my invite?", NOW, refusal = "Twitch refused the whisper: The recipient's settings prevent this sender from whispering them. Whispers need a verified phone number on your Twitch account"),
    OutgoingWhisper("u2", "me", "mila", null, "Hello?", NOW),
)

@Composable
private fun Conversation(dark: Boolean, unsent: List<OutgoingWhisper> = emptyList()) {
    ChatterTheme(themeMode = if (dark) ThemeMode.Dark else ThemeMode.Light, dynamicColor = false) {
        val context = LocalContext.current
        WhisperChat(
            name = "Mila",
            ownName = "Lesh",
            nameColor = Color(0xFFFF69B4),
            pictureUrl = null,
            imageLoader = remember { ImageLoader(context) },
            messages = unsent.reversed().map { it.asInboxWhisper() } + CONVERSATION,
            unsent = unsent,
            drawn = emptyMap(),
            style = rememberChatStyle(Settings(), emptyMap()),
            snackbar = remember { SnackbarHostState() },
            jumpTo = null,
            onJumped = {},
            onBack = {},
            onOpenUser = {},
            onDelete = {},
            onRetry = {},
            onDeleteUnsent = {},
            input = {},
        )
    }
}

@PreviewTest @Preview(widthDp = 411, heightDp = 640)
@Composable fun WhisperChatLight() = Conversation(dark = false)

@PreviewTest @Preview(widthDp = 411, heightDp = 640)
@Composable fun WhisperChatDark() = Conversation(dark = true)

@PreviewTest @Preview(widthDp = 411, heightDp = 640)
@Composable fun WhisperChatUnsent() = Conversation(dark = false, unsent = UNSENT)

@PreviewTest @Preview(widthDp = 360, heightDp = 640, locale = "de")
@Composable fun WhisperChatUnsentGerman() = Conversation(dark = true, unsent = UNSENT)
