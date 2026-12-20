package com.eyadmkv.tactile.haptics

import android.view.View
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalView

/**
 * Resolves the haptics for a modifier node.
 *
 * A node cannot remember a composable, so when nothing provided [LocalTactileHaptics] it builds one
 * on the current view and keeps it until the view changes.
 */
internal class NodeHaptics {
    private var resolved: TactileHaptics? = null
    private var resolvedView: View? = null

    fun current(node: CompositionLocalConsumerModifierNode): TactileHaptics {
        val provided = node.currentValueOf(LocalTactileHaptics)
        if (!provided.isUnprovided) return provided
        val view = node.currentValueOf(LocalView)
        val cached = resolved
        if (cached != null && resolvedView === view) return cached
        resolvedView = view
        return TactileHaptics(
            sink = ViewHapticSink(view, view.context),
            config = node.currentValueOf(LocalTactileHapticsConfig),
        ).also { resolved = it }
    }
}
