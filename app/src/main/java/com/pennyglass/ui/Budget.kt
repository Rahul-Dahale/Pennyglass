@file:OptIn(ExperimentalMaterial3Api::class)
package com.pennyglass.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pennyglass.data.Budget
import com.pennyglass.data.CATS
import com.pennyglass.data.Txn
import com.pennyglass.data.catIndex
import java.util.Calendar

/** Monthly budget plus optional limits per category, with progress bars. */
@Composable
fun BudgetScreen(txns: List<Txn>, budgets: List<Budget>, onSave: (String, Double) -> Unit, onClear: (String) -> Unit) {
    val p = LocalPalette.current
    var month by remember { mutableStateOf(Month.now()) }
    var editing by remember { mutableStateOf<String?>(null) }
    val exp = txns.filter { it.type == "EXPENSE" && month.has(it.ts) }
    val spent = exp.sumOf { it.amount }
    val cap = budgets.firstOrNull { it.name == "TOTAL" }?.cap
    val cal = Calendar.getInstance(); val isNow = month == Month.now()
    val daysLeft = if (isNow) cal.getActualMaximum(Calendar.DAY_OF_MONTH) - cal.get(Calendar.DAY_OF_MONTH) + 1 else 0
    LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
        item { ScreenBar("Budget") }
        item {
            Row(Modifier.fillMaxWidth().padding(8.dp, 0.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                IconButton({ month = month.prev() }) { Icon(Icons.Filled.ChevronLeft, null, tint = p.text) }; Text(month.label(), fontWeight = FontWeight.Bold, color = p.text)
                IconButton({ month = month.next() }, enabled = !isNow) { Icon(Icons.Filled.ChevronRight, null, tint = p.text) }
            }
        }
        item {
            Glass(Modifier.fillMaxWidth().padding(16.dp, 6.dp), androidx.compose.foundation.shape.RoundedCornerShape(30.dp), strong = true, onClick = { editing = "TOTAL" }) {
                Column(Modifier.padding(20.dp)) {
                    Text("Monthly budget", color = p.sub, fontSize = 13.sp)
                    if (cap == null) { Text("Not set", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = p.text); Text("Tap to set how much you want to spend each month.", fontSize = 13.sp, color = p.sub) }
                    else {
                        val r = (spent / cap).toFloat()
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) { Text(money(spent), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = p.text); Text("of ${money(cap)}", color = p.sub) }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(progress = { r.coerceIn(0f, 1f) }, Modifier.fillMaxWidth().height(10.dp).clip(CircleShape), color = barColor(r), trackColor = p.text.copy(alpha = .1f))
                        Spacer(Modifier.height(8.dp))
                        Text(if (spent > cap) "Over budget by ${money(spent - cap)}" else "${money(cap - spent)} left" + (if (daysLeft > 0) " · about ${money((cap - spent) / daysLeft)} a day for $daysLeft days" else ""), fontSize = 13.sp, color = if (spent > cap) p.bad else p.sub)
                    }
                }
            }
        }
        item { SectionTitle("By category") }
        items(CATS.size) { i ->
            val c = CATS[i]; val s = exp.filter { it.category == c.key }.sumOf { it.amount }; val lim = budgets.firstOrNull { it.name == c.key }?.cap
            Glass(Modifier.fillMaxWidth().padding(16.dp, 5.dp), onClick = { editing = c.key }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBox(c.icon, p.shade(catIndex(c.key)))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text(c.label, fontWeight = FontWeight.SemiBold, color = p.text); Text(if (lim != null) "${money(s)} / ${money(lim)}" else money(s), fontSize = 13.sp, color = p.sub) }
                        if (lim != null) { val r = (s / lim).toFloat(); Spacer(Modifier.height(8.dp)); LinearProgressIndicator(progress = { r.coerceIn(0f, 1f) }, Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = barColor(r), trackColor = p.text.copy(alpha = .1f)) }
                        else Text("No limit set", fontSize = 12.sp, color = p.sub)
                    }
                }
            }
        }
    }
    editing?.let { k ->
        val label = if (k == "TOTAL") "Monthly budget" else CATS.first { it.key == k }.label
        val cur = budgets.firstOrNull { it.name == k }?.cap
        var v by remember(k) { mutableStateOf(cur?.let { plain(it) } ?: "") }
        AlertDialog(onDismissRequest = { editing = null }, title = { Text(label) }, text = {
            Column { OutlinedTextField(v, { v = it.filter { c -> c.isDigit() || c == '.' }.take(10) }, label = { Text("Limit per month (₹)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                Text("Leave empty and save to remove the limit.", fontSize = 12.sp, color = p.sub) } },
            confirmButton = { Button({ val d = v.toDoubleOrNull(); if (d == null || d <= 0) onClear(k) else onSave(k, d); editing = null }) { Text("Save") } },
            dismissButton = { TextButton({ editing = null }) { Text("Cancel") } })
    }
}
