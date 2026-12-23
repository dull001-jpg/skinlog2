package com.skinlog.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Scores 0..5 over time, oldest on the left. Gaps (null) are not joined. */
@Composable
fun LineChart(values: List<Float?>, color: Color, description: String) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(110.dp).semantics { contentDescription = description }) {
        val pad = 4.dp.toPx()
        val height = size.height - pad * 2
        for (level in 0..5) {
            val y = pad + height * (1 - level / 5f)
            drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        val step = if (values.size > 1) (size.width - pad * 2) / (values.size - 1) else 0f
        var previous: Offset? = null
        values.forEachIndexed { i, v ->
            if (v == null) {
                previous = null
            } else {
                val point = Offset(pad + step * i, pad + height * (1 - v / 5f))
                previous?.let { drawLine(color, it, point, strokeWidth = 2.dp.toPx()) }
                drawCircle(color, 2.5.dp.toPx(), point)
                previous = point
            }
        }
    }
}

@Composable
fun BarChart(values: List<Int>, description: String) {
    val color = MaterialTheme.colorScheme.secondary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val max = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    Canvas(Modifier.fillMaxWidth().height(90.dp).semantics { contentDescription = description }) {
        val slot = size.width / values.size.coerceAtLeast(1)
        val width = slot * 0.6f
        val radius = CornerRadius(3.dp.toPx())
        values.forEachIndexed { i, v ->
            val x = slot * i + (slot - width) / 2
            drawRoundRect(track, Offset(x, 0f), Size(width, size.height), radius)
            val h = size.height * v / max
            if (v > 0) drawRoundRect(color, Offset(x, size.height - h), Size(width, h), radius)
        }
    }
}
