package com.eyadmkv.tactile.demo

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders every screen on the JVM at the width of a phone, in both themes, and writes the frames as
 * PNGs.
 *
 * The frames come from the real composables running the real library. What they cannot show is
 * touch feel, haptics, or how the motion looks on a device running at 120Hz.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-xxhdpi")
class DemoRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun rendersEveryScreenInBothThemes() {
        rule.setContent { TactileDemo() }
        render("screens")
    }

    /**
     * The same screens at the same width, in a window tall enough to hold the whole screen, so a
     * screen that scrolls can be read in one image. The layout at 390dp is unchanged; only the
     * window is taller.
     */
    @Test
    @Config(sdk = [34], qualifiers = "w390dp-h2200dp-xhdpi")
    fun rendersEveryScreenFullHeight() {
        rule.setContent { TactileDemo() }
        render("screens-full")
    }

    /** The same motion lab with the switch thrown, so the difference is a picture and not a claim. */
    @Test
    @Config(sdk = [34], qualifiers = "w390dp-h2200dp-xhdpi")
    fun rendersReducedMotion() {
        rule.setContent { TactileDemo() }
        rule.onNodeWithTag("reduce-motion").performClick()
        rule.waitForIdle()
        capture("screens-full", "7-motion-reduced-dark")
    }

    private fun render(folder: String) {
        val names = listOf("motion-lab", "haptics-bench", "interactions", "combos", "about")
        for (dark in listOf(true, false)) {
            names.forEachIndexed { index, name ->
                rule.onNodeWithTag("nav-$index").performClick()
                rule.waitForIdle()
                capture(folder, "${index + 1}-$name-${if (dark) "dark" else "light"}")
            }
            rule.onNodeWithTag("theme").performClick()
            rule.waitForIdle()
        }
        // The one state a phone without an actuator shows, and the one nobody can test by hand.
        rule.onNodeWithTag("nav-1").performClick()
        rule.onNodeWithTag("preview-no-vibrator").performClick()
        rule.waitForIdle()
        capture(folder, "6-haptics-no-vibrator-dark")
        rule.onNodeWithTag("theme").performClick()
        rule.waitForIdle()
        capture(folder, "6-haptics-no-vibrator-light")
    }

    private fun capture(folder: String, name: String) {
        val activity = rule.activity
        val view = activity.window.decorView
        check(view.width > 0 && view.height > 0) { "the view has no size" }
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val out = File("build/renders/$folder/$name.png")
        out.parentFile?.mkdirs()
        FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("rendered ${out.absolutePath} ${view.width}x${view.height}")
    }
}
