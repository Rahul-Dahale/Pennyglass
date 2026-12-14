package com.pennyglass.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.pennyglass.data.ACCENTS
import com.pennyglass.data.Appearance

/**
 * Every colour in the app comes from one hue (the chosen theme colour). Dark and light mode only change
 * how light or dark the shades are, so the whole app, its icons and its charts follow the chosen colour.
 */
class Palette(val dark: Boolean, val hue: Float) {
    private fun h(d: Float) = ((hue + d) % 360f + 360f) % 360f
    val bg1 = if (dark) Color.hsl(h(0f), .50f, .06f) else Color.hsl(h(0f), .80f, .97f)
    val bg2 = if (dark) Color.hsl(h(15f), .55f, .12f) else Color.hsl(h(20f), .75f, .91f)
    val blobA = Color.hsl(h(0f), .95f, if (dark) .50f else .72f, if (dark) .38f else .45f)
    val blobB = Color.hsl(h(40f), .90f, if (dark) .45f else .75f, if (dark) .30f else .40f)
    val blobC = Color.hsl(h(-35f), .85f, if (dark) .40f else .78f, if (dark) .28f else .38f)
    val primary = Color.hsl(h(0f), .85f, if (dark) .62f else .46f)
    val primary2 = Color.hsl(h(28f), .90f, if (dark) .58f else .52f)
    val text = if (dark) Color.hsl(h(0f), .30f, .95f) else Color.hsl(h(0f), .50f, .11f)
    val sub = text.copy(alpha = .64f)
    val glass = if (dark) Color.White.copy(alpha = .07f) else Color.White.copy(alpha = .52f)
    val glassStrong = if (dark) Color.White.copy(alpha = .13f) else Color.White.copy(alpha = .78f)
    val stroke = if (dark) Color.White.copy(alpha = .26f) else Color.White.copy(alpha = .95f)
    val dialog = if (dark) Color.hsl(h(0f), .38f, .15f) else Color.hsl(h(0f), .70f, .98f)
    val warn = Color(0xFFFFB020)
    val bad = Color(0xFFFF5C6C)

    private val ls = if (dark) listOf(.74f, .56f, .43f, .82f, .64f, .50f, .37f, .70f, .58f) else listOf(.52f, .38f, .66f, .30f, .58f, .44f, .72f, .34f, .62f)
    private val ss = listOf(.90f, .80f, .95f, .55f, .85f, .70f, .90f, .60f, .75f)
    /** Shade number i of the theme colour (used for categories and chart slices). */
    fun shade(i: Int): Color = Color.hsl(h(if (i % 2 == 0) 0f else 7f), ss[i % 9], ls[i % 9])
}

val LocalPalette = staticCompositionLocalOf { Palette(true, 212f) }

private fun scheme(p: Palette): ColorScheme = (if (p.dark) darkColorScheme() else lightColorScheme()).copy(
    primary = p.primary, onPrimary = Color.White, secondary = p.primary, onSecondary = Color.White,
    background = p.bg1, onBackground = p.text, surface = p.dialog, onSurface = p.text,
    surfaceVariant = p.glassStrong, onSurfaceVariant = p.sub,
    outline = p.text.copy(alpha = .38f), outlineVariant = p.text.copy(alpha = .18f),
    primaryContainer = p.primary.copy(alpha = .25f), onPrimaryContainer = p.text,
    secondaryContainer = p.primary.copy(alpha = .28f), onSecondaryContainer = p.text, error = p.bad,
    surfaceContainerLowest = p.dialog, surfaceContainerLow = p.dialog, surfaceContainer = p.dialog,
    surfaceContainerHigh = p.dialog, surfaceContainerHighest = p.dialog
)

@Composable
fun PennyTheme(content: @Composable () -> Unit) {
    val dark = when (Appearance.mode) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
    val hue = ACCENTS[Appearance.accent].hue
    val p = remember(dark, hue) { Palette(dark, hue) }
    val view = LocalView.current
    SideEffect {
        val w = (view.context as? Activity)?.window
        if (w != null) { val c = WindowCompat.getInsetsController(w, view); c.isAppearanceLightStatusBars = !dark; c.isAppearanceLightNavigationBars = !dark }
    }
    MaterialTheme(colorScheme = scheme(p)) { CompositionLocalProvider(LocalPalette provides p, content = content) }
}
