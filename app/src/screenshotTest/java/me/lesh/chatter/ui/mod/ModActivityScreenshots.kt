package me.lesh.chatter.ui.mod

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import me.lesh.chatter.chat.ModActivityEntry
import me.lesh.chatter.eventsub.ModAction
import me.lesh.chatter.eventsub.ModTarget
import me.lesh.chatter.settings.ThemeMode
import me.lesh.chatter.ui.theme.ChatterTheme

/* The mod activity page: a session's actions, and before there are any. */

private val northlight = ModTarget("northlight", "Northlight")
private val quietfox = ModTarget("quietfox", "quietfox")

private val session = listOf(
    ModAction.Ban(northlight, "Ban evasion"),
    ModAction.Delete(quietfox, "m1", "you are all so bad at this game, go somewhere else"),
    ModAction.Timeout(quietfox, 600, null),
    ModAction.Mode(ModAction.ChatModeKind.Slow, on = true, value = 30),
    ModAction.Warn(quietfox, "Keep it friendly"),
    ModAction.Role(ModTarget("helper", "Helper"), ModAction.RoleKind.Vip, added = true),
    ModAction.Untimeout(quietfox),
).mapIndexed { i, action -> ModActivityEntry(i.toLong(), 1_700_000_000_000L - i * 90_000L, if (i % 2 == 0) "Moderator" else "Lantern", action) }

@Composable
private fun Activity(dark: Boolean, entries: List<ModActivityEntry>, reportedByTwitch: Boolean = true) {
    ChatterTheme(themeMode = if (dark) ThemeMode.Dark else ThemeMode.Light, dynamicColor = false) {
        ModActivityPage(channelName = "Channel", entries = entries, reportedByTwitch = reportedByTwitch, onBack = {})
    }
}

@PreviewTest @Preview(widthDp = 411, heightDp = 760)
@Composable fun ModActivityLight() = Activity(dark = false, entries = session)

@PreviewTest @Preview(widthDp = 411, heightDp = 760)
@Composable fun ModActivityDark() = Activity(dark = true, entries = session)

@PreviewTest @Preview(widthDp = 411, heightDp = 500)
@Composable fun ModActivityEmpty() = Activity(dark = false, entries = emptyList())

@PreviewTest @Preview(widthDp = 411, heightDp = 500, locale = "de")
@Composable fun ModActivityOldLogin() = Activity(dark = false, entries = emptyList(), reportedByTwitch = false)
