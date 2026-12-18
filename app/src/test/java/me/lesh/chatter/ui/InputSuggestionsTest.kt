package me.lesh.chatter.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import me.lesh.chatter.chat.Bot
import me.lesh.chatter.chat.BotCommands
import me.lesh.chatter.chat.BotListFiles
import me.lesh.chatter.chat.BotLists
import me.lesh.chatter.chat.ChatItem
import me.lesh.chatter.chat.ChatRole
import me.lesh.chatter.chat.SendResult
import me.lesh.chatter.chat.TwitchCommands
import me.lesh.chatter.emotes.Emote
import me.lesh.chatter.emotes.EmoteProvider
import me.lesh.chatter.settings.Settings
import me.lesh.chatter.upload.Picture
import me.lesh.chatter.upload.UploadTarget
import me.lesh.chatter.upload.UploadedPicture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InputSuggestionsTest {
    private val scope = TestScope()
    private val composer = Composer(scope, NoSending).apply { show("room", listOf("room")) }
    private val picture = PictureSender(scope, NoSending) {}
    private val whisper = WhisperDraft().apply { show("me", "friend") }
    private val bots = object : BotLists {
        override suspend fun inChannel(bot: Bot, login: String) = error("No bots enabled")
        override suspend fun everywhere(bot: Bot) = error("No bots enabled")
    }

    private fun suggestions(
        whisperNames: suspend () -> List<String> = { emptyList() },
        emotesFor: (String?) -> List<Emote> = { emptyList() },
        chatters: suspend (String) -> List<String>,
    ) = InputSuggestions(
        scope, composer, picture, whisper, MutableStateFlow(Settings(mentionWithAt = false)),
        botCommands = BotCommands(bots, BotListFiles(File("unused")), scope, botsOn = { emptySet() }),
        twitchCommands = TwitchCommands { "Description" },
        roleIn = { ChatRole.Broadcaster },
        chatters = chatters,
        emotesFor = emotesFor,
        whisperNames = whisperNames,
        emoji = { emptyList() },
        rememberEmote = {},
        worker = StandardTestDispatcher(scope.testScheduler),
    )

    private fun typed(text: String) = TextFieldValue(text, TextRange(text.length))

    @Test fun onlyChatOffersCommandsAndHints() {
        val input = suggestions { emptyList() }
        picture.open(listOf(Picture(File("photo.jpg"), "image/jpeg")), "room", null)
        input.onInputChange(typed("/ban"))
        input.onPictureTextChange(typed("/ban"))
        scope.runCurrent()
        assertTrue(picture.suggestions.isEmpty())
        input.applySuggestion(input.suggestions.filterIsInstance<Suggestion.CommandSuggestion>().first { it.command.name == "ban" })
        scope.runCurrent()
        assertEquals("/ban ", composer.input.text)
        assertEquals("/ban", picture.text.text)
        assertTrue(input.argumentHint != null)
        composer.show("other", listOf("other"))
        input.refresh(reset = true)
        assertNull(input.argumentHint)
        assertTrue(input.suggestions.isEmpty())
    }

    @Test fun applyingANameKeepsAnExplicitAtSignAndTheRestOfTheText() {
        val input = suggestions { listOf("Alice") }
        input.onInputChange(TextFieldValue("Hi @al there", TextRange(6)))
        scope.runCurrent()
        input.applySuggestion(input.suggestions.single())
        assertEquals(typed("Hi @Alice ").selection, composer.input.selection)
        assertEquals("Hi @Alice there", composer.input.text)
    }

    @Test fun lateNamesCannotReplaceSuggestionsForAnotherChannel() {
        val slow = CompletableDeferred<List<String>>()
        val input = suggestions { if (it == "room") slow.await() else listOf("Andy") }
        input.onInputChange(typed("@a"))
        scope.runCurrent()
        composer.show("other", listOf("other"))
        input.onInputChange(typed("@a"))
        scope.runCurrent()
        slow.complete(listOf("Alice"))
        scope.runCurrent()
        assertEquals(listOf(Suggestion.UserSuggestion("Andy")), input.suggestions)
    }

    @Test fun aWhisperOffersItsOwnEmotesAndNamesButNoCommands() {
        val everywhere = Emote("Kappa", "25", "", EmoteProvider.Twitch)
        val inRoom = Emote("KEKW", "k", "", EmoteProvider.SevenTv)
        val input = suggestions(
            whisperNames = { listOf("Kate") },
            emotesFor = { if (it == null) listOf(everywhere) else listOf(everywhere, inRoom) },
        ) { listOf("Karl") }
        input.onWhisperTextChange(typed("/ban"))
        scope.runCurrent()
        assertTrue(whisper.suggestions.isEmpty())

        input.onWhisperTextChange(typed("hi K"))
        scope.runCurrent()
        assertTrue(whisper.suggestions.isEmpty())
        input.onWhisperTextChange(typed("hi Ka"))
        scope.runCurrent()
        assertEquals(listOf(Suggestion.EmoteSuggestion(everywhere), Suggestion.UserSuggestion("Kate")), whisper.suggestions)
        input.applyWhisperSuggestion(whisper.suggestions.first())
        assertEquals("hi Kappa ", whisper.text.text)
        assertEquals("the chat's input stays as it was", "", composer.input.text)
    }

    @Test fun anEmotePickedGoesIntoTheWhisper() {
        val input = suggestions { emptyList() }
        input.onWhisperTextChange(TextFieldValue("hi there", TextRange(2)))
        input.insertIntoWhisper("Kappa")
        assertEquals("hi Kappa there", whisper.text.text)
    }

    private object NoSending : Outbox, PictureOutbox {
        override val account = "me"
        override fun slowSeconds(channel: String) = 0
        override suspend fun send(channel: String, text: String, replyTo: ChatItem?, sendId: String, account: String?) = error("Unexpected send")
        override suspend fun send(channel: String, text: String, account: String?) = error("Unexpected send")
        override suspend fun upload(picture: Picture, target: UploadTarget, onProgress: (Float) -> Unit) = error("Unexpected upload")
        override suspend fun remember(picture: Picture, uploaded: UploadedPicture, target: UploadTarget) = Unit
        override suspend fun report(result: SendResult) = Unit
        override fun discard(picture: Picture) = Unit
    }
}
