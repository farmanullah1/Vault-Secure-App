package com.example.data.personal

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordPayload
import com.example.data.model.PersonalRecordType
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class JournalMonthGroup(
    val monthKey: String,
    val monthLabel: String,
    val records: List<PersonalRecordEntity>
)

object PersonalJournalGrouper {
    private val keyFmt = DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)
    private val labelFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
    private val entryDateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)

    fun extractDistinctMoods(records: List<PersonalRecordEntity>): List<String> {
        return records
            .asSequence()
            .filter { it.recordType == PersonalRecordType.JOURNAL.id }
            .mapNotNull { rec ->
                val raw = rec.subtitleOrHint.ifBlank {
                    runCatching { rec.unsealPayload().mood }.getOrDefault("")
                }.trim()
                raw.takeIf { it.isNotEmpty() }
            }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .sortedBy { it.lowercase(Locale.ROOT) }
            .toList()
    }

    fun groupByMonth(
        records: List<PersonalRecordEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<JournalMonthGroup> {
        return records
            .sortedByDescending { it.updatedAt }
            .groupBy { rec ->
                Instant.ofEpochMilli(rec.updatedAt).atZone(zoneId).toLocalDate().format(keyFmt)
            }
            .entries
            .sortedByDescending { it.key }
            .map { (_, items) ->
                val sampleDate = Instant.ofEpochMilli(items.first().updatedAt).atZone(zoneId).toLocalDate()
                JournalMonthGroup(
                    monthKey = sampleDate.format(keyFmt),
                    monthLabel = sampleDate.format(labelFmt),
                    records = items
                )
            }
    }

    fun formatDate(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate().format(entryDateFmt)
    }
}

internal data class PdfBlockLine(
    val text: String,
    val sizePt: Float,
    val colorInt: Int,
    val bold: Boolean = false,
    val indent: Float = 0f,
    val extraTop: Float = 0f,
    val extraBottom: Float = 3f,
    val ruleBelow: Boolean = false
)

/**
 * Pure-RAM PDF generator for encrypted local exports of Journal entries and Contacts.
 * Uses Android's native [PdfDocument] on devices for full Unicode/Urdu shaping and
 * falls back cleanly to a minimal ISO 32000-1 PDF 1.4 writer if Skia native PDF is
 * unavailable (e.g., headless JVM environments). Never writes temp files to disk.
 */
object PersonalHubPdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2f)

    fun exportJournalPdf(
        records: List<PersonalRecordEntity>,
        title: String = "Private Journal Export",
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ByteArray {
        val journals = records.filter { it.recordType == PersonalRecordType.JOURNAL.id }
        val groups = PersonalJournalGrouper.groupByMonth(journals, zoneId)
        val lines = buildList {
            add(PdfBlockLine(title, 17f, Color.rgb(15, 23, 42), bold = true, extraBottom = 4f))
            add(PdfBlockLine("${journals.size} entries  •  Encrypted local vault export", 10f, Color.rgb(100, 116, 139), extraBottom = 10f, ruleBelow = true))
            if (groups.isEmpty()) {
                add(PdfBlockLine("No journal entries to export.", 10f, Color.rgb(34, 38, 44)))
            } else {
                groups.forEach { group ->
                    add(PdfBlockLine(group.monthLabel, 13f, Color.rgb(16, 120, 96), bold = true, extraTop = 10f, extraBottom = 6f, ruleBelow = true))
                    group.records.forEach { rec ->
                        val payload = runCatching { rec.unsealPayload() }.getOrDefault(PersonalRecordPayload())
                        val dateStr = PersonalJournalGrouper.formatDate(rec.updatedAt, zoneId)
                        val metaLine = buildString {
                            append(dateStr)
                            if (payload.mood.isNotBlank()) append("  •  ").append(payload.mood)
                            if (rec.tagsCsv.isNotBlank() && !rec.tagsCsv.equals(payload.mood, true)) {
                                append("  •  ").append(rec.tagsCsv)
                            }
                        }
                        add(PdfBlockLine(rec.title.take(80), 11.5f, Color.BLACK, bold = true, extraTop = 6f, extraBottom = 2f))
                        add(PdfBlockLine(metaLine.take(96), 9.5f, Color.rgb(90, 98, 108), extraBottom = 4f))
                        if (payload.journalBody.isNotBlank()) {
                            payload.journalBody.split('\n').forEach { para ->
                                add(PdfBlockLine(para, 10f, Color.rgb(34, 38, 44), extraBottom = 3f))
                            }
                        }
                        payload.checklist.forEach { item ->
                            val mark = if (item.isDone) "[x] " else "[ ] "
                            add(PdfBlockLine(mark + item.text, 10f, Color.rgb(34, 38, 44), indent = 10f, extraBottom = 2f))
                        }
                    }
                }
            }
        }
        return renderLinesToPdf(lines)
    }

    fun exportContactsPdf(
        records: List<PersonalRecordEntity>,
        title: String = "Emergency Contacts Export"
    ): ByteArray {
        val contacts = records
            .filter { it.recordType == PersonalRecordType.CONTACT.id }
            .sortedBy { it.title.lowercase(Locale.ROOT) }
        val lines = buildList {
            add(PdfBlockLine(title, 17f, Color.rgb(15, 23, 42), bold = true, extraBottom = 4f))
            add(PdfBlockLine("${contacts.size} contacts  •  Encrypted local vault export", 10f, Color.rgb(100, 116, 139), extraBottom = 10f, ruleBelow = true))
            if (contacts.isEmpty()) {
                add(PdfBlockLine("No emergency contacts to export.", 10f, Color.rgb(34, 38, 44)))
            } else {
                contacts.forEach { rec ->
                    val payload = runCatching { rec.unsealPayload() }.getOrDefault(PersonalRecordPayload())
                    add(PdfBlockLine(rec.title.take(80), 11.5f, Color.BLACK, bold = true, extraTop = 8f, extraBottom = 2f))
                    val subtitle = listOfNotNull(
                        rec.subtitleOrHint.ifBlank { null },
                        payload.organization.ifBlank { null }
                    ).joinToString(" • ")
                    if (subtitle.isNotBlank()) {
                        add(PdfBlockLine(subtitle.take(90), 9.5f, Color.rgb(72, 82, 92), extraBottom = 3f))
                    }
                    if (payload.phones.isNotEmpty()) {
                        add(PdfBlockLine("Phone: ${payload.phones.joinToString(", ")}", 10f, Color.rgb(34, 38, 44), indent = 6f))
                    }
                    if (payload.emails.isNotEmpty()) {
                        add(PdfBlockLine("Email: ${payload.emails.joinToString(", ")}", 10f, Color.rgb(34, 38, 44), indent = 6f))
                    }
                    if (payload.address.isNotBlank()) {
                        add(PdfBlockLine("Address: ${payload.address}", 10f, Color.rgb(34, 38, 44), indent = 6f))
                    }
                    if (payload.notes.isNotBlank()) {
                        add(PdfBlockLine("Notes: ${payload.notes}", 10f, Color.rgb(34, 38, 44), indent = 6f, extraBottom = 6f, ruleBelow = true))
                    } else {
                        add(PdfBlockLine("", 4f, Color.GRAY, extraBottom = 4f, ruleBelow = true))
                    }
                }
            }
        }
        return renderLinesToPdf(lines)
    }

    private fun renderLinesToPdf(lines: List<PdfBlockLine>): ByteArray {
        val nativeBytes = runCatching { renderWithNativePdfDocument(lines) }.getOrNull()
        if (nativeBytes != null && nativeBytes.isNotEmpty()) return nativeBytes
        return renderWithPureVectorPdf(lines)
    }

    private fun renderWithNativePdfDocument(lines: List<PdfBlockLine>): ByteArray {
        val doc = PdfDocument()
        try {
            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas
            var y = MARGIN + 14f
            val rulePaint = Paint().apply { color = Color.rgb(215, 222, 230); strokeWidth = 1f }

            fun newPageIfNeeded(neededHeight: Float) {
                if (y + neededHeight > PAGE_HEIGHT - MARGIN) {
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = MARGIN + 10f
                }
            }

            lines.forEach { block ->
                val paint = makePaint(block.sizePt, block.colorInt, block.bold)
                y += block.extraTop
                if (block.text.isNotEmpty()) {
                    val wrapped = wrapText(block.text, paint, CONTENT_WIDTH - block.indent)
                    wrapped.forEach { row ->
                        val rowHeight = block.sizePt + 4f
                        newPageIfNeeded(rowHeight)
                        canvas.drawText(row, MARGIN + block.indent, y, paint)
                        y += rowHeight
                    }
                }
                if (block.ruleBelow) {
                    y += 2f
                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rulePaint)
                    y += 6f
                }
                y += block.extraBottom
            }
            doc.finishPage(page)
            return ByteArrayOutputStream().use { out ->
                doc.writeTo(out)
                out.toByteArray()
            }
        } finally {
            doc.close()
        }
    }

    internal fun renderWithPureVectorPdf(lines: List<PdfBlockLine>): ByteArray {
        val pages = mutableListOf<MutableList<String>>()
        var currentOps = mutableListOf<String>()
        var y = PAGE_HEIGHT - MARGIN - 16f

        fun startNewPage() {
            if (currentOps.isNotEmpty()) pages.add(currentOps)
            currentOps = mutableListOf()
            y = PAGE_HEIGHT - MARGIN - 16f
        }

        lines.forEach { block ->
            y -= block.extraTop
            if (block.text.isNotEmpty()) {
                val approxCharWidth = block.sizePt * 0.52f
                val maxChars = ((CONTENT_WIDTH - block.indent) / approxCharWidth).toInt().coerceIn(24, 96)
                val wrapped = wrapPlainAscii(escapePdfAscii(block.text), maxChars)
                val rowHeight = block.sizePt + 4f
                wrapped.forEach { row ->
                    if (y - rowHeight < MARGIN) startNewPage()
                    val fontRef = if (block.bold) "/F2" else "/F1"
                    val x = MARGIN + block.indent
                    val yFmt = String.format(Locale.US, "%.1f", y)
                    val xFmt = String.format(Locale.US, "%.1f", x)
                    val szFmt = String.format(Locale.US, "%.1f", block.sizePt)
                    currentOps.add("$fontRef $szFmt Tf 1 0 0 1 $xFmt $yFmt Tm ($row) Tj")
                    y -= rowHeight
                }
            }
            if (block.ruleBelow) {
                if (y - 8f < MARGIN) startNewPage()
                y -= 2f
                val yFmt = String.format(Locale.US, "%.1f", y)
                val xEnd = String.format(Locale.US, "%.1f", PAGE_WIDTH - MARGIN)
                currentOps.add("ET 0.84 0.87 0.90 RG 0.8 w $MARGIN $yFmt m $xEnd $yFmt l S BT")
                y -= 6f
            }
            y -= block.extraBottom
        }
        if (currentOps.isNotEmpty() || pages.isEmpty()) pages.add(currentOps)

        // Object layout: 1=Catalog, 2=Pages, 3=Font F1, 4=Font F2, then pairs of (Page, Content)
        val objects = mutableListOf<String>()
        val pageObjNums = pages.indices.map { idx -> 5 + idx * 2 }
        val kidsList = pageObjNums.joinToString(" ") { "$it 0 R" }
        objects.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        objects.add("2 0 obj\n<< /Type /Pages /Kids [$kidsList] /Count ${pages.size} >>\nendobj\n")
        objects.add("3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n")
        objects.add("4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n")
        pages.forEachIndexed { idx, ops ->
            val pageObjNum = pageObjNums[idx]
            val contentObjNum = pageObjNum + 1
            val streamText = ("BT\n" + ops.joinToString("\n") + "\nET").toByteArray(StandardCharsets.US_ASCII)
            objects.add(
                "$pageObjNum 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH $PAGE_HEIGHT] " +
                    "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents $contentObjNum 0 R >>\nendobj\n"
            )
            objects.add(
                "$contentObjNum 0 obj\n<< /Length ${streamText.size} >>\nstream\n" +
                    String(streamText, StandardCharsets.US_ASCII) + "\nendstream\nendobj\n"
            )
        }

        val out = ByteArrayOutputStream()
        out.write("%PDF-1.4\n".toByteArray(StandardCharsets.US_ASCII))
        val offsets = mutableListOf(0)
        objects.forEach { obj ->
            offsets.add(out.size())
            out.write(obj.toByteArray(StandardCharsets.US_ASCII))
        }
        val xrefPos = out.size()
        out.write("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n".toByteArray(StandardCharsets.US_ASCII))
        for (i in 1..objects.size) {
            out.write(String.format(Locale.US, "%010d 00000 n \n", offsets[i]).toByteArray(StandardCharsets.US_ASCII))
        }
        out.write("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n".toByteArray(StandardCharsets.US_ASCII))
        return out.toByteArray()
    }

    private fun wrapPlainAscii(text: String, maxChars: Int): List<String> {
        val result = mutableListOf<String>()
        text.split('\n').forEach { para ->
            val trimmed = para.trimEnd()
            if (trimmed.isEmpty()) {
                result.add("")
                return@forEach
            }
            var current = StringBuilder()
            trimmed.split(Regex("\\s+")).forEach { word ->
                if (word.length > maxChars) {
                    if (current.isNotEmpty()) { result.add(current.toString()); current = StringBuilder() }
                    var start = 0
                    while (start < word.length) {
                        result.add(word.substring(start, (start + maxChars).coerceAtMost(word.length)))
                        start += maxChars
                    }
                } else {
                    val candidate = if (current.isEmpty()) word else "$current $word"
                    if (candidate.length <= maxChars) {
                        current = StringBuilder(candidate)
                    } else {
                        result.add(current.toString())
                        current = StringBuilder(word)
                    }
                }
            }
            if (current.isNotEmpty()) result.add(current.toString())
        }
        return result
    }

    private fun escapePdfAscii(input: String): String = buildString {
        input.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '(' -> append("\\(")
                ')' -> append("\\)")
                in ' '..'~' -> append(ch)
                else -> append(' ')
            }
        }
    }

    private fun makePaint(sizeSp: Float, color: Int, bold: Boolean): Paint = Paint().apply {
        isAntiAlias = true
        textSize = sizeSp
        this.color = color
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    internal fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        text.split('\n').forEach { paragraph ->
            val trimmed = paragraph.trimEnd()
            if (trimmed.isEmpty()) {
                result.add("")
            } else {
                val words = trimmed.split(Regex("\\s+"))
                var current = StringBuilder()
                words.forEach { word ->
                    val candidate = if (current.isEmpty()) word else "$current $word"
                    val width = runCatching { paint.measureText(candidate) }.getOrDefault(candidate.length * 5.2f)
                    if (width <= maxWidth || current.isEmpty()) {
                        current = StringBuilder(candidate)
                    } else {
                        result.add(current.toString())
                        current = StringBuilder(word)
                    }
                }
                if (current.isNotEmpty()) result.add(current.toString())
            }
        }
        return result
    }
}
