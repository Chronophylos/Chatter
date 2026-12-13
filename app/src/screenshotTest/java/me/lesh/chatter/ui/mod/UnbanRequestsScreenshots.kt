package me.lesh.chatter.ui.mod

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import me.lesh.chatter.chat.UnbanRequest
import me.lesh.chatter.settings.ThemeMode
import me.lesh.chatter.ui.theme.ChatterTheme

/* The open unban requests: as the broadcaster sees them, with the ban, and with none waiting. */

private const val NOW = 1_700_000_000_000L

private val waiting = listOf(
    UnbanRequest(
        "r1", "42", "northlight", "Northlight", "I am sorry for the spam, it will not happen again.",
        askedAt = NOW - 3 * 3_600_000L, bannedAt = NOW - 2 * 86_400_000L, banReason = "Spam",
    ),
    UnbanRequest("r2", "43", "quietfox", "quietfox", "pls", askedAt = NOW - 5 * 60_000L),
)

@Composable
private fun Requests(dark: Boolean, requests: List<UnbanRequest>, allowed: Boolean = true) {
    ChatterTheme(themeMode = if (dark) ThemeMode.Dark else ThemeMode.Light, dynamicColor = false) {
        UnbanRequestsPage(
            channelName = "Channel", requests = requests, allowed = allowed,
            onAnswer = { _, _, _ -> }, onBack = {}, now = NOW,
        )
    }
}

@PreviewTest @Preview(widthDp = 411, heightDp = 640)
@Composable fun UnbanRequestsLight() = Requests(dark = false, requests = waiting)

@PreviewTest @Preview(widthDp = 411, heightDp = 640, locale = "de")
@Composable fun UnbanRequestsDark() = Requests(dark = true, requests = waiting)

@PreviewTest @Preview(widthDp = 411, heightDp = 500)
@Composable fun UnbanRequestsNone() = Requests(dark = false, requests = emptyList())
