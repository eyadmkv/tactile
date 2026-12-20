package com.eyadmkv.tactile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.eyadmkv.tactile.haptics.LocalTactileHaptics
import com.eyadmkv.tactile.haptics.LocalTactileHapticsConfig
import com.eyadmkv.tactile.haptics.TactileHapticsConfig
import com.eyadmkv.tactile.haptics.rememberTactileHaptics
import com.eyadmkv.tactile.motion.LocalTactileMotion
import com.eyadmkv.tactile.motion.TactileMotion
import com.eyadmkv.tactile.motion.rememberTactileMotion

/**
 * Sets the motion and haptics policy for everything inside [content].
 *
 * Without it every component still works: haptics resolve on their own view, and motion uses
 * [TactileMotion.Default], which means springs animate even when the user has asked the system for
 * less motion. Wrapping the app in this is what makes the system reduce-motion setting apply, and it
 * gives an app one place to change the policy:
 *
 * ```kotlin
 * setContent {
 *     TactileRoot(
 *         haptics = TactileHapticsConfig(enabled = settings.hapticsEnabled),
 *     ) {
 *         App()
 *     }
 * }
 * ```
 *
 * @param haptics the haptics behaviour for the whole tree. Defaults to haptics on, constants only.
 * @param motion the motion policy. Defaults to the system setting, read through
 * [rememberTactileMotion], so "Remove animations" in the system accessibility settings is honoured.
 * @param content the app.
 */
@Composable
public fun TactileRoot(
    haptics: TactileHapticsConfig = TactileHapticsConfig.Default,
    motion: TactileMotion = rememberTactileMotion(),
    content: @Composable () -> Unit,
) {
    val tactileHaptics = rememberTactileHaptics(haptics)
    CompositionLocalProvider(
        LocalTactileHapticsConfig provides haptics,
        LocalTactileHaptics provides tactileHaptics,
        LocalTactileMotion provides motion,
        content = content,
    )
}
