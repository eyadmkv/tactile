package com.eyadmkv.tactile

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.eyadmkv.tactile.motion.TactileMotion
import com.eyadmkv.tactile.motion.LocalTactileMotion

class TactileRubberBandTest {
    @Test
    fun matches_the_closed_form_with_c_0_55() {
        // (1 - 1 / (x * c / d + 1)) * d with x = 100, c = 0.55, d = 1000
        assertEquals(52.133f, iosRubberBand(100f, 1_000f), 0.01f)
    }

    @Test
    fun is_zero_at_zero_and_never_reaches_the_dimension() {
        assertEquals(0f, iosRubberBand(0f, 800f), 0f)
        assertTrue(iosRubberBand(1_000_000f, 800f) < 800f)
    }

    @Test
    fun grows_monotonically_with_diminishing_returns() {
        val a = iosRubberBand(100f, 800f)
        val b = iosRubberBand(200f, 800f)
        val c = iosRubberBand(300f, 800f)
        assertTrue(b > a && c > b)
        assertTrue("slope must shrink", (c - b) < (b - a))
    }

    @Test
    fun inverse_round_trips() {
        for (distance in listOf(1f, 25f, 120f, 600f)) {
            val shown = iosRubberBand(distance, 900f)
            assertEquals(distance, iosRubberBandInverse(shown, 900f), distance * 0.001f)
        }
    }

    @Test
    fun signed_variant_is_odd() {
        assertEquals(-iosRubberBand(40f, 500f), signedRubberBand(-40f, 500f), 0f)
    }
}

class TactileOverscrollEffectTest {
    private val atEdge: (Offset) -> Offset = { Offset.Zero }
    private val scrollsFreely: (Offset) -> Offset = { it }

    @Test
    fun unconsumed_user_scroll_becomes_overscroll_and_is_consumed() {
        val effect = TactileOverscrollEffect()

        val consumed = effect.applyToScroll(Offset(0f, 50f), NestedScrollSource.UserInput, atEdge)

        assertEquals(Offset(0f, 50f), consumed)
        assertTrue(effect.isInProgress)
        assertEquals(50f, effect.pullY, 0f)
    }

    @Test
    fun non_user_scroll_is_not_absorbed() {
        val effect = TactileOverscrollEffect()

        val consumed = effect.applyToScroll(Offset(0f, 50f), NestedScrollSource.SideEffect, atEdge)

        assertEquals(Offset.Zero, consumed)
        assertFalse(effect.isInProgress)
    }

    @Test
    fun opposing_movement_unwinds_before_content_scrolls() {
        val effect = TactileOverscrollEffect()
        effect.applyToScroll(Offset(0f, 50f), NestedScrollSource.UserInput, atEdge)

        val consumed = effect.applyToScroll(Offset(0f, -30f), NestedScrollSource.UserInput, scrollsFreely)

        assertEquals(Offset(0f, -30f), consumed)
        assertEquals(20f, effect.pullY, 0f)
    }

    @Test
    fun opposing_movement_past_zero_hands_the_remainder_to_the_content() {
        val effect = TactileOverscrollEffect()
        effect.applyToScroll(Offset(0f, 50f), NestedScrollSource.UserInput, atEdge)
        var received = Offset.Unspecified

        val consumed = effect.applyToScroll(Offset(0f, -80f), NestedScrollSource.UserInput) {
            received = it
            it
        }

        assertEquals(Offset(0f, -30f), received)
        assertEquals(Offset(0f, -80f), consumed)
        assertFalse(effect.isInProgress)
    }

    @Test
    fun both_axes_are_tracked_independently() {
        val effect = TactileOverscrollEffect()

        effect.applyToScroll(Offset(-20f, 30f), NestedScrollSource.UserInput, atEdge)

        assertEquals(-20f, effect.pullX, 0f)
        assertEquals(30f, effect.pullY, 0f)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TactileOverscrollComposeTest {
    @get:Rule
    val rule = createComposeRule()

    private lateinit var effect: OverscrollEffect

    private fun setContent(reduceMotion: Boolean = false) {
        rule.setContent {
            CompositionLocalProvider(
                LocalTactileMotion provides TactileMotion(reduceMotion = reduceMotion),
            ) {
                effect = rememberTactileOverscrollEffect()
                LazyColumn(
                    modifier = Modifier
                        .height(200.dp)
                        .testTag(Tag),
                    overscrollEffect = effect,
                ) {
                    items(50) { Box(Modifier.fillMaxWidth().height(40.dp)) }
                }
            }
        }
        rule.mainClock.autoAdvance = false
    }

    @Test
    fun the_factory_supplies_the_tactile_effect_to_lazy_containers() {
        var created: OverscrollEffect? = null
        rule.setContent {
            ProvideTactileOverscroll {
                created = rememberOverscrollEffect()
            }
        }

        assertTrue(created is TactileOverscrollEffect)
    }

    @Test
    fun the_factory_is_provided_through_LocalOverscrollFactory() {
        var provided: Any? = null
        rule.setContent {
            ProvideTactileOverscroll { provided = LocalOverscrollFactory.current }
        }

        assertSame(TactileOverscrollFactory, provided)
    }

    @Test
    fun pulling_down_at_the_top_overscrolls_and_springs_back() {
        setContent()
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(0f, 60.dp.toPx()))
        }
        assertTrue(effect.isInProgress)

        rule.onNodeWithTag(Tag).performTouchInput { up() }
        rule.mainClock.advanceTimeBy(4_000)

        assertFalse(effect.isInProgress)
    }

    @Test
    fun reduce_motion_returns_within_the_short_tween() {
        setContent(reduceMotion = true)
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(0f, 60.dp.toPx()))
        }
        assertTrue(effect.isInProgress)

        rule.onNodeWithTag(Tag).performTouchInput { up() }
        rule.mainClock.advanceTimeBy(400)

        assertFalse(effect.isInProgress)
    }

    private companion object {
        const val Tag = "list"
    }
}
