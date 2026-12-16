package me.lesh.chatter.ui.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import coil3.ColorImage
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.android.tools.screenshot.PreviewTest
import me.lesh.chatter.badges.Badge
import me.lesh.chatter.chat.ChatItem
import me.lesh.chatter.chat.MessageBody
import me.lesh.chatter.chat.MessageKind
import me.lesh.chatter.chat.Segment
import me.lesh.chatter.emotes.Emote
import me.lesh.chatter.emotes.EmoteProvider
import me.lesh.chatter.settings.LineSpacing
import me.lesh.chatter.settings.Settings
import me.lesh.chatter.settings.ThemeMode
import me.lesh.chatter.ui.theme.ChatterTheme

/*
 * Messages of several lines with an emote in one of them. Only the emote's line may grow; the
 * other lines keep the line spacing, the same as in the message without an emote. The badges have
 * spaces in their titles and must still sit as close together as in any message.
 */

private val badges = listOf(
    Badge("https://example.com/moderator", "Moderator"),
    Badge("https://example.com/subscriber", "1-Year Subscriber"),
    Badge("https://example.com/partner", "Verified Partner Badge"),
)

private fun message(id: Int, vararg segments: Segment) = ChatItem(
    id = "emote-lines-$id",
    channel = "channel",
    kind = MessageKind.Chat,
    timestamp = 0L,
    login = "coffeecat",
    displayName = "CoffeeCat",
    color = 0xFF1E90FF.toInt(),
    body = MessageBody.of(segments.toList(), badges),
)

private val emote = Segment.EmoteSeg(Emote("Kappa", "25", "https://example.com/kappa", EmoteProvider.Twitch))

private const val LONG_TEXT = "this message is long enough to wrap onto a few lines, so the space between them shows"

private val messages = listOf(
    message(1, Segment.Text(LONG_TEXT)),
    message(2, Segment.Text("$LONG_TEXT "), emote),
    message(3, emote, Segment.Text(" $LONG_TEXT")),
    message(4, Segment.Text("$LONG_TEXT "), emote, Segment.Text(" $LONG_TEXT")),
)

@OptIn(ExperimentalCoilApi::class)
@Composable
private fun EmoteLines(lineSpacing: LineSpacing) {
    ChatterTheme(themeMode = ThemeMode.Dark, dynamicColor = false) {
        val context = LocalContext.current
        val imageLoader = remember { ImageLoader(context) }
        val pictures = AsyncImagePreviewHandler { ColorImage(Color(0xFFE8710A).toArgb(), width = 28, height = 28) }
        CompositionLocalProvider(LocalAsyncImagePreviewHandler provides pictures) {
            Surface(color = MaterialTheme.colorScheme.background) {
                Column {
                    val style = rememberChatStyle(Settings(lineSpacing = lineSpacing), nicknames = emptyMap())
                    messages.forEach { MessageRow(it, style, imageLoader, onGesture = { _, _ -> }) }
                }
            }
        }
    }
}

@PreviewTest
@Preview(widthDp = 360)
@Composable
fun EmoteLinesCompact() = EmoteLines(LineSpacing.Compact)

@PreviewTest
@Preview(widthDp = 360)
@Composable
fun EmoteLinesNormal() = EmoteLines(LineSpacing.Normal)
