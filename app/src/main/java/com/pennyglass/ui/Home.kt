package com.pennyglass.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pennyglass.R
import com.pennyglass.data.*

private class Quick(val icon: ImageVector, val label: String, val action: () -> Unit)

@Composable
fun HomeScreen(txns: List<Txn>, budgets: List<Budget>, friends: Map<Long, String>, owed: Double,
               onAddMoney: () -> Unit, onNew: (String) -> Unit, onScan: () -> Unit, onGrocery: () -> Unit, onSplit: () -> Unit,
               onBudget: () -> Unit, onSeeAll: () -> Unit, onOpen: (Txn) -> Unit) {
    val p = LocalPalette.current
    var month by remember { mutableStateOf(Month.now()) }
    val fund = fundOf(txns)
    val exp = txns.filter { it.type == "EXPENSE" && month.has(it.ts) }
    val spent = exp.sumOf { it.amount }
    val byCat = CATS.map { c -> c to exp.filter { it.category == c.key }.sumOf { it.amount } }.filter { it.second > 0 }.sortedByDescending { it.second }
    val cap = budgets.firstOrNull { it.name == "TOTAL" }?.cap
    val now = System.currentTimeMillis()
    val reminders = txns.filter { it.type == "EXPENSE" && it.phone.isNotBlank() && it.endDate > 0 }.groupBy { it.phone }
        .map { (ph, l) -> Triple(ph, l.maxOf { it.endDate }, daysBetween(now, l.maxOf { it.endDate })) }.filter { it.third <= 7 }.sortedBy { it.third }
    val quick = listOf(
        Quick(Icons.Filled.Add, "Expense") { onNew("OTHER") }, Quick(Icons.Filled.DocumentScanner, "Scan bill", onScan), Quick(Icons.Filled.ShoppingCart, "Grocery", onGrocery),
        Quick(Icons.Filled.CallSplit, "Split", onSplit), Quick(Icons.Filled.PhoneAndroid, "Recharge") { onNew("BILLS") },
        Quick(Icons.Filled.Flight, "Travel") { onNew("TRAVEL") }, Quick(Icons.Filled.LocalGasStation, "Fuel") { onNew("FUEL") })
    LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
        item {
            Row(Modifier.padding(20.dp, 10.dp, 20.dp, 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(logoRes(com.pennyglass.data.Appearance.accent)), null, Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)))
                Spacer(Modifier.width(12.dp)); Text("Pennyglass", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = p.text)
            }
        }
        item {
            Glass(Modifier.padding(16.dp, 8.dp).fillMaxWidth(), RoundedCornerShape(32.dp), strong = true) {
                Box {
                    Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(p.primary.copy(alpha = .35f), Color.Transparent))))
                    Column(Modifier.padding(22.dp)) {
                        Text("Available balance", color = p.sub, fontSize = 13.sp)
                        Text(money(fund), color = p.text, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(if (cap != null) "Budget left ${money((cap - spent).coerceAtLeast(0.0))}" else "Fund", color = p.sub, fontSize = 13.sp)
                            Row(Modifier.clip(CircleShape).background(Brush.linearGradient(listOf(p.primary, p.primary2))).clickable(onClick = onAddMoney).padding(18.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Add money", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(16.dp, 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Stat("Spent in ${month.label().substringBefore(" ")}", money(spent), Icons.Filled.TrendingDown, Modifier.weight(1f))
                Stat("Friends owe you", money(owed), Icons.Filled.Groups, Modifier.weight(1f))
            }
        }
        item {
            LazyRow(contentPadding = PaddingValues(16.dp, 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(quick) { q ->
                    Column(Modifier.clip(RoundedCornerShape(22.dp)).clickable(onClick = q.action).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Glass(Modifier.size(62.dp), RoundedCornerShape(22.dp), strong = true) { Box(Modifier.fillMaxSize(), Alignment.Center) { Icon(q.icon, q.label, tint = p.primary, modifier = Modifier.size(26.dp)) } }
                        Spacer(Modifier.height(6.dp)); Text(q.label, fontSize = 12.sp, color = p.text)
                    }
                }
            }
        }
        if (reminders.isNotEmpty()) item {
            Glass(Modifier.fillMaxWidth().padding(16.dp, 6.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.NotificationsActive, null, tint = p.primary); Spacer(Modifier.width(10.dp)); Text("Recharge reminder", fontWeight = FontWeight.Bold, color = p.text) }
                    reminders.take(3).forEach { (ph, end, left) ->
                        Row(Modifier.fillMaxWidth().clickable { onNew("BILLS") }.padding(top = 12.dp), Arrangement.SpaceBetween) {
                            Text(ph, color = p.text, fontWeight = FontWeight.SemiBold)
                            Text(if (left < 0) "Expired ${-left} days ago" else if (left == 0) "Ends today" else "Ends in $left days · ${shortDate(end)}", color = if (left <= 1) p.bad else p.sub, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
        item {
            Panel {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    IconButton({ month = month.prev() }) { Icon(Icons.Filled.ChevronLeft, "Previous month", tint = p.text) }
                    Text(month.label(), fontWeight = FontWeight.Bold, color = p.text)
                    IconButton({ month = month.next() }, enabled = month != Month.now()) { Icon(Icons.Filled.ChevronRight, "Next month", tint = p.text) }
                }
                if (byCat.isEmpty()) Empty("No expenses in this month yet.")
                else {
                    Box(Modifier.fillMaxWidth(), Alignment.Center) { DonutChart(byCat.map { p.shade(catIndex(it.first.key)) to it.second }, "Total spent", money(spent)) }
                    Spacer(Modifier.height(12.dp))
                    byCat.forEach { (c, v) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(p.shade(catIndex(c.key)))); Spacer(Modifier.width(10.dp))
                            Text(c.label, Modifier.weight(1f), color = p.text); Text(String.format("%.0f%%", v / spent * 100), color = p.sub, fontSize = 12.sp)
                            Spacer(Modifier.width(10.dp)); Text(money(v), fontWeight = FontWeight.SemiBold, color = p.text)
                        }
                    }
                }
            }
        }
        item {
            Panel(Modifier.clickable(onClick = onBudget)) {
                if (cap == null) { Text("Monthly budget", fontWeight = FontWeight.Bold, color = p.text); Text("Set a limit to keep your spending on track.", color = p.sub, fontSize = 13.sp) }
                else {
                    val r = (spent / cap).toFloat()
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Monthly budget", fontWeight = FontWeight.Bold, color = p.text); Text("${money(spent)} / ${money(cap)}", fontSize = 13.sp, color = p.sub) }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(progress = { r.coerceIn(0f, 1f) }, Modifier.fillMaxWidth().height(9.dp).clip(CircleShape), color = barColor(r), trackColor = p.text.copy(alpha = .1f))
                    Text(if (spent > cap) "Over budget by ${money(spent - cap)}" else "${money(cap - spent)} left this month", fontSize = 12.sp, color = if (spent > cap) p.bad else p.sub, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        item { Row(Modifier.fillMaxWidth().padding(end = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { SectionTitle("Recent"); TextButton(onSeeAll) { Text("See all") } } }
        if (txns.isEmpty()) item { Empty("Nothing here yet. Add money to your fund, then record your first expense.") }
        items(txns.take(6)) { TxnRow(it, friends) { onOpen(it) } }
    }
}

@Composable
fun barColor(r: Float): Color { val p = LocalPalette.current; return if (r < .7f) p.primary else if (r < 1f) p.warn else p.bad }

fun logoRes(i: Int): Int = when (i) {
    1 -> R.drawable.logo_indigo; 2 -> R.drawable.logo_violet; 3 -> R.drawable.logo_pink; 4 -> R.drawable.logo_red
    5 -> R.drawable.logo_amber; 6 -> R.drawable.logo_green; 7 -> R.drawable.logo_teal; else -> R.drawable.logo_blue
}

@Composable
private fun Stat(label: String, value: String, icon: ImageVector, modifier: Modifier) {
    val p = LocalPalette.current
    Glass(modifier) {
        Column(Modifier.padding(16.dp)) {
            Icon(icon, null, tint = p.primary, modifier = Modifier.size(22.dp)); Spacer(Modifier.height(8.dp))
            Text(label, fontSize = 12.sp, color = p.sub); Text(value, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = p.text, maxLines = 1)
        }
    }
}
