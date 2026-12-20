package com.eyadmkv.tactile.demo

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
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
 * Renders the demo screens on the JVM and writes them as PNGs, so a person can look at what the
 * library does without an emulator.
 *
 * The frames come from the real composables and the real library. What they cannot show is touch
 * feel, haptics, or how the motion looks on a device running at 120Hz.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class DemoRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun rendersEveryScreen() {
        rule.waitForIdle()
        capture("01-motion-lab")

        rule.onNodeWithText("Haptics").performClick()
        rule.waitForIdle()
        capture("02-haptics-bench")

        rule.onNodeWithText("Gestures").performClick()
        rule.waitForIdle()
        capture("03-gestures")
    }

    private fun capture(name: String) {
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val out = File("build/renders/$name.png")
        out.parentFile?.mkdirs()
        FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("rendered ${out.absolutePath} ${view.width}x${view.height}")
    }
}
