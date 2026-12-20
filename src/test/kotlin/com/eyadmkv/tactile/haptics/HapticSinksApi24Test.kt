package com.eyadmkv.tactile.haptics

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The amplitude-control branch on API 24 and 25.
 *
 * `Vibrator.hasAmplitudeControl()` arrived in API 26. The library supports 24, so reading it
 * unguarded threw NoSuchMethodError, which is an Error and escaped every catch in the sink. These
 * tests run at 24, where the guard is the code under test.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [24])
class HapticSinksApi24Test {

    @Test
    fun capabilitiesAreReadableOnApi24() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sink = ViewHapticSink(View(context), context)

        // Reading capabilities must not throw, and amplitude control is not available yet.
        assertFalse(sink.capabilities.hasAmplitudeControl)
    }

    @Test
    fun amplitudeControlIsFalseWithoutAVibrator() {
        assertFalse(ViewHapticSink.hasAmplitudeControl(null))
    }
}
