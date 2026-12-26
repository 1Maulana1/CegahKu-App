package id.cegahku.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.cegahku.app.data.model.GrowthRecord
import id.cegahku.app.ui.theme.CardWhite
import id.cegahku.app.ui.theme.InkMuted
import id.cegahku.app.ui.theme.Blue
import id.cegahku.app.ui.theme.Line
import kotlin.math.ceil
import kotlin.math.floor

/** Kurva tinggi badan (cm) menurut umur. Sengaja tanpa garis batas atau penilaian: itu tugas tenaga kesehatan. */
@Composable
fun GrowthChart(records: List<GrowthRecord>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val progress = remember { Animatable(0f) }
    LaunchedEffect(records.size) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(900))
    }
    val labelStyle = TextStyle(color = InkMuted, fontSize = 10.sp)

    Canvas(modifier) {
        if (records.isEmpty()) return@Canvas
        val left = 30.dp.toPx(); val right = 14.dp.toPx(); val top = 10.dp.toPx(); val bottom = 24.dp.toPx()
        // sumbu tegak dibulatkan ke kelipatan 5 cm di sekitar data
        val cmMin = floor(records.minOf { it.heightCm } / 5.0).toInt() * 5
        val cmMax = maxOf(ceil(records.maxOf { it.heightCm } / 5.0).toInt() * 5, cmMin + 5)
        val w = size.width - left - right
        val h = size.height - top - bottom
        fun y(cm: Double) = top + ((cmMax - cm) / (cmMax - cmMin)).toFloat() * h
        val a0 = records.first().ageMonths; val a1 = records.last().ageMonths
        fun x(a: Int) = left + if (a1 == a0) w / 2 else (a - a0).toFloat() / (a1 - a0) * w

        val step = if (cmMax - cmMin > 20) 10 else 5
        for (cm in cmMin..cmMax step step) {
            val gy = y(cm.toDouble())
            drawLine(Line, Offset(left, gy), Offset(left + w, gy), strokeWidth = 1.dp.toPx())
            drawText(measurer, "$cm", Offset(4.dp.toPx(), gy - 7.dp.toPx()), labelStyle)
        }

        records.forEach { r ->
            drawText(measurer, "${r.ageMonths}", Offset(x(r.ageMonths) - 5.dp.toPx(), size.height - 16.dp.toPx()), labelStyle)
        }

        val path = Path()
        records.forEachIndexed { i, r ->
            val p = Offset(x(r.ageMonths), y(r.heightCm))
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        clipRect(right = left + w * progress.value + 8.dp.toPx()) {
            drawPath(path, Blue, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            records.forEachIndexed { i, r ->
                val c = Offset(x(r.ageMonths), y(r.heightCm))
                if (i == records.lastIndex) {
                    drawCircle(CardWhite, radius = 8.dp.toPx(), center = c)
                    drawCircle(Blue, radius = 6.dp.toPx(), center = c)
                } else {
                    drawCircle(Blue, radius = 3.5.dp.toPx(), center = c)
                }
            }
        }
    }
}
