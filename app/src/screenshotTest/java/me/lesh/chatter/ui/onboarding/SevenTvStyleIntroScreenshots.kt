package me.lesh.chatter.ui.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import me.lesh.chatter.settings.ThemeMode
import me.lesh.chatter.ui.theme.ChatterTheme

@PreviewTest @Preview(widthDp = 390, heightDp = 800)
@Composable fun SevenTvIntroLight() {
    ChatterTheme(themeMode = ThemeMode.Light, dynamicColor = false) {
        SevenTvStyleIntroScreen(onChoose = {})
    }
}

@PreviewTest @Preview(widthDp = 360, heightDp = 780, locale = "de")
@Composable fun SevenTvIntroGerman() {
    ChatterTheme(themeMode = ThemeMode.Dark, dynamicColor = false) {
        SevenTvStyleIntroScreen(onChoose = {})
    }
}
