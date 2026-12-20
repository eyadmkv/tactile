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
        val vibrator = ViewHapticSink.vibrator(context) ?: return null
        return when (type) {
            TactileHaptic.Success -> compose(vibrator, Primitive.Click to 0.8f, Primitive.Tick to 0.6f)
            TactileHaptic.Warning -> compose(vibrator, Primitive.Thud to 0.7f, Primitive.Tick to 0.5f)
            TactileHaptic.Error -> compose(vibrator, Primitive.Thud to 1.0f, Primitive.Thud to 0.8f)
            else -> null
        }
    }

    private fun compose(vibrator: Vibrator, vararg steps: Pair<Primitive, Float>): VibrationEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val composition = VibrationEffect.startComposition()
        steps.forEachIndexed { index, (primitive, scale) ->
            val delay = if (index == 0) 0 else DELAY_MS
            when (primitive) {
                Primitive.Click -> {
                    if (delay == 0) {
                        composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, scale)
                    } else {
                        composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, scale, delay)
                    }
                }
                Primitive.Tick -> {
                    if (delay == 0) {
                        composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, scale)
                    } else {
                        composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, scale, delay)
                    }
                }
                Primitive.Thud -> {
                    if (delay == 0) {
                        composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, scale)
                    } else {
                        composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, scale, delay)
                    }
                }
            }
        }
        return composition.compose()
    }

    /**
     * The primitives this library composes with, named so the call sites read as what they mean and
     * the constant is chosen in one place.
     */
    private enum class Primitive {
        Click,
        Tick,
        Thud;

        fun id(): Int = when (this) {
            Click -> VibrationEffect.Composition.PRIMITIVE_CLICK
            Tick -> VibrationEffect.Composition.PRIMITIVE_TICK
            Thud -> VibrationEffect.Composition.PRIMITIVE_THUD
        }
    }

    private companion object {
        private const val DELAY_MS = 40
    }
}

/** A sink that never plays anything, used when haptics are disabled or unavailable. */
internal object NoOpHapticSink : HapticSink {
    override val capabilities: HapticCapabilities = HapticCapabilities.Unavailable

    override fun perform(type: TactileHaptic): Boolean = false
}
