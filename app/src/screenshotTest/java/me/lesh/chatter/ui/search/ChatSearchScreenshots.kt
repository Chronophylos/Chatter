package me.lesh.chatter.ui.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import coil3.ImageLoader
import com.android.tools.screenshot.PreviewTest
import me.lesh.chatter.badges.Badge
import me.lesh.chatter.chat.ChatItem
import me.lesh.chatter.chat.ChatSearch
import me.lesh.chatter.chat.MessageBody
import me.lesh.chatter.chat.MessageKind
import me.lesh.chatter.chat.QuickFilter
import me.lesh.chatter.chat.SearchHit
import me.lesh.chatter.chat.Segment
import me.lesh.chatter.chat.narrowed
import me.lesh.chatter.chat.searchChat
import me.lesh.chatter.settings.Settings
import me.lesh.chatter.settings.ThemeMode
import me.lesh.chatter.ui.ChatSearchSession
import me.lesh.chatter.ui.SearchedChatter
import me.lesh.chatter.ui.chat.ChannelMark
import me.lesh.chatter.ui.chat.rememberChatStyle
import me.lesh.chatter.ui.theme.ChatterTheme

/* The search of the chat: before anything is typed, with results marked, and the hint over the chat. */

private fun message(id: String, name: String, color: Long, text: String, channel: String = "coffeecat", badge: String? = null) = ChatItem(
    id = id,
    channel = channel,
    kind = MessageKind.Chat,
    timestamp = id.toLong(),
    login = name.lowercase(),
    displayName = name,
    color = color.toInt(),
    text = text,
    body = MessageBody.of(listOf(Segment.Text(text)), listOfNotNull(badge?.let { Badge(url = "", title = it, set = it) })),
)

private val messages = listOf(
    message("1", "Northlight", 0xFFFF7F50, "is the raid tonight?"),
    message("2", "PixelPal", 0xFF2E8B57, "gg that was close", channel = "northlight"),
    message("3", "CoffeeCat", 0xFF1E90FF, "raid at 9, GG everyone"),
    message("4", "ModMarie", 0xFF9370DB, "please keep it friendly", badge = "moderator"),
)

private val channelMarks = mapOf("coffeecat" to ChannelMark(null, "CoffeeCat"), "northlight" to ChannelMark(null, "Northlight"))

@Composable
private fun Search(
    query: String,
    dark: Boolean,
    allChannels: Boolean = false,
    quickFilters: Set<QuickFilter> = emptySet(),
    from: SearchedChatter? = null,
) {
    ChatterTheme(themeMode = if (dark) ThemeMode.Dark else ThemeMode.Light, dynamicColor = false) {
        val context = LocalContext.current
        val imageLoader = remember { ImageLoader(context) }
        val session = ChatSearchSession("coffeecat", key = "preview", query = query, allChannels = allChannels, quickFilters = quickFilters, from = from)
        val search = ChatSearch.parse(query).narrowed(quickFilters, from?.login)
        val hits: List<SearchHit> = searchChat(listOf("coffeecat" to messages), search, emptyMap())
        val style = rememberChatStyle(Settings(), nicknames = emptyMap())
            .copy(searchMarks = search.words, searchMarkBackground = MaterialTheme.colorScheme.tertiaryContainer)
        ChatSearchPage(
            session = session,
            scope = if (allChannels) "All channels" else "CoffeeCat",
            offersAllChannels = true,
            nothingToSearch = search.isEmpty,
            results = SearchResults("preview", hits),
            marks = { item -> if (allChannels) channelMarks[item.channel] else null },
            style = style,
            imageLoader = imageLoader,
            onChange = {},
            onOpen = {},
            onResolveHeld = { _, _ -> },
            onBack = {},
        )
    }
}

@PreviewTest @Preview(widthDp = 400, heightDp = 520)
@Composable fun ChatSearchEmpty() = Search("", dark = false)

@PreviewTest @Preview(widthDp = 400, heightDp = 520)
@Composable fun ChatSearchResults() = Search("gg", dark = false, allChannels = true)

@PreviewTest @Preview(widthDp = 400, heightDp = 520, locale = "de")
@Composable fun ChatSearchFilteredDark() = Search("raid", dark = true, from = SearchedChatter("coffeecat", "CoffeeCat"))

@PreviewTest @Preview(widthDp = 400, heightDp = 520)
@Composable fun ChatSearchChip() = Search("", dark = false, quickFilters = setOf(QuickFilter.Team))

@Composable
private fun Hint(query: String, dark: Boolean) {
    ChatterTheme(themeMode = if (dark) ThemeMode.Dark else ThemeMode.Light, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                SearchHint(words = query, onReturn = {}, onEnd = {})
            }
        }
    }
}

@PreviewTest @Preview(widthDp = 400)
@Composable fun SearchHintShort() = Hint("gg", dark = false)

@PreviewTest @Preview(widthDp = 360, locale = "de")
@Composable fun SearchHintLongDark() = Hint("when does the stream start tonight", dark = true)

@PreviewTest @Preview(widthDp = 360, locale = "de")
@Composable fun SearchHintWithoutWords() = Hint("", dark = false)
