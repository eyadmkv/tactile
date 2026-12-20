package com.eyadmkv.tactile.demo

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eyadmkv.tactile.haptics.HapticCapabilities
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.haptics.TactileHaptics
import com.eyadmkv.tactile.haptics.TactileHapticsConfig
import com.eyadmkv.tactile.haptics.rememberTactileHaptics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Reads the haptics capabilities and plays every event on the device the matrix gives us.
 *
 * The fallback set is the part that changes between API levels, and the part a JVM test can only
 * guess at: it depends on the constants the platform actually has. These assertions are written
 * against the API level of the emulator that runs them, so the same test proves the branch on 24
 * and on a current image.
 */
@RunWith(AndroidJUnit4::class)
class HapticsDispatchTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun capabilitiesReportThisApiLevel() {
        val capabilities = capabilities()
        assertEquals(Build.VERSION.SDK_INT, capabilities.apiLevel)
    }

    @Test
    fun segmentTicksAreAFallbackBelowApi34() {
        val capabilities = capabilities()
        val selection = TactileHaptic.Selection in capabilities.eventsUsingFallback
        if (Build.VERSION.SDK_INT >= 34) {
            assertFalse("API ${Build.VERSION.SDK_INT} has segment ticks, so Selection is not a fallback", selection)
        } else {
            assertTrue("API ${Build.VERSION.SDK_INT} has no segment ticks, so Selection is a fallback", selection)
        }
    }

    @Test
    fun confirmAndRejectAreAFallbackBelowApi30() {
        val capabilities = capabilities()
        val success = TactileHaptic.Success in capabilities.eventsUsingFallback
        if (Build.VERSION.SDK_INT >= 30) {
            assertFalse("API ${Build.VERSION.SDK_INT} has CONFIRM", success)
        } else {
            assertTrue("API ${Build.VERSION.SDK_INT} has no CONFIRM", success)
        }
    }

    @Test
    fun warningIsAlwaysAFallback() {
        // Android has no warning constant at any level, so this holds on every image.
        assertTrue(TactileHaptic.Warning in capabilities().eventsUsingFallback)
    }

    @Test
    fun everyEventIsDispatchedWithoutThrowing() {
        lateinit var haptics: TactileHaptics
        rule.setContent { haptics = rememberTactileHaptics() }
        rule.waitForIdle()
        TactileHaptic.entries.forEach { event ->
            // The result depends on the device's actuator and on the system haptics setting.
            // What must hold everywhere is that the call reaches the platform and comes back.
            haptics.perform(event)
        }
    }

    @Test
    fun theSwitchStopsTheDispatch() {
        var disabled: Boolean? = null
        rule.setContent {
            val off = rememberTactileHaptics(TactileHapticsConfig(enabled = false))
            disabled = off.perform(TactileHaptic.ImpactMedium)
        }
        rule.waitForIdle()
        assertEquals(false, disabled)
    }

    private fun capabilities(): HapticCapabilities {
        lateinit var capabilities: HapticCapabilities
        rule.setContent {
            capabilities = rememberTactileHaptics().capabilities
        }
        rule.waitForIdle()
        return capabilities
    }
}
