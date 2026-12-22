package com.bageecha.feature.tips.presentation

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.bageecha.feature.tips.domain.TipId

/**
 * Where each tip target is on screen right now. Buttons report themselves with [coachTarget]; the
 * tip overlay at the app root reads them to cut its spotlight around the right one.
 */
@Stable
class TipHost {
    private val placed = mutableStateMapOf<Any, PlacedTarget>()
    private var nextOrder = 0L

    /** The target's box in the app's root, or null while it is not on screen. */
    fun bounds(id: TipId): Rect? = newest(id)?.bounds

    /** Taps the target for the person, as if they had pressed it. False when it has no action. */
    fun use(id: TipId): Boolean {
        val action = newest(id)?.action ?: return false
        action()
        return true
    }

    internal fun place(key: Any, id: TipId, bounds: Rect, action: (() -> Unit)?) {
        val old = placed[key]
        if (old != null && old.isSame(id, bounds, action)) return
        placed[key] = PlacedTarget(id, bounds, action, old?.order ?: nextOrder++)
    }

    internal fun remove(key: Any) {
        placed.remove(key)
    }

    /** While one screen slides out and the next slides in, the newer copy of a target wins. */
    private fun newest(id: TipId): PlacedTarget? = placed.values
        .filter { it.id == id && it.bounds.width > 0f && it.bounds.height > 0f }
        .maxByOrNull { it.order }
}

private class PlacedTarget(
    val id: TipId,
    val bounds: Rect,
    val action: (() -> Unit)?,
    val order: Long,
) {
    fun isSame(id: TipId, bounds: Rect, action: (() -> Unit)?): Boolean =
        this.id == id && this.bounds == bounds && this.action === action
}

/** The app's tip host; null in previews and snapshot tests, where [coachTarget] does nothing. */
val LocalTipHost = staticCompositionLocalOf<TipHost?> { null }

/**
 * Marks this element as the place tip [id] points at. [onUse] is what tapping it does, so the
 * tip's "Show me" button (or a tap inside the spotlight) can do the same.
 */
fun Modifier.coachTarget(id: TipId, onUse: (() -> Unit)? = null): Modifier = composed {
    val host = LocalTipHost.current ?: return@composed this
    val key = remember { Any() }
    val latest by rememberUpdatedState(onUse)
    val stableUse = remember<() -> Unit> { { latest?.invoke() } }
    val hasAction = onUse != null
    DisposableEffect(host, key) { onDispose { host.remove(key) } }
    onGloballyPositioned { host.place(key, id, it.boundsInRoot(), if (hasAction) stableUse else null) }
}
