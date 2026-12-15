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
import me.lesh.chatter.chat.ChatItem
import me.lesh.chatter.chat.MessageBody
import me.lesh.chatter.chat.MessageKind
import me.lesh.chatter.chat.Segment
import me.lesh.chatter.settings.Settings
import me.lesh.chatter.settings.ThemeMode
import me.lesh.chatter.ui.theme.ChatterTheme

/*
 * Links with their site's icon in front, at the start, the middle and the end of a line. The icon
 * must stay on the line of its link.
 */

private fun message(id: Int, vararg segments: Segment) = ChatItem(
    id = "site-icon-$id",
    channel = "channel",
    kind = MessageKind.Chat,
    timestamp = 0L,
    login = "coffeecat",
    displayName = "CoffeeCat",
    color = 0xFF1E90FF.toInt(),
    body = MessageBody.of(segments.toList()),
)

private val link = Segment.Link("https://github.com/example/project/issues/876", "https://github.com/example/project/issues/876")

private val messages = listOf(
    message(1, link),
    message(2, Segment.Text("look at "), link, Segment.Text(" please")),
    message(3, Segment.Text("the fix for this is done now:  "), link),
    message(4, Segment.Text("the fix for this one is done now, see "), Segment.Link("example.com/a", "https://example.com/a")),
    message(5, Segment.Text("two sites "), Segment.Link("example.com", "https://example.com"), Segment.Text(" and "), Segment.Link("example.org/b", "https://example.org/b")),
)

@OptIn(ExperimentalCoilApi::class)
@Composable
private fun SiteIcons(dark: Boolean) {
    ChatterTheme(themeMode = if (dark) ThemeMode.Dark else ThemeMode.Light, dynamicColor = false) {
        val context = LocalContext.current
        val imageLoader = remember { ImageLoader(context) }
        val icons = AsyncImagePreviewHandler { ColorImage(Color(0xFFE8710A).toArgb(), width = 32, height = 32) }
        CompositionLocalProvider(LocalAsyncImagePreviewHandler provides icons) {
            Surface(color = MaterialTheme.colorScheme.background) {
                Column {
                    val style = rememberChatStyle(Settings(siteIcons = true), nicknames = emptyMap())
                    messages.forEach { MessageRow(it, style, imageLoader, onGesture = { _, _ -> }) }
                }
            }
        }
    }
}

@PreviewTest
@Preview(widthDp = 360)
@Composable
fun SiteIconsLight() = SiteIcons(dark = false)

@PreviewTest
@Preview(widthDp = 360)
@Composable
fun SiteIconsDark() = SiteIcons(dark = true)
