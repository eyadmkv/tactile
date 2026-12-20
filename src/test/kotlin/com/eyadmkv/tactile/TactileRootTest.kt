package com.eyadmkv.tactile

import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.eyadmkv.tactile.haptics.LocalTactileHaptics
import com.eyadmkv.tactile.haptics.TactileHaptics
import com.eyadmkv.tactile.haptics.TactileHapticsConfig
import com.eyadmkv.tactile.motion.LocalTactileMotion
import com.eyadmkv.tactile.motion.TactileMotion
import com.eyadmkv.tactile.motion.animatedSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class TactileRootTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun rootInstallsMotionAndHaptics() {
        var motion: TactileMotion? = null
        var haptics: TactileHaptics? = null
        var spec: FiniteAnimationSpec<Float>? = null

        rule.setContent {
            TactileRoot {
                motion = LocalTactileMotion.current
                haptics = LocalTactileHaptics.current
                spec = TactileSpring.Bouncy.animatedSpec()
            }
        }
        rule.waitForIdle()

        assertFalse(motion!!.reduceMotion)
        assertTrue("haptics must be usable inside the root", haptics!!.config.enabled)
        assertTrue(spec is SpringSpec<*>)
    }

    @Test
    fun theHapticsConfigReachesTheTree() {
        var enabled: Boolean? = null
        rule.setContent {
            TactileRoot(haptics = TactileHapticsConfig(enabled = false)) {
                enabled = LocalTactileHaptics.current.config.enabled
            }
        }
        rule.waitForIdle()

        assertEquals(false, enabled)
    }

    @Test
    fun theSystemSettingTurnsSpringsIntoSnaps() {
        // The system expresses reduce motion as an animator duration scale of zero.
        Settings.Global.putFloat(
            InstrumentationRegistry.getInstrumentation().targetContext.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )

        var spec: FiniteAnimationSpec<Float>? = null
        var reduceMotion: Boolean? = null
        rule.setContent {
            TactileRoot {
                reduceMotion = LocalTactileMotion.current.reduceMotion
                spec = TactileSpring.Bouncy.animatedSpec()
            }
        }
        rule.waitForIdle()

        assertTrue("the system setting must reach the tree", reduceMotion!!)
        assertTrue("with reduce motion a spring must snap, not travel", spec is SnapSpec<*>)
    }

    @Test
    fun anExplicitMotionOverrideWins() {
        var spec: FiniteAnimationSpec<Float>? = null
        rule.setContent {
            TactileRoot(motion = TactileMotion.Reduced) {
                spec = TactileSpring.Bouncy.animatedSpec()
            }
        }
        rule.waitForIdle()

        assertTrue(spec is SnapSpec<*>)
    }

    @Test
    fun theRootHandsOutOneInstanceToTheWholeTree() {
        var outer: TactileHaptics? = null
        var inner: TactileHaptics? = null
        rule.setContent {
            TactileRoot {
                outer = LocalTactileHaptics.current
                inner = LocalTactileHaptics.current
            }
        }
        rule.waitForIdle()

        assertNotNull(outer)
        assertTrue("one instance for the tree, so the config cannot drift", outer === inner)
    }
}
