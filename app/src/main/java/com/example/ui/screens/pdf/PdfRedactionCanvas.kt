package com.example.ui.screens.pdf

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

fun DrawScope.drawPdfPageRedactions(
    edits: PdfPageRedactions?,
    activeTool: PdfRedactionTool,
    dragStart: Offset?,
    dragCurrent: Offset?,
    activeStrokePoints: List<Pair<Float, Float>>,
    accentColor: Color,
    accentBColor: Color = accentColor
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    edits?.boxes.orEmpty().forEach { box ->
        val l = min(box.left, box.right) * w
        val t = min(box.top, box.bottom) * h
        val bw = max(2f, (max(box.left, box.right) - min(box.left, box.right)) * w)
        val bh = max(2f, (max(box.top, box.bottom) - min(box.top, box.bottom)) * h)
        when (box.tool) {
            PdfRedactionTool.BLACKOUT, PdfRedactionTool.INK_PEN -> {
                drawRect(color = Color.Black, topLeft = Offset(l, t), size = Size(bw, bh))
                drawRect(
                    color = Color.White.copy(alpha = 0.45f),
                    topLeft = Offset(l, t),
                    size = Size(bw, bh),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            PdfRedactionTool.PIXELATE -> {
                drawRect(
                    color = Color(0xFF1E293B).copy(alpha = 0.90f),
                    topLeft = Offset(l, t),
                    size = Size(bw, bh)
                )
                val step = 10.dp.toPx()
                var x = l
                while (x < l + bw) {
                    var y = t
                    while (y < t + bh) {
                        val cw = min(step, l + bw - x)
                        val ch = min(step, t + bh - y)
                        drawRect(
                            color = Color.White.copy(alpha = 0.14f),
                            topLeft = Offset(x, y),
                            size = Size(cw, ch),
                            style = Stroke(width = 0.8.dp.toPx())
                        )
                        y += step
                    }
                    x += step
                }
                drawRect(
                    color = accentColor.copy(alpha = 0.7f),
                    topLeft = Offset(l, t),
                    size = Size(bw, bh),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            PdfRedactionTool.BLUR -> {
                drawRect(
                    color = Color(0xFF334155).copy(alpha = 0.82f),
                    topLeft = Offset(l, t),
                    size = Size(bw, bh)
                )
                drawRect(
                    color = accentBColor.copy(alpha = 0.75f),
                    topLeft = Offset(l, t),
                    size = Size(bw, bh),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }
    }

    fun drawStroke(pts: List<Pair<Float, Float>>, colorArgb: Long, widthNorm: Float) {
        if (pts.size < 2) return
        val path = Path().apply {
            moveTo(pts[0].first * w, pts[0].second * h)
            for (i in 1 until pts.size) {
                lineTo(pts[i].first * w, pts[i].second * h)
            }
        }
        val px = max(4f, widthNorm * min(w, h))
        drawPath(
            path = path,
            color = Color(colorArgb),
            style = Stroke(width = px, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    edits?.strokes.orEmpty().forEach { s ->
        drawStroke(s.points, s.colorArgb, s.widthNorm)
    }
    if (activeStrokePoints.size >= 2) {
        drawStroke(activeStrokePoints, 0xFF111827L, 0.012f)
    }
    val stamps = edits?.textStamps.orEmpty()
    if (stamps.isNotEmpty()) {
        PdfAnnotationRenderer.drawTextStampsOnCanvas(
            canvas = drawContext.canvas.nativeCanvas,
            width = w.toInt(),
            height = h.toInt(),
            stamps = stamps
        )
    }

    if (dragStart != null && dragCurrent != null && activeTool != PdfRedactionTool.INK_PEN) {
        val rect = Rect(
            left = min(dragStart.x, dragCurrent.x),
            top = min(dragStart.y, dragCurrent.y),
            right = max(dragStart.x, dragCurrent.x),
            bottom = max(dragStart.y, dragCurrent.y)
        )
        drawRect(
            color = when (activeTool) {
                PdfRedactionTool.BLACKOUT -> Color.Black.copy(alpha = 0.75f)
                PdfRedactionTool.PIXELATE -> accentColor.copy(alpha = 0.45f)
                PdfRedactionTool.BLUR -> accentBColor.copy(alpha = 0.45f)
                PdfRedactionTool.INK_PEN -> Color.Black
            },
            topLeft = rect.topLeft,
            size = rect.size
        )
        drawRect(
            color = Color.White,
            topLeft = rect.topLeft,
            size = rect.size,
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}
