package com.eyadmkv.tactile.haptics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/**
 * How haptics should behave in this part of the composition.
 *
 * @property enabled the global switch. When false, no event is played and [TactileHaptics.perform]
 * returns false without touching the platform. Wire this to an app preference.
 * @property useCustomEffects whether to compose Android's haptic primitives for events that have
 * no constant. Requires the `VIBRATE` permission and API 30 or later; falls back to constants when
 * either is missing. Off by default, because the constants are the path Android recommends.
 */
@Immutable
public data class TactileHapticsConfig(
    public val enabled: Boolean = true,
    public val useCustomEffects: Boolean = false,
) {
    public companion object {
        /** Haptics on, constants only. */
        public val Default: TactileHapticsConfig = TactileHapticsConfig()
    }
}

/**
 * The haptics for this part of the composition.
 *
 * Use [rememberTactileHaptics] to build one, or provide your own through [LocalTactileHaptics],
 * for example to route events through a custom [HapticSink].
 */
public open class TactileHaptics internal constructor(
    private val sink: HapticSink,
    public val config: TactileHapticsConfig,
) {
    /** What this device can do, and which events are running on a fallback. */
    public val capabilities: HapticCapabilities get() = sink.capabilities

    /**
     * Plays [type], unless haptics are disabled in [config].
     *
     * @return true when the platform accepted the request. False means it did not play, either
     * because haptics are disabled, the system touch-feedback setting is off, the view is detached,
     * or the device declined the effect. Callers must never depend on haptics alone to convey
     * anything.
     */
    public open fun perform(type: TactileHaptic): Boolean {
        if (!config.enabled) return false
        return sink.perform(type)
    }

    /** Moving through discrete values. */
    public fun selection(): Boolean = perform(TactileHaptic.Selection)

    /** Crossing a threshold during a drag. */
    public fun tick(): Boolean = perform(TactileHaptic.Tick)

    /** A small, light collision. */
    public fun impactLight(): Boolean = perform(TactileHaptic.ImpactLight)

    /** A moderate collision. */
    public fun impactMedium(): Boolean = perform(TactileHaptic.ImpactMedium)

    /** A heavy collision. */
    public fun impactHeavy(): Boolean = perform(TactileHaptic.ImpactHeavy)

    /** An action succeeded. */
    public fun success(): Boolean = perform(TactileHaptic.Success)

    /** Something needs attention but did not fail. */
    public fun warning(): Boolean = perform(TactileHaptic.Warning)

    /** An action failed. */
    public fun error(): Boolean = perform(TactileHaptic.Error)

    public companion object {
        /** A [TactileHaptics] that does nothing, used as the default outside a provider. */
        public val Disabled: TactileHaptics = TactileHaptics(
            sink = NoOpHapticSink,
            config = TactileHapticsConfig(enabled = false),
        )
    }
}

/**
 * The haptics for this part of the composition.
 *
 * Nothing has to provide it: a component that finds no provider builds one on the current view, so
 * adding the dependency is enough for haptics to play. Provide your own to route events through a
 * custom [HapticSink], to use a different config, or to silence a whole tree with
 * [TactileHaptics.Disabled].
 */
public val LocalTactileHaptics: ProvidableCompositionLocal<TactileHaptics> =
    staticCompositionLocalOf { UnprovidedTactileHaptics }

// A marker, not a value anyone should use. It is what the local holds until something provides it.
internal val UnprovidedTactileHaptics: TactileHaptics =
    TactileHaptics(sink = NoOpHapticSink, config = TactileHapticsConfig.Default)

internal val TactileHaptics.isUnprovided: Boolean get() = this === UnprovidedTactileHaptics

/**
 * The haptics for this part of the composition: whatever was provided, or one bound to this view.
 */
@Composable
internal fun rememberCurrentTactileHaptics(): TactileHaptics {
    val provided = LocalTactileHaptics.current
    return if (provided.isUnprovided) rememberTactileHaptics() else provided
}

/**
 * The config used by [rememberTactileHaptics] when no config is passed. Provide your own at the
 * root of the app to wire haptics to a preference with one value.
 */
public val LocalTactileHapticsConfig: ProvidableCompositionLocal<TactileHapticsConfig> =
    staticCompositionLocalOf { TactileHapticsConfig.Default }

/**
 * Builds a [TactileHaptics] bound to the current view and context.
 *
 * @param config the behaviour for this instance. Defaults to [LocalTactileHapticsConfig].
 */
@Composable
public fun rememberTactileHaptics(
    config: TactileHapticsConfig = LocalTactileHapticsConfig.current,
): TactileHaptics {
    val view = LocalView.current
    val context = LocalContext.current
    return remember(view, context, config) {
        val sink: HapticSink = if (config.useCustomEffects) {
            CompositionHapticSink(view, context)
        } else {
            ViewHapticSink(view, context)
        }
        TactileHaptics(sink = sink, config = config)
    }
}
