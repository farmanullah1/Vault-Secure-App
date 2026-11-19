package com.example.ui.player

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

/**
 * Gesture configuration thresholds per Code Pack G1 and Spec v5 §42.3.
 */
data class GestureConfig(
    val edgeIgnoreDp: Float = 24f,
    val deadZoneDp: Float = 24f,
    val axisRatio: Float = 1.5f,
    val doubleTapSeekSec: Int = 10,
    val longPressSpeed: Float = 2f,
    val brightness: Boolean = true,
    val volume: Boolean = true,
    val seek: Boolean = true,
    val zoom: Boolean = true,
    val swipeDownDismiss: Boolean = false
)

sealed interface Swipe {
    data object None : Swipe
    data class Vertical(val leftHalf: Boolean) : Swipe
    data object Horizontal : Swipe
}

class SwipeClassifier(
    private val slopPx: Float,
    private val deadZonePx: Float,
    private val axisRatio: Float = 1.5f
) {
    private var horizontal: Boolean? = null

    fun classify(totalDx: Float, totalDy: Float, startX: Float, widthPx: Float): Swipe {
        if (hypot(totalDx.toDouble(), totalDy.toDouble()).toFloat() < max(slopPx, deadZonePx)) {
            return Swipe.None
        }
        if (horizontal == null) {
            horizontal = when {
                abs(totalDx) > abs(totalDy) * axisRatio -> true
                abs(totalDy) > abs(totalDx) * axisRatio -> false
                else -> return Swipe.None
            }
        }
        return if (horizontal == true) Swipe.Horizontal else Swipe.Vertical(startX < widthPx / 2f)
    }

    fun reset() {
        horizontal = null
    }
}

interface GestureCallbacks {
    fun onTap()
    fun onDoubleTap(zone: Int) // zone 0 left (-10s), 1 center (aspect ratio), 2 right (+10s)
    fun onLongPressStart()
    fun onLongPressEnd()
    fun onSeekDrag(dxPx: Float, widthPx: Float)
    fun onBrightnessDrag(dyPx: Float, heightPx: Float)
    fun onVolumeDrag(dyPx: Float, heightPx: Float)
    fun onPinch(zoom: Float, pan: Offset)
    fun onGestureEnd()
    fun onDismissDrag(totalDyPx: Float) {}
    fun onDismissEnd() {}
}

@Composable
fun GestureLayer(
    cfg: GestureConfig,
    enabled: Boolean,
    cb: GestureCallbacks,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    var longPressing by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .pointerInput(enabled, cfg) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onTap = { cb.onTap() },
                    onDoubleTap = { offset ->
                        cb.onDoubleTap(
                            when {
                                offset.x < size.width / 3f -> 0
                                offset.x > size.width * 2f / 3f -> 2
                                else -> 1
                            }
                        )
                    },
                    onLongPress = {
                        longPressing = true
                        cb.onLongPressStart()
                    },
                    onPress = {
                        tryAwaitRelease()
                        if (longPressing) {
                            longPressing = false
                            cb.onLongPressEnd()
                        }
                    }
                )
            }
            .pointerInput(enabled, cfg) {
                if (!enabled) return@pointerInput
                val edge = cfg.edgeIgnoreDp.dp.toPx()
                val dead = cfg.deadZoneDp.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.position.x < edge || down.position.x > size.width - edge) {
                        return@awaitEachGesture // system back-gesture zone ignored
                    }
                    val cls = SwipeClassifier(viewConfiguration.touchSlop, dead, cfg.axisRatio)
                    var total = Offset.Zero
                    var dismissActive = false
                    while (true) {
                        val ev = awaitPointerEvent()
                        val pressed = ev.changes.count { it.pressed }
                        if (pressed == 0) break
                        if (pressed >= 2 && cfg.zoom) {
                            cb.onPinch(ev.calculateZoom(), ev.calculatePan())
                            ev.changes.forEach { it.consume() }
                            continue
                        }
                        val c = ev.changes.firstOrNull() ?: break
                        val d = c.positionChange()
                        total += d
                        if (dismissActive) {
                            cb.onDismissDrag(total.y.coerceAtLeast(0f))
                            c.consume()
                            continue
                        }
                        when (val s = cls.classify(total.x, total.y, down.position.x, size.width.toFloat())) {
                            Swipe.None -> {}
                            Swipe.Horizontal -> {
                                if (cfg.seek) {
                                    cb.onSeekDrag(d.x, size.width.toFloat())
                                    c.consume()
                                }
                            }
                            is Swipe.Vertical -> {
                                val inCenterBand = down.position.x in (size.width * 0.30f)..(size.width * 0.70f)
                                if (cfg.swipeDownDismiss && inCenterBand && total.y > 0f) {
                                    dismissActive = true
                                    cb.onDismissDrag(total.y.coerceAtLeast(0f))
                                    c.consume()
                                } else if (s.leftHalf && cfg.brightness) {
                                    cb.onBrightnessDrag(d.y, size.height.toFloat())
                                    c.consume()
                                } else if (!s.leftHalf && cfg.volume) {
                                    cb.onVolumeDrag(d.y, size.height.toFloat())
                                    c.consume()
                                }
                            }
                        }
                    }
                    if (dismissActive) {
                        cb.onDismissEnd()
                    }
                    cb.onGestureEnd()
                }
            },
        content = content
    )
}
