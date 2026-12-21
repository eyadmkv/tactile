package com.eyadmkv.tactile.render

import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eyadmkv.tactile.ProvideTactileOverscroll
import com.eyadmkv.tactile.TactileSpring
import com.eyadmkv.tactile.haptics.TactileHaptic
import com.eyadmkv.tactile.pressScale
import com.eyadmkv.tactile.rememberTactileDragState
import com.eyadmkv.tactile.rememberTactileSwipeState
import com.eyadmkv.tactile.springOffset
import com.eyadmkv.tactile.tactileClickable
import com.eyadmkv.tactile.tactileDraggable
import com.eyadmkv.tactile.tactileSwipeToDismiss
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders every component in every state on the JVM and writes the frames as PNGs.
 *
 * These are the pictures the README, the docs and the release notes use. They show layout and the
 * shape of the motion. They do not show how it feels, and they say nothing about haptics, which no
 * JVM can produce.
 *
 * Each still is one test with a fixed caption, so the words on the picture cannot drift from what
 * the picture shows. Press states are driven through the interaction source rather than a finger,
 * which makes them repeatable frame for frame.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class ComponentRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    // ----- press scale -----

    @Test
    fun pressScaleResting() {
        show("Press scale", "resting, scale 1.0") {
            PressedCard(Modifier.pressScale(remember { MutableInteractionSource() }, 0.9f))
        }
        capture("press-scale-01-resting")
    }

    @Test
    fun pressScalePressed() {
        var phase by mutableStateOf(0)
        show("Press scale", "held down, scale 0.9") {
            val source = remember { MutableInteractionSource() }
            LaunchedEffect(phase) {
                if (phase == 0) source.emit(PressInteraction.Press(Offset.Zero))
            }
            PressedCard(Modifier.pressScale(source, 0.9f))
        }
        rule.mainClock.advanceTimeBy(400)
        capture("press-scale-02-pressed")
        phase = 1
    }

    @Test
    fun pressScaleReleased() {
        show("Press scale", "released, springing back towards 1.0") {
            val source = remember { MutableInteractionSource() }
            LaunchedEffect(Unit) {
                val press = PressInteraction.Press(Offset.Zero)
                source.emit(press)
                source.emit(PressInteraction.Release(press))
            }
            PressedCard(Modifier.pressScale(source, 0.9f))
        }
        // Press and release land on the same frame, so this is the scale on its way back up.
        rule.mainClock.advanceTimeBy(90)
        capture("press-scale-03-released")
    }

    // ----- tactile clickable -----

    @Test
    fun clickableResting() {
        show("tactileClickable", "resting, an ImpactLight fires on press") {
            PressedCard(Modifier.tactileClickable(onClick = {}, pressScale = 0.9f))
        }
        capture("clickable-01-resting")
    }

    @Test
    fun clickablePressed() {
        show("tactileClickable", "held down, scale 0.9") {
            val source = remember { MutableInteractionSource() }
            LaunchedEffect(Unit) { source.emit(PressInteraction.Press(Offset.Zero)) }
            PressedCard(
                Modifier.tactileClickable(
                    onClick = {},
                    interactionSource = source,
                    pressScale = 0.9f,
                    haptic = TactileHaptic.ImpactLight,
                ),
            )
        }
        rule.mainClock.advanceTimeBy(400)
        capture("clickable-02-pressed")
    }

    @Test
    fun clickableReleased() {
        show("tactileClickable", "released, springing back towards 1.0") {
            val source = remember { MutableInteractionSource() }
            LaunchedEffect(Unit) {
                val press = PressInteraction.Press(Offset.Zero)
                source.emit(press)
                source.emit(PressInteraction.Release(press))
            }
            PressedCard(
                Modifier.tactileClickable(
                    onClick = {},
                    interactionSource = source,
                    pressScale = 0.9f,
                    haptic = TactileHaptic.ImpactLight,
                ),
            )
        }
        rule.mainClock.advanceTimeBy(90)
        capture("clickable-03-released")
    }

    // ----- spring offset, one still per preset -----

    @Test
    fun springSmooth() = springStill("smooth", TactileSpring.Smooth, "Smooth")

    @Test
    fun springSnappy() = springStill("snappy", TactileSpring.Snappy, "Snappy")

    @Test
    fun springBouncy() = springStill("bouncy", TactileSpring.Bouncy, "Bouncy")

    @Test
    fun springSoft() = springStill("soft", TactileSpring.Soft, "Soft")

    @Test
    fun springElastic() = springStill("elastic", TactileSpring.Elastic, "Elastic")

    @Test
    fun springInteractive() = springStill("interactive", TactileSpring.Interactive, "Interactive")

    private fun springStill(key: String, spring: TactileSpring, label: String) {
        val travel = with(rule.density) { 180.dp.roundToPx() }
        var target by mutableStateOf(0)
        show(
            "springOffset",
            "$label · response ${spring.response}s · damping ratio ${spring.dampingRatio} · 140ms into the flight",
        ) {
            LaunchedEffect(Unit) { target = travel }
            SpringTrack(travel = travel, target = target, spring = spring)
        }
        rule.mainClock.advanceTimeBy(140)
        capture("spring-$key-midflight")
    }

    private fun springClip(key: String, spring: TactileSpring, label: String) {
        val travel = with(rule.density) { 180.dp.roundToPx() }
        var target by mutableStateOf(0)
        show("springOffset", "$label · travelling between the anchors and back") {
            SpringTrack(travel = travel, target = target, spring = spring)
        }
        clip("spring-$key", frames = 90) { frame ->
            when (frame) {
                6 -> target = travel
                66 -> target = 0
            }
        }
    }

    /** The track the dot travels on: where it started, where it is going, and the dot itself. */
    @Composable
    private fun SpringTrack(travel: Int, target: Int, spring: TactileSpring) {
        Box(Modifier.fillMaxWidth().height(72.dp), contentAlignment = Alignment.CenterStart) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = 22.dp.toPx()
                val middle = size.height / 2f
                drawLine(
                    color = Ink.copy(alpha = 0.12f),
                    start = Offset(radius, middle),
                    end = Offset(travel + radius, middle),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(Ink.copy(alpha = 0.10f), radius = radius, center = Offset(radius, middle))
                drawCircle(
                    Coral.copy(alpha = 0.16f),
                    radius = radius,
                    center = Offset(travel + radius, middle),
                )
                drawCircle(
                    Ink.copy(alpha = 0.22f),
                    radius = radius,
                    center = Offset(travel + radius, middle),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
            Box(
                Modifier
                    .springOffset(IntOffset(target, 0), spring)
                    .size(44.dp)
                    .background(Coral, CircleShape),
            )
        }
    }

    @Test
    fun springClipSmooth() = springClip("smooth", TactileSpring.Smooth, "Smooth")

    @Test
    fun springClipSnappy() = springClip("snappy", TactileSpring.Snappy, "Snappy")

    @Test
    fun springClipBouncy() = springClip("bouncy", TactileSpring.Bouncy, "Bouncy")

    @Test
    fun springClipSoft() = springClip("soft", TactileSpring.Soft, "Soft")

    @Test
    fun springClipElastic() = springClip("elastic", TactileSpring.Elastic, "Elastic")

    @Test
    fun springClipInteractive() = springClip("interactive", TactileSpring.Interactive, "Interactive")

    // ----- draggable -----

    @Test
    fun draggableResting() {
        draggableContent("resting on the first anchor")
        capture("draggable-01-resting")
    }

    @Test
    fun draggableMidDrag() {
        draggableContent("dragging, 60dp down")
        rule.mainClock.autoAdvance = true
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(0f, 60.dp.toPx()))
        }
        capture("draggable-02-mid-drag")
    }

    @Test
    fun draggablePastAnchor() {
        draggableContent("past the 100dp anchor, one Tick")
        rule.mainClock.autoAdvance = true
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(0f, 60.dp.toPx()))
            moveBy(Offset(0f, 60.dp.toPx()))
        }
        capture("draggable-03-past-anchor")
    }

    @Test
    fun draggableSettled() {
        draggableContent("released, settled on the nearest anchor")
        rule.mainClock.autoAdvance = true
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(0f, 120.dp.toPx()))
            up()
        }
        rule.mainClock.advanceTimeBy(2_000)
        capture("draggable-04-settled")
    }

    private fun draggableContent(state: String) {
        show("tactileDraggable", state) {
            val drag = rememberTactileDragState(listOf(0.dp, 100.dp, 200.dp))
            Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.TopCenter) {
                // The anchors the card snaps to, so the settle has something to settle onto.
                Canvas(Modifier.fillMaxWidth().height(300.dp)) {
                    for (index in 0..2) {
                        val y = (index * 100).dp.toPx()
                        drawLine(
                            color = Ink.copy(alpha = 0.12f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.5.dp.toPx(),
                        )
                        drawLine(
                            color = Coral.copy(alpha = 0.5f),
                            start = Offset(0f, y),
                            end = Offset(16.dp.toPx(), y),
                            strokeWidth = 2.5.dp.toPx(),
                        )
                    }
                }
                Box(
                    Modifier
                        .testTag(Tag)
                        .size(width = 200.dp, height = 72.dp)
                        .tactileDraggable(drag)
                        .background(Ink, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText("Drag me", style = TextStyle(color = Paper, fontSize = 15.sp))
                }
            }
        }
    }

    // ----- swipe to dismiss -----

    @Test
    fun swipeResting() {
        show("tactileSwipeToDismiss", "at rest, threshold 40% of the width") { SwipeRow() }
        capture("swipe-01-resting")
    }

    @Test
    fun swipePastThreshold() {
        show("tactileSwipeToDismiss", "past the threshold, one Tick") { SwipeRow() }
        rule.mainClock.autoAdvance = true
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(120.dp.toPx(), 0f))
        }
        capture("swipe-02-past-threshold")
    }

    @Test
    fun swipeDismissed() {
        show("tactileSwipeToDismiss", "released past the threshold, dismissed") { SwipeRow() }
        rule.mainClock.autoAdvance = true
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(120.dp.toPx(), 0f))
            up()
        }
        rule.mainClock.advanceTimeBy(2_000)
        capture("swipe-03-dismissed")
    }

    // ----- overscroll -----

    @Test
    fun overscrollResting() {
        show("tactileOverscroll", "a lazy list at rest") { OverscrollList() }
        capture("overscroll-01-resting")
    }

    @Test
    fun overscrollPulled() {
        show("tactileOverscroll", "pulled past the top, rubber banded") { OverscrollList() }
        rule.mainClock.autoAdvance = true
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(0f, 90.dp.toPx()))
        }
        capture("overscroll-02-pulled")
    }

    @Test
    fun overscrollReleased() {
        show("tactileOverscroll", "released, springing back") { OverscrollList() }
        rule.mainClock.autoAdvance = true
        rule.onNodeWithTag(Tag).performTouchInput {
            down(center)
            moveBy(Offset(0f, 90.dp.toPx()))
            up()
        }
        rule.mainClock.advanceTimeBy(120)
        capture("overscroll-03-released")
    }

    // ----- clips -----

    @Test
    fun pressClip() {
        show("tactileClickable", "press and release") {
            PressedCard(Modifier.tactileClickable(onClick = {}, pressScale = 0.9f))
        }
        clip("press", frames = 60) { frame ->
            when (frame) {
                6 -> rule.onNodeWithTag(Tag).performTouchInput { down(center) }
                34 -> rule.onNodeWithTag(Tag).performTouchInput { up() }
            }
        }
    }

    @Test
    fun dragClip() {
        draggableContent("drag from the first anchor towards the second")
        clip("drag", frames = 90) { frame ->
            when {
                frame == 6 -> rule.onNodeWithTag(Tag).performTouchInput { down(center) }

                frame in 7..40 -> rule.onNodeWithTag(Tag).performTouchInput {
                    moveBy(Offset(0f, 3.dp.toPx()))
                }

                frame == 42 -> rule.onNodeWithTag(Tag).performTouchInput { up() }
            }
        }
    }

    @Test
    fun swipeClip() {
        show("tactileSwipeToDismiss", "swipe past the threshold and dismiss") { SwipeRow() }
        clip("swipe", frames = 90) { frame ->
            when {
                frame == 6 -> rule.onNodeWithTag(Tag).performTouchInput { down(center) }

                frame in 7..26 -> rule.onNodeWithTag(Tag).performTouchInput {
                    moveBy(Offset(10.dp.toPx(), 0f))
                }

                frame == 28 -> rule.onNodeWithTag(Tag).performTouchInput { up() }
            }
        }
    }

    @Test
    fun overscrollClip() {
        show("tactileOverscroll", "pull past the top and let go") { OverscrollList() }
        clip("overscroll", frames = 90) { frame ->
            when {
                frame == 6 -> rule.onNodeWithTag(Tag).performTouchInput { down(center) }

                frame in 7..30 -> rule.onNodeWithTag(Tag).performTouchInput {
                    moveBy(Offset(0f, 3.dp.toPx()))
                }

                frame == 32 -> rule.onNodeWithTag(Tag).performTouchInput { up() }
            }
        }
    }

    // ----- harness -----

    private fun show(component: String, state: String, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent { Frame(component, state, content) }
        rule.mainClock.advanceTimeBy(32)
    }

    private fun capture(name: String) {
        val path = "$StillsDir/$name.png"
        rule.onRoot().captureRoboImage(filePath = path)
        check(File(path).exists()) { "Roborazzi did not write $name.png" }
    }

    private fun clip(name: String, frames: Int, drive: (Int) -> Unit) {
        val dir = File("$FramesDir/$name")
        dir.mkdirs()
        dir.listFiles()?.forEach { it.delete() }
        rule.mainClock.advanceTimeBy(200)
        for (frame in 0 until frames) {
            drive(frame)
            rule.onRoot().captureRoboImage(filePath = "$FramesDir/$name/frame-%03d.png".format(frame))
            rule.mainClock.advanceTimeBy(16)
        }
        val written = dir.listFiles()?.size ?: 0
        check(written == frames) { "$name wrote $written frames, expected $frames" }
    }

    @Composable
    private fun Frame(component: String, state: String, content: @Composable () -> Unit) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Paper)
                .padding(horizontal = 28.dp, vertical = 32.dp),
        ) {
            BasicText("TACTILE", style = TextStyle(color = Coral, fontSize = 11.sp, letterSpacing = 3.sp))
            Spacer(Modifier.height(10.dp))
            BasicText(
                component,
                style = TextStyle(color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Medium),
            )
            Spacer(Modifier.height(4.dp))
            BasicText(state, style = TextStyle(color = Muted, fontSize = 14.sp))
            Spacer(Modifier.height(28.dp))
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { content() }
            BasicText(
                "github.com/eyadmkv/tactile",
                style = TextStyle(color = Muted, fontSize = 11.sp),
            )
        }
    }

    @Composable
    private fun PressedCard(modifier: Modifier) {
        Box(
            modifier
                .testTag(Tag)
                .size(180.dp)
                .background(Ink, RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center,
        ) {
            BasicText("Press me", style = TextStyle(color = Paper, fontSize = 16.sp))
        }
    }

    @Composable
    private fun SwipeRow() {
        val state = rememberTactileSwipeState()
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            // What the row is covering: the action it reveals as it leaves.
            Box(
                Modifier
                    .size(width = 300.dp, height = 76.dp)
                    .background(Coral, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicText(
                    "Dismiss",
                    Modifier.padding(horizontal = 22.dp),
                    style = TextStyle(color = Paper, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                )
                Box(
                    Modifier
                        .testTag(Tag)
                        .size(width = 300.dp, height = 76.dp)
                        .tactileSwipeToDismiss(state = state, onDismiss = {})
                        .background(Ink, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(
                        Modifier.padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(8.dp).background(Coral, CircleShape))
                        Spacer(Modifier.width(14.dp))
                        BasicText("Swipe to dismiss", style = TextStyle(color = Paper, fontSize = 16.sp))
                    }
                }
            }
        }
    }

    @Composable
    private fun OverscrollList() {
        ProvideTactileOverscroll {
            LazyColumn(
                Modifier.testTag(Tag).fillMaxWidth().height(320.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items((1..6).map { "Row $it" }) { label ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .background(Ink.copy(alpha = 0.06f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        BasicText(
                            label,
                            Modifier.padding(horizontal = 16.dp),
                            style = TextStyle(color = Ink, fontSize = 15.sp),
                        )
                    }
                }
            }
        }
    }

    private companion object {
        const val Tag = "component"
        const val StillsDir = "build/renders/stills"
        const val FramesDir = "build/renders/frames"

        val Ink = Color(0xFF0F1115)
        val Coral = Color(0xFFFF5A4E)
        val Paper = Color(0xFFF4F1EA)
        val Muted = Color(0xFF6B6F76)
    }
}
