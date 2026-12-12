package me.lesh.chatter.settings

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import me.lesh.chatter.badges.BadgeProvider
import me.lesh.chatter.testing.MemoryStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnSevenTvStyleTest {
    private val oldSwitch = booleanPreferencesKey("own_seventv_style_for_others")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val store = MemoryStore()
    private val settings = SettingsRepository(store, scope)

    private suspend fun stored() = StoredSettings.ownSevenTvStyle(store.data.first())

    @After
    fun stop() = scope.cancel()

    @Test
    fun noAccountAgreesOrWasAskedOnAFreshInstall() {
        val style = StoredSettings.ownSevenTvStyle(emptyPreferences())
        assertFalse(style.allows("42"))
        assertFalse(style.asked("42"))
    }

    @Test
    fun theOldDefaultOfOnAgreesToNothing() {
        val style = StoredSettings.ownSevenTvStyle(mutablePreferencesOf(oldSwitch to true))
        assertFalse(style.allows("42"))
        assertFalse("still asked", style.asked("42"))
    }

    @Test
    fun theOldSwitchTurnedOffAnswersForEveryAccount() {
        val style = StoredSettings.ownSevenTvStyle(mutablePreferencesOf(oldSwitch to false))
        assertFalse(style.allows("42"))
        assertTrue("not asked again", style.asked("42"))
        assertTrue("and can still be turned on", style.chosen("42", allow = true).allows("42"))
    }

    @Test
    fun eachAccountChoosesForItself() {
        val stored = mutablePreferencesOf()
        StoredSettings.writeOwnSevenTvStyle(stored, OwnSevenTvStyle().chosen("42", allow = true).chosen("7", allow = false))
        val style = StoredSettings.ownSevenTvStyle(stored)
        assertTrue(style.allows("42"))
        assertFalse(style.allows("7"))
        assertTrue(style.asked("7"))
        assertFalse("a third account is asked itself", style.asked("99"))

        val revoked = style.chosen("42", allow = false)
        assertFalse(revoked.allows("42"))
        assertTrue(revoked.asked("42"))
    }

    @Test
    fun aRemovedAccountTakesItsAnswerAlong() {
        val style = OwnSevenTvStyle().chosen("42", allow = true).chosen("7", allow = false).without(setOf("42"))
        assertEquals(OwnSevenTvStyle(decidedBy = setOf("7")), style)
    }

    @Test
    fun restoringABackupLeavesTheAnswersAlone() {
        val stored = mutablePreferencesOf()
        StoredSettings.writeOwnSevenTvStyle(stored, OwnSevenTvStyle().chosen("7", allow = false))
        StoredSettings.writeAll(stored, Settings())
        val style = StoredSettings.ownSevenTvStyle(stored)
        assertFalse(style.allows("7"))
        assertTrue(style.asked("7"))
        assertFalse("nothing agreed for anybody", style.allows("42"))
    }

    @Test
    fun anAnswerForAnAccountThatIsNoLongerShownIsDropped() = runBlocking {
        settings.chooseOwnSevenTvStyle("42", allow = true, stillFor = { false })
        assertFalse(settings.ownSevenTvStyleAllowed("42"))
        assertFalse(stored().asked("42"))
    }

    @Test
    fun agreeingCountsOnlyWhile7tvBadgesAreOn() = runBlocking {
        settings.chooseOwnSevenTvStyle("42", allow = true)
        assertTrue(settings.ownSevenTvStyleAllowed("42"))
        assertFalse("another account", settings.ownSevenTvStyleAllowed("7"))

        settings.updateBadgeProviders { it - BadgeProvider.SevenTv }
        assertFalse(settings.ownSevenTvStyleAllowed("42"))
    }

    @Test
    fun removingAnAccountForgetsItsAnswer() = runBlocking {
        settings.chooseOwnSevenTvStyle("42", allow = true)
        settings.forgetOwnSevenTvStyle(setOf("42"))
        assertFalse(settings.ownSevenTvStyleAllowed("42"))
        assertFalse("asked again if it comes back", stored().asked("42"))
    }
}
