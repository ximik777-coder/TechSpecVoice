package com.example.techspecvoice.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.withFrameNanos
import com.example.techspecvoice.ui.theme.NeonGreen
import kotlin.random.Random

private const val COLUMN_COUNT = 16
private const val GLYPHS_PER_COLUMN = 14
private const val GLYPH_STEP = 30f

private data class MatrixColumn(
    val slot: Int,
    val start: Float,
    val speed: Float,
    val seed: Int
)

@Composable
fun MatrixRain(modifier: Modifier = Modifier, alpha: Float = 0.5f) {
    val textMeasurer = rememberTextMeasurer()
    var frame by remember { mutableIntStateOf(0) }

    val columns = remember {
        val rnd = Random(1337)
        List(COLUMN_COUNT) { index ->
            MatrixColumn(
                slot = index,
                start = rnd.nextFloat() * 1200f,
                speed = 1.5f + rnd.nextFloat() * 3.5f,
                seed = rnd.nextInt()
            )
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { }
            frame++
        }
    }

    Canvas(modifier = modifier) {
        val slotWidth = size.width / COLUMN_COUNT
        val cycle = size.height + GLYPHS_PER_COLUMN * GLYPH_STEP + 200f
        columns.forEach { column ->
            val headY = ((column.start + frame * column.speed) % cycle) - GLYPHS_PER_COLUMN * GLYPH_STEP
            for (i in 0 until GLYPHS_PER_COLUMN) {
                val y = headY + i * GLYPH_STEP
                if (y < 0f || y > size.height) continue
                val rnd = Random(column.seed + (frame / 8) + i * 31)
                val glyph = if (rnd.nextBoolean()) ('0' + rnd.nextInt(10)).toString() else ('A' + rnd.nextInt(6)).toString()
                val fade = 1f - i.toFloat() / GLYPHS_PER_COLUMN
                val color = NeonGreen.copy(alpha = alpha * (0.15f + 0.85f * fade))
                drawText(
                    textMeasurer = textMeasurer,
                    text = glyph,
                    topLeft = Offset(column.slot * slotWidth + slotWidth * 0.25f, y),
                    style = TextStyle(color = color, fontSize = 16.sp)
                )
            }
        }
    }
}
