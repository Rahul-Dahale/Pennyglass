package com.pennyglass.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Soft gradient with a few blurred colour blobs: the "glass" sits on top of this. */
@Composable
fun GlassBackground(content: @Composable BoxScope.() -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(p.bg1, p.bg2)))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            drawCircle(Brush.radialGradient(listOf(p.blobA, Color.Transparent), Offset(w * .95f, h * .06f), w * .75f), w * .75f, Offset(w * .95f, h * .06f))
            drawCircle(Brush.radialGradient(listOf(p.blobB, Color.Transparent), Offset(w * .05f, h * .48f), w * .70f), w * .70f, Offset(w * .05f, h * .48f))
            drawCircle(Brush.radialGradient(listOf(p.blobC, Color.Transparent), Offset(w * .85f, h * .95f), w * .80f), w * .80f, Offset(w * .85f, h * .95f))
        }
        content()
    }
}

/** A frosted-glass surface: translucent fill, bright top-left edge, soft border. */
@Composable
fun Glass(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(26.dp), strong: Boolean = false, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    val m = modifier.clip(shape)
        .background(Brush.linearGradient(listOf(if (strong) p.glassStrong else p.glass.copy(alpha = p.glass.alpha * 1.5f), p.glass)), shape)
        .border(1.dp, Brush.linearGradient(listOf(p.stroke, p.stroke.copy(alpha = .05f))), shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    Column(m, content = content)
}

@Composable
fun GlassIconButton(icon: ImageVector, desc: String?, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.size(42.dp).clip(CircleShape).background(p.glassStrong, CircleShape).border(1.dp, p.stroke.copy(alpha = .5f), CircleShape).clickable(onClick = onClick), Alignment.Center) {
        Icon(icon, desc, tint = p.text, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun ScreenBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(12.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) { GlassIconButton(Icons.Filled.ArrowBack, "Back", onBack); Spacer(Modifier.width(12.dp)) }
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = LocalPalette.current.text, modifier = Modifier.weight(1f))
        actions()
    }
}

/** Main call-to-action button with a colour gradient. */
@Composable
fun GButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val p = LocalPalette.current
    val brush = if (enabled) Brush.linearGradient(listOf(p.primary, p.primary2)) else Brush.linearGradient(listOf(p.primary.copy(alpha = .3f), p.primary.copy(alpha = .3f)))
    Box(modifier.height(54.dp).clip(RoundedCornerShape(18.dp)).background(brush).clickable(enabled = enabled, onClick = onClick), Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { Icon(icon, null, tint = Color.White); Spacer(Modifier.width(8.dp)) }
            Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

/** Floating glass tab bar. */
@Composable
fun GlassNav(items: List<Pair<String, ImageVector>>, sel: Int, onSel: (Int) -> Unit) {
    val p = LocalPalette.current
    Glass(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(16.dp, 0.dp, 16.dp, 12.dp),
        shape = RoundedCornerShape(32.dp),
        strong = true
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { i, (label, icon) ->
                val on = i == sel
                val bg by animateColorAsState(if (on) p.primary else Color.Transparent, label = "nav")
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(bg)
                        .clickable { onSel(i) }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label, // Keeps accessibility support intact
                        tint = if (on) Color.White else p.sub
                    )
                }
            }
        }
    }
}