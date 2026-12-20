package com.eyadmkv.tactile.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View

/**
 * The default [HapticSink]: Android's action-oriented haptic constants, played through a view.
 *
 * This path needs no `VIBRATE` permission, honours the system touch-feedback setting, and lets the
 * platform substitute a fallback effect when the device does not have the requested one.
 */
internal class ViewHapticSink(
    private val view: View,
    private val context: Context,
) : HapticSink {

    override val capabilities: HapticCapabilities by lazy(LazyThreadSafetyMode.NONE) {
        val vibrator = vibrator(context)
        HapticCapabilities(
            apiLevel = Build.VERSION.SDK_INT,
            hasVibrator = vibrator?.hasVibrator() == true,
            hasAmplitudeControl = vibrator?.hasAmplitudeControl() == true,
            primitivesSupported = primitivesSupported(vibrator),
            eventsUsingFallback = HapticMapping.fallbacks(Build.VERSION.SDK_INT),
        )
    }

    override fun perform(type: TactileHaptic): Boolean {
        val constant = HapticMapping.constantFor(type, Build.VERSION.SDK_INT)
        return try {
            view.performHapticFeedback(constant)
        } catch (exception: RuntimeException) {
            // A detached view or an OEM that rejects the constant must not crash the caller.
            false
        }
    }

    internal companion object {
        internal fun vibrator(context: Context): Vibrator? = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)
            }
        } catch (exception: RuntimeException) {
            null
        }

        internal fun primitivesSupported(vibrator: Vibrator?): Boolean {
            if (vibrator == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
            return try {
                vibrator.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_CLICK,
                    VibrationEffect.Composition.PRIMITIVE_TICK,
                    VibrationEffect.Composition.PRIMITIVE_THUD,
                )
            } catch (exception: RuntimeException) {
                false
            }
        }
    }
}

/**
 * An opt-in [HapticSink] that composes Android's haptic primitives for the events Android has no
 * constant for.
 *
 * It is used only when [TactileHapticsConfig.useCustomEffects] is true. Composing effects needs the
 * `VIBRATE` permission and API 30 or later; when either is missing, or the device does not support
 * the primitives, every event falls back to [ViewHapticSink]. The composed effects are deliberately
 * short: Android's guidance is that long vibrations read as buzzy.
 */
internal class CompositionHapticSink(
    private val view: View,
    private val context: Context,
) : HapticSink {

    private val viewSink = ViewHapticSink(view, context)

    override val capabilities: HapticCapabilities
        get() = viewSink.capabilities

    override fun perform(type: TactileHaptic): Boolean {
        val effect = compositionFor(type)
        if (effect == null) return viewSink.perform(type)
        val vibrator = ViewHapticSink.vibrator(context)
        if (vibrator == null || !vibrator.hasVibrator()) return viewSink.perform(type)
        return try {
            vibrate(vibrator, effect)
            true
        } catch (exception: SecurityException) {
            // No VIBRATE permission. Fall back rather than crash.
            viewSink.perform(type)
        } catch (exception: RuntimeException) {
            viewSink.perform(type)
        }
    }

    private fun vibrate(vibrator: Vibrator, effect: VibrationEffect) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(
                effect,
                VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH),
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect)
        }
    }

    private fun compositionFor(type: TactileHaptic): VibrationEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val vibrator = ViewHapticSink.vibrator(context) ?: return null
        return when (type) {
            TactileHaptic.Success -> compose(vibrator, PRIMITIVE_CLICK to 0.8f, PRIMITIVE_TICK to 0.6f)
            TactileHaptic.Warning -> compose(vibrator, PRIMITIVE_THUD to 0.7f, PRIMITIVE_TICK to 0.5f)
            TactileHaptic.Error -> compose(vibrator, PRIMITIVE_THUD to 1.0f, PRIMITIVE_THUD to 0.8f)
            else -> null
        }
    }

    private fun compose(vibrator: Vibrator, vararg steps: Pair<Int, Float>): VibrationEffect? {
        val ids = steps.map { it.first }.toIntArray()
        val supported = try {
            vibrator.areAllPrimitivesSupported(*ids)
        } catch (exception: RuntimeException) {
            false
        }
        if (!supported) return null
        val composition = VibrationEffect.startComposition()
        steps.forEachIndexed { index, (primitive, scale) ->
            if (index == 0) {
                composition.addPrimitive(primitive, scale)
            } else {
                composition.addPrimitive(primitive, scale, DELAY_MS)
            }
        }
        return composition.compose()
    }

    private companion object {
        private const val DELAY_MS = 40

        private val PRIMITIVE_CLICK = VibrationEffect.Composition.PRIMITIVE_CLICK
        private val PRIMITIVE_TICK = VibrationEffect.Composition.PRIMITIVE_TICK
        private val PRIMITIVE_THUD = VibrationEffect.Composition.PRIMITIVE_THUD
    }
}

/** A sink that never plays anything, used when haptics are disabled or unavailable. */
internal object NoOpHapticSink : HapticSink {
    override val capabilities: HapticCapabilities = HapticCapabilities.Unavailable

    override fun perform(type: TactileHaptic): Boolean = false
}
