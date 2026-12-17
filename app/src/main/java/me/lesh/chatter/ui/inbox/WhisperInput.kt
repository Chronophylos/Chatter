package me.lesh.chatter.ui.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import kotlinx.coroutines.launch
import me.lesh.chatter.R
import me.lesh.chatter.chat.InboxWhisper
import me.lesh.chatter.chat.SendLimits
import me.lesh.chatter.ui.ChannelEmotePicker
import me.lesh.chatter.ui.MainViewModel
import me.lesh.chatter.ui.chat.InputBar
import me.lesh.chatter.ui.chat.SavedTexts
import me.lesh.chatter.ui.pill.PillTone
import me.lesh.chatter.ui.pill.showPill

/**
 * The chat's input, made for whispering [login]. A whisper belongs to no channel, so the emote
 * picker and the suggestions offer what the other person can see too: Twitch emotes the user has
 * and global 7TV, BTTV and FFZ ones. Names come from every open chat, and there are no commands,
 * pictures, chat modes or sending later. The counter runs to the limit Twitch cuts this person's
 * whispers at; see [SendLimits.whisperMaxLength].
 */
@Composable
internal fun WhisperInput(
    vm: MainViewModel,
    login: String,
    userId: String?,
    name: String,
    /** The conversation so far, newest first. */
    whispers: List<InboxWhisper>,
    imageLoader: ImageLoader,
    background: Color,
    snackbar: SnackbarHostState,
) {
    DisposableEffect(login) {
        vm.showWhisperDraft(login)
        onDispose { vm.leaveWhisperDraft(login) }
    }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val snippets by vm.snippets.collectAsStateWithLifecycle()
    val savedMessages by vm.savedMessages.collectAsStateWithLifecycle()
    val currentWhispers by rememberUpdatedState(whispers)
    // Held from the tap until Twitch answers, so a second tap cannot send it twice.
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val draft = vm.whisperDraft
    InputBar(
        value = draft.text,
        onValueChange = vm.autocomplete::onWhisperTextChange,
        enabled = true,
        replyTo = null,
        suggestions = draft.suggestions,
        imageLoader = imageLoader,
        onSuggestion = vm.autocomplete::applyWhisperSuggestion,
        onCancelReply = null,
        emotePicker = { modifier, settled ->
            ChannelEmotePicker(
                vm, channel = null, modifier, settled,
                onPick = { vm.autocomplete.insertIntoWhisper(it.name) },
                onPickEmoji = { vm.autocomplete.insertIntoWhisper(it.value) },
            )
        },
        onSend = {
            if (!sending) {
                sending = true
                scope.launch {
                    val refused = try {
                        vm.sendWhisper(login, userId)
                    } finally {
                        sending = false
                    }
                    refused?.let { snackbar.showPill(it, PillTone.Error) }
                }
            }
        },
        recentlySent = { currentWhispers.filter { it.outgoing }.map { it.text }.distinct().take(RECENTLY_SENT) },
        onReuseSent = vm::reuseInWhisper,
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
        alwaysCountCharacters = settings.alwaysCountCharacters,
        buildStripe = settings.buildStripe,
        suggestionsOverChat = true,
        // Editing them is on the Saved tab, behind the conversation.
        saved = remember(snippets, savedMessages) {
            SavedTexts(snippets, savedMessages, onEdit = { vm.closeWhisper(); vm.openSaved() })
        },
        maxLength = SendLimits.whisperMaxLength(whispers),
        hint = stringResource(R.string.whisper_reply_title, name),
    )
}

/** As many as the chat's input offers. */
private const val RECENTLY_SENT = 3
