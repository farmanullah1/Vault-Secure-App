package com.example.ui.screens.pdf

enum class PdfRedactionTool {
    BLACKOUT,
    PIXELATE,
    BLUR,
    INK_PEN
}

data class PdfRedactionBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val tool: PdfRedactionTool,
    val strength: Float = 0.9f
)

data class PdfInkStroke(
    val points: List<Pair<Float, Float>>,
    val colorArgb: Long = 0xFF111827L,
    val widthNorm: Float = 0.012f
)

enum class PdfEditKind {
    BOX,
    STROKE,
    TEXT_STAMP
}

data class PdfPageRedactions(
    val boxes: List<PdfRedactionBox> = emptyList(),
    val strokes: List<PdfInkStroke> = emptyList(),
    val undoIsBox: List<Boolean> = emptyList(),
    val textStamps: List<PdfTextStamp> = emptyList(),
    val undoKinds: List<PdfEditKind> = emptyList(),
    val redoKinds: List<PdfEditKind> = emptyList(),
    val redoBoxes: List<PdfRedactionBox> = emptyList(),
    val redoStrokes: List<PdfInkStroke> = emptyList(),
    val redoStamps: List<PdfTextStamp> = emptyList()
) {
    val isEmpty: Boolean get() = boxes.isEmpty() && strokes.isEmpty() && textStamps.isEmpty()
    val canUndo: Boolean get() = effectiveUndoKinds().isNotEmpty() || textStamps.isNotEmpty()
    val canRedo: Boolean get() = redoKinds.isNotEmpty()

    fun addTextStamp(stamp: PdfTextStamp): PdfPageRedactions = copy(
        textStamps = textStamps + stamp,
        undoKinds = effectiveUndoKinds() + PdfEditKind.TEXT_STAMP,
        redoKinds = emptyList(),
        redoBoxes = emptyList(),
        redoStrokes = emptyList(),
        redoStamps = emptyList()
    )

    fun updateTextStamp(index: Int, updated: PdfTextStamp): PdfPageRedactions {
        if (index !in textStamps.indices) return this
        val clamped = PdfAnnotationRenderer.clampStampPosition(updated.xNorm, updated.yNorm)
        val next = textStamps.toMutableList().apply {
            this[index] = updated.copy(
                text = updated.text.trim().take(80),
                xNorm = clamped.first,
                yNorm = clamped.second,
                sizeNorm = updated.sizeNorm.coerceIn(0.016f, 0.08f)
            )
        }
        return copy(textStamps = next)
    }

    fun removeTextStamp(index: Int): PdfPageRedactions {
        if (index !in textStamps.indices) return this
        val removed = textStamps[index]
        val nextStamps = textStamps.toMutableList().apply { removeAt(index) }
        val kinds = effectiveUndoKinds().toMutableList()
        val lastStampKindIdx = kinds.lastIndexOf(PdfEditKind.TEXT_STAMP)
        if (lastStampKindIdx >= 0) kinds.removeAt(lastStampKindIdx)
        return copy(
            textStamps = nextStamps,
            undoKinds = kinds,
            redoKinds = redoKinds + PdfEditKind.TEXT_STAMP,
            redoStamps = redoStamps + removed
        )
    }

    fun moveTextStamp(index: Int, xNorm: Float, yNorm: Float): PdfPageRedactions {
        if (index !in textStamps.indices) return this
        val clamped = PdfAnnotationRenderer.clampStampPosition(xNorm, yNorm)
        val updated = textStamps.toMutableList().apply {
            val cur = this[index]
            this[index] = cur.copy(xNorm = clamped.first, yNorm = clamped.second)
        }
        return copy(textStamps = updated)
    }

    fun addBox(box: PdfRedactionBox): PdfPageRedactions = copy(
        boxes = boxes + box,
        undoIsBox = undoIsBox + true,
        undoKinds = effectiveUndoKinds() + PdfEditKind.BOX,
        redoKinds = emptyList(),
        redoBoxes = emptyList(),
        redoStrokes = emptyList(),
        redoStamps = emptyList()
    )

    fun addStroke(stroke: PdfInkStroke): PdfPageRedactions = copy(
        strokes = strokes + stroke,
        undoIsBox = undoIsBox + false,
        undoKinds = effectiveUndoKinds() + PdfEditKind.STROKE,
        redoKinds = emptyList(),
        redoBoxes = emptyList(),
        redoStrokes = emptyList(),
        redoStamps = emptyList()
    )

    private fun effectiveUndoKinds(): List<PdfEditKind> = if (undoKinds.isNotEmpty()) {
        undoKinds
    } else {
        undoIsBox.map { if (it) PdfEditKind.BOX else PdfEditKind.STROKE }
    }

    fun undoLast(): PdfPageRedactions {
        val kinds = effectiveUndoKinds()
        if (kinds.isEmpty()) {
            return if (textStamps.isNotEmpty()) {
                copy(
                    textStamps = textStamps.dropLast(1),
                    redoKinds = redoKinds + PdfEditKind.TEXT_STAMP,
                    redoStamps = redoStamps + textStamps.last()
                )
            } else this
        }
        val lastKind = kinds.last()
        val nextKinds = kinds.dropLast(1)
        return when (lastKind) {
            PdfEditKind.BOX -> {
                val popped = boxes.lastOrNull()
                copy(
                    boxes = if (popped != null) boxes.dropLast(1) else boxes,
                    undoIsBox = if (undoIsBox.isNotEmpty()) undoIsBox.dropLast(1) else undoIsBox,
                    undoKinds = nextKinds,
                    redoKinds = if (popped != null) redoKinds + PdfEditKind.BOX else redoKinds,
                    redoBoxes = if (popped != null) redoBoxes + popped else redoBoxes
                )
            }
            PdfEditKind.STROKE -> {
                val popped = strokes.lastOrNull()
                copy(
                    strokes = if (popped != null) strokes.dropLast(1) else strokes,
                    undoIsBox = if (undoIsBox.isNotEmpty()) undoIsBox.dropLast(1) else undoIsBox,
                    undoKinds = nextKinds,
                    redoKinds = if (popped != null) redoKinds + PdfEditKind.STROKE else redoKinds,
                    redoStrokes = if (popped != null) redoStrokes + popped else redoStrokes
                )
            }
            PdfEditKind.TEXT_STAMP -> {
                val popped = textStamps.lastOrNull()
                copy(
                    textStamps = if (popped != null) textStamps.dropLast(1) else textStamps,
                    undoKinds = nextKinds,
                    redoKinds = if (popped != null) redoKinds + PdfEditKind.TEXT_STAMP else redoKinds,
                    redoStamps = if (popped != null) redoStamps + popped else redoStamps
                )
            }
        }
    }

    fun redoLast(): PdfPageRedactions {
        val nextKind = redoKinds.lastOrNull() ?: return this
        val remainingKinds = redoKinds.dropLast(1)
        return when (nextKind) {
            PdfEditKind.BOX -> {
                val box = redoBoxes.lastOrNull() ?: return copy(redoKinds = remainingKinds)
                copy(
                    boxes = boxes + box,
                    undoIsBox = undoIsBox + true,
                    undoKinds = effectiveUndoKinds() + PdfEditKind.BOX,
                    redoKinds = remainingKinds,
                    redoBoxes = redoBoxes.dropLast(1)
                )
            }
            PdfEditKind.STROKE -> {
                val stroke = redoStrokes.lastOrNull() ?: return copy(redoKinds = remainingKinds)
                copy(
                    strokes = strokes + stroke,
                    undoIsBox = undoIsBox + false,
                    undoKinds = effectiveUndoKinds() + PdfEditKind.STROKE,
                    redoKinds = remainingKinds,
                    redoStrokes = redoStrokes.dropLast(1)
                )
            }
            PdfEditKind.TEXT_STAMP -> {
                val stamp = redoStamps.lastOrNull() ?: return copy(redoKinds = remainingKinds)
                copy(
                    textStamps = textStamps + stamp,
                    undoKinds = effectiveUndoKinds() + PdfEditKind.TEXT_STAMP,
                    redoKinds = remainingKinds,
                    redoStamps = redoStamps.dropLast(1)
                )
            }
        }
    }

    fun applyTemplate(template: PdfRedactionTemplate): PdfPageRedactions {
        var next = this
        for (box in template.boxes) {
            if (next.boxes.none { it == box }) {
                next = next.addBox(box)
            }
        }
        return next
    }
}

enum class PdfRedactionTemplate(val boxes: List<PdfRedactionBox>) {
    HEADER_MASK(
        listOf(PdfRedactionBox(0.0f, 0.0f, 1.0f, 0.09f, PdfRedactionTool.BLACKOUT))
    ),
    FOOTER_MASK(
        listOf(PdfRedactionBox(0.0f, 0.91f, 1.0f, 1.0f, PdfRedactionTool.BLACKOUT))
    ),
    TOP_RIGHT_STAMP(
        listOf(PdfRedactionBox(0.68f, 0.02f, 0.98f, 0.12f, PdfRedactionTool.BLACKOUT))
    )
}

fun Map<Int, PdfPageRedactions>.applyPageToIndices(
    sourcePageIndex: Int,
    targetIndices: Set<Int>,
    pageCount: Int
): Map<Int, PdfPageRedactions> {
    if (pageCount <= 0 || targetIndices.isEmpty()) return this
    val source = this[sourcePageIndex] ?: return this
    if (source.isEmpty) return this
    val next = toMutableMap()
    for (idx in targetIndices) {
        if (idx !in 0 until pageCount || idx == sourcePageIndex) continue
        next[idx] = PdfPageRedactions(
            boxes = source.boxes.toList(),
            strokes = source.strokes.toList(),
            undoIsBox = source.undoIsBox.toList(),
            textStamps = source.textStamps.toList(),
            undoKinds = source.undoKinds.toList()
        )
    }
    return next
}

fun Map<Int, PdfPageRedactions>.applyTemplateToIndices(
    template: PdfRedactionTemplate,
    targetIndices: Set<Int>,
    pageCount: Int
): Map<Int, PdfPageRedactions> {
    if (pageCount <= 0 || targetIndices.isEmpty()) return this
    val next = toMutableMap()
    for (idx in targetIndices) {
        if (idx !in 0 until pageCount) continue
        val current = next[idx] ?: PdfPageRedactions()
        next[idx] = current.applyTemplate(template)
    }
    return next
}

fun Map<Int, PdfPageRedactions>.applyPageToAllPages(
    sourcePageIndex: Int,
    pageCount: Int
): Map<Int, PdfPageRedactions> = applyPageToIndices(
    sourcePageIndex = sourcePageIndex,
    targetIndices = (0 until pageCount.coerceAtLeast(0)).toSet(),
    pageCount = pageCount
)

fun Map<Int, PdfPageRedactions>.applyTemplateToAllPages(
    template: PdfRedactionTemplate,
    pageCount: Int
): Map<Int, PdfPageRedactions> = applyTemplateToIndices(
    template = template,
    targetIndices = (0 until pageCount.coerceAtLeast(0)).toSet(),
    pageCount = pageCount
)
