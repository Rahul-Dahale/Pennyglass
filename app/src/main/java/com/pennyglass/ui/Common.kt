package com.pennyglass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pennyglass.data.Txn
import com.pennyglass.data.catIndex
import com.pennyglass.data.catOf
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun money(d: Double): String = "₹" + String.format(Locale("en", "IN"), "%,.2f", d)
fun plain(d: Double): String = String.format(Locale.US, "%.2f", d)
fun dstr(t: Long): String = SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(t))
fun dayLabel(t: Long): String = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(Date(t))
fun shortDate(t: Long): String = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(t))

/** Date that is [days] after [from]. */
fun addDays(from: Long, days: Int): Long = Calendar.getInstance().apply { timeInMillis = from; add(Calendar.DAY_OF_YEAR, days) }.timeInMillis
fun daysBetween(from: Long, to: Long): Int = Math.floorDiv(to - from, 86_400_000L).toInt()

data class Month(val y: Int, val m: Int) {
    fun start(): Long = Calendar.getInstance().apply { clear(); set(y, m, 1) }.timeInMillis
    fun end(): Long = (if (m == 11) Month(y + 1, 0) else Month(y, m + 1)).start()
    fun prev() = if (m == 0) Month(y - 1, 11) else Month(y, m - 1)
    fun next() = if (m == 11) Month(y + 1, 0) else Month(y, m + 1)
    fun label(): String = SimpleDateFormat("MMMM yyyy", Locale.US).format(Date(start()))
    fun has(ts: Long) = ts >= start() && ts < end()
    companion object { fun now(): Month { val c = Calendar.getInstance(); return Month(c.get(Calendar.YEAR), c.get(Calendar.MONTH)) } }
}

fun fundOf(t: List<Txn>) = t.sumOf { when (it.type) { "ADD", "RECEIVED" -> it.amount; "EXPENSE", "LENT" -> -it.amount; else -> 0.0 } }
fun owedBy(t: List<Txn>, friendId: Long) = t.filter { it.friendId == friendId }.sumOf { when (it.type) { "LENT" -> it.amount; "RECEIVED" -> -it.amount; else -> 0.0 } }

/** One-line details for an expense: recharge number and end date, route, fuel and vehicle. */
fun describe(t: Txn): String = buildList {
    if (t.sub.isNotBlank()) add(t.sub)
    if (t.phone.isNotBlank()) add(t.phone)
    if (t.endDate > 0) add("ends ${shortDate(t.endDate)}")
    if (t.mode.isNotBlank()) add(t.mode)
    if (t.fromPlace.isNotBlank() || t.toPlace.isNotBlank()) add("${t.fromPlace.ifBlank { "?" }} → ${t.toPlace.ifBlank { "?" }}")
    if (t.vehicle.isNotBlank()) add(t.vehicle)
}.joinToString(" · ")

@Composable fun catColor(key: String): Color = LocalPalette.current.shade(catIndex(key))

@Composable fun SectionTitle(t: String, modifier: Modifier = Modifier) =
    Text(t, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = LocalPalette.current.sub, modifier = modifier.padding(20.dp, 18.dp, 16.dp, 8.dp))

@Composable fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Glass(modifier.fillMaxWidth().padding(16.dp, 6.dp)) { Column(Modifier.padding(18.dp), content = content) }

@Composable fun IconBox(icon: ImageVector, color: Color, size: Int = 42) =
    Box(Modifier.size(size.dp).clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = .20f)), Alignment.Center) { Icon(icon, null, tint = color) }

@Composable fun Empty(t: String) = Text(t, Modifier.fillMaxWidth().padding(28.dp), color = LocalPalette.current.sub)

@Composable fun <T> Chips(items: List<T>, sel: T, label: (T) -> String, onSel: (T) -> Unit) =
    LazyRow(contentPadding = PaddingValues(16.dp, 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items) { FilterChip(selected = it == sel, onClick = { onSel(it) }, label = { Text(label(it)) }, shape = RoundedCornerShape(50)) }
    }

@Composable fun TxnRow(t: Txn, friends: Map<Long, String>, onClick: () -> Unit) {
    val p = LocalPalette.current
    val (icon, color, title) = when (t.type) {
        "ADD" -> Triple(Icons.Filled.AccountBalanceWallet, p.primary, "Money added")
        "RECEIVED" -> Triple(Icons.Filled.CallReceived, p.primary, "Received from ${friends[t.friendId] ?: "friend"}")
        "LENT" -> Triple(Icons.Filled.Groups, p.shade(5), "Lent to ${friends[t.friendId] ?: "friend"}")
        else -> catOf(t.category).let { c -> Triple(c.icon, p.shade(catIndex(t.category)), t.title.ifBlank { c.label }) }
    }
    val income = t.type == "ADD" || t.type == "RECEIVED"
    val detail = if (t.type == "EXPENSE") describe(t) else if (t.type == "LENT") t.title else ""
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(20.dp, 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        IconBox(icon, color, 46)
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, color = p.text)
            Text(dstr(t.ts), fontSize = 12.sp, color = p.sub, maxLines = 1)
            if (detail.isNotBlank()) Text(detail, fontSize = 12.sp, color = p.sub, maxLines = 1)
        }
        Text((if (income) "+" else "-") + money(t.amount), fontWeight = FontWeight.Bold, color = if (income) p.primary else p.text)
    }
}
