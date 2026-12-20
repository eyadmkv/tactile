package com.eyadmkv.tactile.haptics

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import androidx.annotation.RequiresApi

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
            hasAmplitudeControl = hasAmplitudeControl(vibrator),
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

        // Vibrator.hasAmplitudeControl() is API 26 and the library supports 24.
        internal fun hasAmplitudeControl(vibrator: Vibrator?): Boolean {
            if (vibrator == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            return try {
                vibrator.hasAmplitudeControl()
            } catch (exception: RuntimeException) {
                false
            }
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

    // The VIBRATE check below and the SecurityException fallback cover the call. Lint cannot see
    // through the composed-effect helper, so it is told here rather than at the call site.
    @SuppressLint("MissingPermission")
    override fun perform(type: TactileHaptic): Boolean {
        val effect = compositionFor(type)
        if (effect == null) return viewSink.perform(type)
        // Composing primitives needs the VIBRATE permission; without it, fall back to the constants.
        val permitted = context.packageManager.checkPermission(
            Manifest.permission.VIBRATE,
            context.packageName,
        ) == PackageManager.PERMISSION_GRANTED
        if (!permitted) return viewSink.perform(type)
        // The composed path is API 30 and later; below that the constants are the only option.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return viewSink.perform(type)
        val vibrator = ViewHapticSink.vibrator(context)
        if (vibrator == null || !vibrator.hasVibrator()) return viewSink.perform(type)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                vibrator.vibrate(
                    effect,
                    VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH),
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect)
            }
            true
        } catch (exception: SecurityException) {
            // No VIBRATE permission. Fall back rather than crash.
            viewSink.perform(type)
        } catch (exception: RuntimeException) {
            viewSink.perform(type)
        }
    }

    private fun compositionFor(type: TactileHaptic): VibrationEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val pattern = HapticPattern.forEvent(type, Build.VERSION.SDK_INT)
        if (!pattern.hasCustomEffect) return null
        return compose(pattern)
    }

    /**
     * Renders [pattern] with Android's primitives: a step's sharpness chooses the primitive, its
     * intensity becomes the primitive's scale, and its duration is the gap before the next step.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    private fun compose(pattern: HapticPattern): VibrationEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val composition = VibrationEffect.startComposition()
        var offsetMillis = 0
        pattern.steps.forEach { step ->
            addPrimitive(
                composition = composition,
                primitive = HapticPrimitives.forSharpness(step.sharpness),
                scale = step.intensity,
                delayMillis = offsetMillis,
            )
            offsetMillis += step.durationMillis
        }
        return composition.compose()
    }

    // Each branch passes the platform constant literally: lint cannot check an Int that arrives
    // through a variable, and a wrong constant here is a silently different feel.
    @RequiresApi(Build.VERSION_CODES.R)
    private fun addPrimitive(
        composition: VibrationEffect.Composition,
        primitive: HapticPrimitives.Primitive,
        scale: Float,
        delayMillis: Int,
    ) {
        when (primitive) {
            HapticPrimitives.Primitive.Click ->
                if (delayMillis == 0) {
                    composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, scale)
                } else {
                    composition.addPrimitive(
                        VibrationEffect.Composition.PRIMITIVE_CLICK,
                        scale,
                        delayMillis,
                    )
                }

            HapticPrimitives.Primitive.Tick ->
                if (delayMillis == 0) {
                    composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, scale)
                } else {
                    composition.addPrimitive(
                        VibrationEffect.Composition.PRIMITIVE_TICK,
                        scale,
                        delayMillis,
                    )
                }

            HapticPrimitives.Primitive.Thud ->
                if (delayMillis == 0) {
                    composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, scale)
                } else {
                    composition.addPrimitive(
                        VibrationEffect.Composition.PRIMITIVE_THUD,
                        scale,
                        delayMillis,
                    )
                }
        }
    }
}

/**
 * The primitives Tactile composes with, and how a step's sharpness chooses one.
 *
 * This lives outside the sink so the choice can be tested on the JVM, where there is no vibrator to
 * play it on.
 */
internal object HapticPrimitives {
    /** The three primitives Tactile composes with. */
    internal enum class Primitive {
        /** Crisp and short: the top of the sharpness range. */
        Click,

        /** In between: audible as a tick rather than a click or a thud. */
        Tick,

        /** Dull and round: the bottom of the sharpness range. */
        Thud,
    }

    /** At or above this sharpness, a step reads as a click. */
    internal const val CLICK_SHARPNESS: Float = 0.75f

    /** At or above this sharpness, and below [CLICK_SHARPNESS], a step reads as a tick. */
    internal const val TICK_SHARPNESS: Float = 0.4f

    /** The primitive a step of [sharpness] is played with. */
    internal fun forSharpness(sharpness: Float): Primitive = when {
        sharpness >= CLICK_SHARPNESS -> Primitive.Click
        sharpness >= TICK_SHARPNESS -> Primitive.Tick
        else -> Primitive.Thud
    }
}

/** A sink that never plays anything, used when haptics are disabled or unavailable. */
internal object NoOpHapticSink : HapticSink {
    override val capabilities: HapticCapabilities = HapticCapabilities.Unavailable

    override fun perform(type: TactileHaptic): Boolean = false
}
