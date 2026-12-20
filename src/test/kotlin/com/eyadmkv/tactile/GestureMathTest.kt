package com.eyadmkv.tactile

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.SpringSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RubberBandTest {

    @Test
    fun firstPixelsMoveAlmostOneToOne() {
        // The iOS curve starts at the resistance ratio, 0.55, and decays from there.
        val moved = rubberBand(offset = 1f, dimension = 500f)

        assertTrue(moved in 0.5f..0.6f)
    }

    @Test
    fun travelApproachesTheDimensionAndNeverExceedsIt() {
        val atHugeDrag = rubberBand(offset = 100_000f, dimension = 500f)

        assertTrue(atHugeDrag < 500f)
        assertTrue(atHugeDrag > 490f)
    }

    @Test
    fun resistanceGrowsWithDistance() {
        val near = rubberBand(10f, 500f) / 10f
        val far = rubberBand(300f, 500f) / 300f

        assertTrue(far < near)
    }

    @Test
    fun directionIsPreserved() {
        assertEquals(-rubberBand(50f, 500f), rubberBand(-50f, 500f), 0.001f)
    }

    @Test
    fun aZeroDimensionProducesNoTravel() {
        assertEquals(0f, rubberBand(100f, 0f), 0f)
    }
}

class DragStateTest {

    private val density = Density(2f)

    @Test
    fun startsOnTheFirstAnchor() {
        val state = TactileDragState(listOf(0.dp, 120.dp))

        assertEquals(0, state.currentAnchorIndex)
        assertEquals(0.dp, state.currentAnchor)
    }

    @Test
    fun settlesOnTheNearestAnchorWithoutVelocity() {
        val state = TactileDragState(listOf(0.dp, 120.dp))
        state.density = density
        runBlocking { state.offsetPx.snapTo(with(density) { 100.dp.toPx() }) }

        assertEquals(1, state.anchorFor(0f, density))
    }

    @Test
    fun aFastFlickMovesOneAnchorInItsDirection() {
        val state = TactileDragState(listOf(0.dp, 120.dp, 240.dp))
        state.density = density
        runBlocking { state.offsetPx.snapTo(with(density) { 30.dp.toPx() }) }

        // Without velocity the nearest anchor is still the first.
        assertEquals(0, state.anchorFor(0f, density))
        // A downward flick takes it to the next anchor even though it is further away.
        assertEquals(1, state.anchorFor(2000f, density))
    }

    @Test
    fun aFastFlickAtTheLastAnchorStaysPut() {
        val state = TactileDragState(listOf(0.dp, 120.dp))
        state.currentAnchorIndex = 1
        state.density = density
        runBlocking { state.offsetPx.snapTo(with(density) { 120.dp.toPx() }) }

        assertEquals(1, state.anchorFor(3000f, density))
    }

    @Test
    fun emptyAnchorsAreRejected() {
        var threw = false
        try {
            TactileDragState(emptyList())
        } catch (exception: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }
}

class SpringSpecTypeTest {

    @Test
    fun theGenericSpecDefaultsItsThreshold() {
        val intOffsetSpec = TactileSpring.Snappy.spec<IntOffset>()

        assertTrue(intOffsetSpec is SpringSpec<*>)
        assertEquals(TactileSpring.Snappy.stiffness, intOffsetSpec.stiffness, 0f)
        assertEquals(null, intOffsetSpec.visibilityThreshold)
    }
}
