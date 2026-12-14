package com.pennyglass.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Animated donut chart. Slices use shades of the theme colour. */
@Composable
fun DonutChart(slices: List<Pair<Color, Double>>, centerTop: String, centerBottom: String, size: Dp = 200.dp) {
    val p = LocalPalette.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(slices) { progress.snapTo(0f); progress.animateTo(1f, tween(1000, easing = FastOutSlowInEasing)) }
    val total = slices.sumOf { it.second }
    val track = p.text.copy(alpha = .08f)
    Box(Modifier.size(size), Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val sw = this.size.minDimension * .15f
            val tl = Offset(sw / 2, sw / 2); val sz = Size(this.size.width - sw, this.size.height - sw)
            drawArc(track, 0f, 360f, false, tl, sz, style = Stroke(sw))
            var start = -90f
            slices.forEach { (c, v) ->
                val full = (v / total * 360f).toFloat()
                val sweep = full * progress.value
                if (sweep > 1f) drawArc(c, start + 1f, (sweep - 2f).coerceAtLeast(.5f), false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerTop, fontSize = 12.sp, color = p.sub)
            Text(centerBottom, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = p.text)
        }
    }
}
