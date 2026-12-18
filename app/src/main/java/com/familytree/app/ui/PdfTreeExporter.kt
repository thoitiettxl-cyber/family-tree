package com.familytree.app.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.familytree.app.R
import com.familytree.app.domain.FamilyGraph
import com.familytree.app.domain.Relation
import com.familytree.app.domain.RelationKind
import com.familytree.app.domain.RelationshipEngine
import com.familytree.app.domain.TreeEdgeKind
import com.familytree.app.domain.TreeLayoutEngine
import com.familytree.app.domain.TreeLayoutResult
import com.familytree.app.domain.TreeNodePosition
import java.io.OutputStream

/** Renders the focus tree into a printable A4-landscape PDF using PdfDocument. The caller owns [out]. */
object PdfTreeExporter {
    private const val PAGE_WIDTH = 842
    private const val PAGE_HEIGHT = 595
    private const val MARGIN = 28f
    private const val HEADER_HEIGHT = 30f

    private const val COLOR_PAPER = 0xFFF6F0E3.toInt()
    private const val COLOR_PINE = 0xFF17635A.toInt()
    private const val COLOR_AMBER = 0xFFF6B85B.toInt()
    private const val COLOR_INK = 0xFF172320.toInt()
    private const val COLOR_MUTED_INK = 0xFF4B5B56.toInt()
    private const val COLOR_TEAL_BORDER = 0xFF9AB8AE.toInt()
    private const val COLOR_NODE_IVORY = 0xFFFFFDF7.toInt()
    private const val COLOR_FOCUS_FILL = 0xFF145C53.toInt()
    private const val COLOR_FOCUS_TEXT = 0xFFFFF4DF.toInt()
    private const val COLOR_PARENT_EDGE = 0xFF5E8F86.toInt()
    private const val COLOR_UNION_EDGE = 0xFFD99A3C.toInt()

    fun writePdf(
        context: Context,
        graph: FamilyGraph,
        perspectiveId: String?,
        focusId: String?,
        upDepth: Int,
        downDepth: Int,
        out: OutputStream,
    ) {
        val document = PdfDocument()
        try {
            val effectiveFocusId = focusId?.takeIf { graph.people.containsKey(it) }
                ?: perspectiveId?.takeIf { graph.people.containsKey(it) }
            val layout = if (graph.people.isEmpty()) {
                TreeLayoutResult.Empty
            } else {
                TreeLayoutEngine.layout(
                    graph = graph,
                    focusId = effectiveFocusId,
                    upDepth = upDepth.coerceIn(0, 99),
                    downDepth = downDepth.coerceIn(0, 99),
                )
            }

            val title = context.getString(R.string.pdf_title)
            val footerText = context.getString(R.string.app_name)
            if (layout.nodes.isEmpty()) {
                val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
                val canvas = page.canvas
                canvas.drawColor(COLOR_PAPER)
                drawHeader(canvas, title, pageLabel = null)
                val bodyPaint = textPaint(12f, color = COLOR_MUTED_INK)
                canvas.drawText(context.getString(R.string.pdf_empty), MARGIN, MARGIN + 52f, bodyPaint)
                drawFooter(canvas, footerText)
                document.finishPage(page)
                document.writeTo(out)
                return
            }

            val contentWidth = (PAGE_WIDTH - 2f * MARGIN).coerceAtLeast(1f)
            val contentHeight = (PAGE_HEIGHT - 2f * MARGIN - HEADER_HEIGHT).coerceAtLeast(1f)
            val scale = (contentWidth / layout.width.coerceAtLeast(1f)).coerceAtMost(1.6f)
            val visibleLayoutHeight = contentHeight / scale

            val rows = layout.nodes.map { it.y }.distinct().sorted()
            val pageRanges = mutableListOf<Pair<Float, Float>>()
            var rangeStart = rows.first()
            var rangeEnd = rows.first() + TreeLayoutEngine.NODE_HEIGHT
            for (row in rows.drop(1)) {
                val rowBottom = row + TreeLayoutEngine.NODE_HEIGHT
                if (rowBottom - rangeStart > visibleLayoutHeight) {
                    pageRanges.add(rangeStart to rangeEnd)
                    rangeStart = row
                }
                rangeEnd = rowBottom
            }
            pageRanges.add(rangeStart to rangeEnd)
            val pageCount = pageRanges.size

            val nodesById = layout.nodes.associateBy { it.personId }
            val nodeStroke = COLOR_TEAL_BORDER
            val focusStroke = COLOR_AMBER
            val parentEdgeColor = COLOR_PARENT_EDGE
            val unionEdgeColor = COLOR_UNION_EDGE
            val nameColor = COLOR_INK
            val metaColor = COLOR_MUTED_INK
            val relationColor = COLOR_MUTED_INK

            for (pageIndex in 0 until pageCount) {
                val page = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create(),
                )
                val canvas = page.canvas
                canvas.drawColor(COLOR_PAPER)

                val pageLabel = if (pageCount > 1) {
                    context.getString(R.string.pdf_page_label, pageIndex + 1, pageCount)
                } else {
                    null
                }
                drawHeader(canvas, title, pageLabel)

                val (yStart, yEnd) = pageRanges[pageIndex]
                val pageNodes = layout.nodes.filter { it.y >= yStart - 0.01f && it.y <= yEnd + 0.01f }
                val pageNodeIds = pageNodes.map { it.personId }.toSet()
                val contentTop = MARGIN + HEADER_HEIGHT

                canvas.save()
                canvas.clipRect(MARGIN, contentTop, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - MARGIN)
                canvas.translate(MARGIN, contentTop - yStart * scale)
                canvas.scale(scale, scale)

                val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                }
                for (edge in layout.edges) {
                    if (edge.fromId !in pageNodeIds || edge.toId !in pageNodeIds) continue
                    val from = nodesById[edge.fromId] ?: continue
                    val to = nodesById[edge.toId] ?: continue
                    if (edge.kind == TreeEdgeKind.UNION) {
                        val y = from.y + TreeLayoutEngine.NODE_HEIGHT * 0.5f
                        val leftX = minOf(from.x, to.x)
                        val rightX = maxOf(from.x, to.x)
                        val startX = leftX + TreeLayoutEngine.NODE_WIDTH
                        if (rightX > startX) {
                            edgePaint.color = unionEdgeColor
                            edgePaint.strokeWidth = 3f
                            canvas.drawLine(startX, y, rightX, y, edgePaint)
                        }
                    } else {
                        val startX = from.x + TreeLayoutEngine.NODE_WIDTH * 0.5f
                        val startY = from.y + TreeLayoutEngine.NODE_HEIGHT
                        val endX = to.x + TreeLayoutEngine.NODE_WIDTH * 0.5f
                        val endY = to.y
                        edgePaint.color = parentEdgeColor
                        edgePaint.strokeWidth = 1.6f
                        val midY = (startY + endY) * 0.5f
                        canvas.drawLine(startX, startY, startX, midY, edgePaint)
                        canvas.drawLine(startX, midY, endX, midY, edgePaint)
                        canvas.drawLine(endX, midY, endX, endY, edgePaint)
                    }
                }

                val rect = RectF()
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = COLOR_NODE_IVORY
                }
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
                val namePaint = textPaint(17f, bold = true, color = nameColor)
                val metaPaint = textPaint(13f, color = metaColor)
                val relationPaint = textPaint(12f, color = relationColor)

                for (node in pageNodes) {
                    drawNode(
                        context = context,
                        canvas = canvas,
                        graph = graph,
                        node = node,
                        perspectiveId = perspectiveId,
                        focusId = effectiveFocusId,
                        rect = rect,
                        fillPaint = fillPaint,
                        strokePaint = strokePaint,
                        nodeStroke = nodeStroke,
                        focusStroke = focusStroke,
                        namePaint = namePaint,
                        metaPaint = metaPaint,
                        relationPaint = relationPaint,
                    )
                }
                canvas.restore()
                drawFooter(canvas, footerText)
                document.finishPage(page)
            }

            document.writeTo(out)
        } finally {
            document.close()
        }
    }

    private fun drawNode(
        context: Context,
        canvas: Canvas,
        graph: FamilyGraph,
        node: TreeNodePosition,
        perspectiveId: String?,
        focusId: String?,
        rect: RectF,
        fillPaint: Paint,
        strokePaint: Paint,
        nodeStroke: Int,
        focusStroke: Int,
        namePaint: Paint,
        metaPaint: Paint,
        relationPaint: Paint,
    ) {
        val person = graph.person(node.personId) ?: return
        val isFocused = node.personId == focusId
        rect.set(node.x, node.y, node.x + TreeLayoutEngine.NODE_WIDTH, node.y + TreeLayoutEngine.NODE_HEIGHT)
        val corner = 14f
        fillPaint.color = if (isFocused) COLOR_FOCUS_FILL else COLOR_NODE_IVORY
        canvas.drawRoundRect(rect, corner, corner, fillPaint)
        strokePaint.color = if (isFocused) focusStroke else nodeStroke
        strokePaint.strokeWidth = if (isFocused) 2.6f else 1.2f
        canvas.drawRoundRect(rect, corner, corner, strokePaint)
        namePaint.color = if (isFocused) COLOR_FOCUS_TEXT else COLOR_INK
        metaPaint.color = if (isFocused) COLOR_FOCUS_TEXT else COLOR_MUTED_INK
        relationPaint.color = if (isFocused) COLOR_FOCUS_TEXT else COLOR_MUTED_INK

        val padding = 12f
        val maxWidth = TreeLayoutEngine.NODE_WIDTH - padding * 2f
        val name = if (person.isPlaceholder) {
            context.getString(R.string.pdf_unknown_person)
        } else {
            person.rawFullName().ifBlank { context.getString(R.string.pdf_unknown_person) }
        }
        val lines = ArrayList<String>(3)
        lines.add(ellipsize(name, namePaint, maxWidth))
        val span = formatYearSpan(context, person)
        if (span.isNotBlank()) lines.add(ellipsize(span, metaPaint, maxWidth))
        if (!perspectiveId.isNullOrBlank() && graph.person(perspectiveId) != null) {
            val relation: Relation? = if (perspectiveId == person.id) {
                Relation(RelationKind.SELF)
            } else {
                RelationshipEngine.relate(graph, perspectiveId, person.id)
            }
            val label = perspectiveRelationLabel(context, relation, person.sex)
            if (label.isNotBlank()) lines.add(ellipsize(label, relationPaint, maxWidth))
        }

        var baseline = node.y + padding + 16f
        for ((index, line) in lines.take(3).withIndex()) {
            val paint = when (index) {
                0 -> namePaint
                1 -> metaPaint
                else -> relationPaint
            }
            canvas.drawText(line, node.x + padding, baseline, paint)
            baseline += 20f
        }
    }

    private fun drawHeader(canvas: Canvas, title: String, pageLabel: String?) {
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = COLOR_PINE
        }
        canvas.drawRoundRect(RectF(MARGIN, MARGIN + 2f, MARGIN + 4f, MARGIN + 22f), 2f, 2f, accentPaint)

        val titlePaint = textPaint(18f, bold = true, color = COLOR_PINE).apply {
            typeface = Typeface.create("serif", Typeface.BOLD)
        }
        canvas.drawText(title, MARGIN + 11f, MARGIN + 18f, titlePaint)
        if (pageLabel != null) {
            val pagePaint = textPaint(10f, color = COLOR_MUTED_INK)
            canvas.drawText(
                pageLabel,
                PAGE_WIDTH - MARGIN - pagePaint.measureText(pageLabel),
                MARGIN + 17f,
                pagePaint,
            )
        }

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = COLOR_AMBER
            strokeWidth = 1.2f
        }
        canvas.drawLine(MARGIN, MARGIN + 25.5f, PAGE_WIDTH - MARGIN, MARGIN + 25.5f, rulePaint)
    }

    private fun drawFooter(canvas: Canvas, footerText: String) {
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = COLOR_AMBER
            strokeWidth = 1f
        }
        val ruleY = PAGE_HEIGHT - MARGIN + 5f
        canvas.drawLine(MARGIN, ruleY, PAGE_WIDTH - MARGIN, ruleY, rulePaint)
        val footerPaint = textPaint(9f, color = COLOR_MUTED_INK)
        canvas.drawText(footerText, MARGIN, PAGE_HEIGHT - 10f, footerPaint)
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        val available = maxWidth - paint.measureText(ellipsis)
        if (available <= 0f) return ""
        val count = paint.breakText(text, true, available, null)
        return text.take(count).trimEnd() + ellipsis
    }

    private fun textPaint(size: Float, bold: Boolean = false, color: Int): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        }
}
