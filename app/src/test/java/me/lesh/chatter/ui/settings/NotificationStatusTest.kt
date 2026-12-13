package me.lesh.chatter.ui.settings

import me.lesh.chatter.R
import me.lesh.chatter.service.BatteryRestrictions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationStatusTest {
    @Test
    fun onlyActiveRestrictionsReplaceTheSettingsSummary() {
        val restricted = BatteryRestrictions(restricted = true)
        assertNull(NotificationStatus(true, BatteryRestrictions()).warning)
        assertNull(NotificationStatus(true, BatteryRestrictions(optimized = true)).warning)
        assertEquals(R.string.background_restricted_title, NotificationStatus(true, restricted).warning)
        assertEquals(R.string.notifications_off_title, NotificationStatus(false, restricted).warning)
    }
}
